package com.example.data.sync

import android.util.Base64
import android.util.Xml
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.domain.VCardCsvCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.time.Instant

/**
 * Zero-dependency, lightweight self-hosted sync client supporting:
 * 1) RFC 6352 CardDAV (Radicale, Baikal, Nextcloud, Synology, etc.) with ETag delta sync
 * 2) Minimal JSON REST endpoints (GET /api/contacts, PUT /api/contacts/{id})
 */
object CardDavSyncClient {

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 12_000

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private data class DavResource(val href: String, val etag: String)

    private fun buildAuthHeader(username: String, secret: String, isRest: Boolean): String? {
        if (secret.isBlank() && username.isBlank()) return null
        if (isRest && username.isBlank() && secret.isNotBlank()) {
            return "Bearer ${secret.trim()}"
        }
        val raw = "$username:$secret".toByteArray(Charsets.UTF_8)
        val encoded = Base64.encodeToString(raw, Base64.NO_WRAP)
        return "Basic $encoded"
    }

    private fun validateUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        if (parsed.host.isNullOrBlank()) return null
        return trimmed
    }

    suspend fun sync(
        config: SelfHostedSyncConfig,
        localContacts: List<Contact>,
        labelsById: Map<String, ContactLabel>,
        onApplyRemote: suspend (List<Contact>) -> Unit,
    ): SyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = validateUrl(config.serverUrl)
            ?: return@withContext SyncResult.Error("Enter a valid http:// or https:// server URL.")

        val syncableLocal = localContacts.filter { it.trashedAt == null && !it.isSelfProfile && !it.isOtherContact }
        when (config.mode) {
            SyncMode.LOCAL_ONLY -> SyncResult.Error("Sync is disabled (Local only).")
            SyncMode.CARDDAV -> syncCardDav(cleanUrl, config, syncableLocal, labelsById, onApplyRemote)
            SyncMode.REST_JSON -> syncRestJson(cleanUrl, config, syncableLocal, onApplyRemote)
        }
    }

    suspend fun pushSingleContact(
        config: SelfHostedSyncConfig,
        contact: Contact,
        labelsById: Map<String, ContactLabel>,
    ): String? = withContext(Dispatchers.IO) {
        if (!config.isConfigured || contact.trashedAt != null || contact.isSelfProfile || contact.isOtherContact) {
            return@withContext null
        }
        val baseUrl = validateUrl(config.serverUrl) ?: return@withContext null
        runCatching {
            when (config.mode) {
                SyncMode.CARDDAV -> {
                    val target = "${baseUrl.trimEnd('/')}/${contact.id}.vcf"
                    val body = VCardCsvCodec.exportContactsToVCard(listOf(contact), labelsById)
                    val conn = openConn(target, "PUT", config, isRest = false, contentType = "text/vcard; charset=utf-8")
                    conn.doOutput = true
                    conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val etag = conn.getHeaderField("ETag")?.trim('"').orEmpty()
                    conn.disconnect()
                    if (code in 200..299 && etag.isNotEmpty()) etag else null
                }
                SyncMode.REST_JSON -> {
                    val target = "${baseUrl.trimEnd('/')}/api/contacts/${contact.id}"
                    val body = json.encodeToString(Contact.serializer(), contact)
                    val conn = openConn(target, "PUT", config, isRest = true, contentType = "application/json; charset=utf-8")
                    conn.doOutput = true
                    conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    conn.disconnect()
                    if (code in 200..299) contact.etag else null
                }
                SyncMode.LOCAL_ONLY -> null
            }
        }.getOrNull()
    }

    private fun openConn(
        url: String,
        method: String,
        config: SelfHostedSyncConfig,
        isRest: Boolean,
        contentType: String? = null,
    ): HttpURLConnection {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.connectTimeout = CONNECT_TIMEOUT_MS
        conn.readTimeout = READ_TIMEOUT_MS
        conn.instanceFollowRedirects = true
        buildAuthHeader(config.username, config.secret, isRest)?.let {
            conn.setRequestProperty("Authorization", it)
        }
        if (contentType != null) {
            conn.setRequestProperty("Content-Type", contentType)
        }
        conn.setRequestProperty("User-Agent", "Kinbook-Android/1.0")
        return conn
    }

    private fun setCustomHttpMethod(conn: HttpURLConnection, method: String) {
        try {
            // Walk wrapper delegate chain (Android's HttpsURLConnectionImpl wraps an internal delegate)
            var current: Any? = conn
            var updated = false
            repeat(3) {
                val target = current ?: return@repeat
                var cls: Class<*>? = target.javaClass
                while (cls != null) {
                    runCatching {
                        val methodField = cls!!.getDeclaredField("method")
                        methodField.isAccessible = true
                        methodField.set(target, method)
                        updated = true
                    }
                    cls = cls.superclass
                }
                val delegate = runCatching {
                    val f = target.javaClass.getDeclaredField("delegate")
                    f.isAccessible = true
                    f.get(target)
                }.getOrNull()
                current = delegate
            }
            if (!updated) {
                conn.requestMethod = method
            }
        } catch (_: Exception) {
            conn.requestMethod = method
        }
    }

    private suspend fun syncCardDav(
        baseUrl: String,
        config: SelfHostedSyncConfig,
        localContacts: List<Contact>,
        labelsById: Map<String, ContactLabel>,
        onApplyRemote: suspend (List<Contact>) -> Unit,
    ): SyncResult = runCatching {
        val normalizedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val propfindBody = """
            <?xml version="1.0" encoding="utf-8"?>
            <d:propfind xmlns:d="DAV:">
              <d:prop>
                <d:getetag/>
                <d:resourcetype/>
              </d:prop>
            </d:propfind>
        """.trimIndent()

        // Set PROPFIND safely on HttpURLConnection (including Android HttpsURLConnectionImpl delegate)
        val conn = openConn(normalizedBase, "POST", config, isRest = false, contentType = "application/xml; charset=utf-8")
        setCustomHttpMethod(conn, "PROPFIND")
        conn.setRequestProperty("Depth", "1")
        conn.doOutput = true
        conn.outputStream.use { it.write(propfindBody.toByteArray(Charsets.UTF_8)) }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val xmlBody = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()

        if (code == 401 || code == 403) {
            return SyncResult.Error("Authentication failed (HTTP $code). Check username & app password.")
        }
        if (code !in 200..299) {
            return SyncResult.Error("CardDAV server returned HTTP $code.")
        }

        val remoteEntries = parsePropfindResources(xmlBody)
            .filter { it.href.endsWith(".vcf", ignoreCase = true) }

        val localById = localContacts.associateBy { it.id }
        val remoteByUid = mutableMapOf<String, DavResource>()

        val pulled = mutableListOf<Contact>()
        var unchanged = 0
        val baseUri = URI(normalizedBase)

        for (entry in remoteEntries) {
            val cleanEtag = entry.etag.trim('"')
            val resolvedUrl = runCatching { baseUri.resolve(entry.href).toString() }.getOrDefault(entry.href)
            val slugId = entry.href.substringAfterLast("/").removeSuffix(".vcf").removeSuffix(".VCF")
            remoteByUid[slugId] = entry

            val localMatch = localById[slugId]
            if (cleanEtag.isNotEmpty() && localMatch != null && localMatch.etag == cleanEtag) {
                unchanged++
                continue
            }

            // Only fetch changed or new remote vCards (ETag delta sync)
            val getConn = openConn(resolvedUrl, "GET", config, isRest = false)
            val getCode = getConn.responseCode
            val vcardText = if (getCode in 200..299) getConn.inputStream.bufferedReader().use { it.readText() } else ""
            val serverEtag = getConn.getHeaderField("ETag")?.trim('"').orEmpty().ifEmpty { cleanEtag }
            getConn.disconnect()

            if (vcardText.isNotBlank()) {
                val parsed = VCardCsvCodec.parseVCard(vcardText, localContacts.firstOrNull()?.ownerId ?: "member-owner")
                parsed.forEach { card ->
                    val stableId = slugId.ifEmpty { card.id }
                    pulled.add(card.copy(id = stableId, etag = serverEtag.ifEmpty { card.etag }))
                }
            }
        }

        // Push local contacts missing on the remote server
        var pushed = 0
        val updatedEtags = mutableListOf<Contact>()
        for (c in localContacts) {
            if (c.id !in remoteByUid) {
                val targetUrl = "$normalizedBase${c.id}.vcf"
                val vcf = VCardCsvCodec.exportContactsToVCard(listOf(c), labelsById)
                val putConn = openConn(targetUrl, "PUT", config, isRest = false, contentType = "text/vcard; charset=utf-8")
                putConn.doOutput = true
                putConn.outputStream.use { it.write(vcf.toByteArray(Charsets.UTF_8)) }
                val putCode = putConn.responseCode
                val newEtag = putConn.getHeaderField("ETag")?.trim('"').orEmpty()
                putConn.disconnect()
                if (putCode in 200..299) {
                    pushed++
                    if (newEtag.isNotEmpty()) {
                        updatedEtags.add(c.copy(etag = newEtag))
                    }
                }
            }
        }

        val toApply = pulled + updatedEtags
        if (toApply.isNotEmpty()) {
            onApplyRemote(toApply)
        }

        SyncResult.Success(
            pulled = pulled.size,
            pushed = pushed,
            unchanged = unchanged,
            timestampIso = Instant.now().toString(),
        )
    }.getOrElse { e ->
        SyncResult.Error(e.message ?: "Could not reach CardDAV server.")
    }

    private fun parsePropfindResources(xml: String): List<DavResource> {
        val out = mutableListOf<DavResource>()
        runCatching {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            var currentHref = ""
            var currentEtag = ""
            var inResponse = false
            var currentTag = ""

            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val name = parser.name?.lowercase().orEmpty()
                        currentTag = name
                        if (name == "response") {
                            inResponse = true
                            currentHref = ""
                            currentEtag = ""
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inResponse) {
                            val text = parser.text?.trim().orEmpty()
                            if (text.isNotEmpty()) {
                                when (currentTag) {
                                    "href" -> if (currentHref.isEmpty()) currentHref = text
                                    "getetag" -> currentEtag = text
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val name = parser.name?.lowercase().orEmpty()
                        if (name == "response" && inResponse) {
                            if (currentHref.isNotEmpty()) {
                                out.add(DavResource(href = currentHref, etag = currentEtag))
                            }
                            inResponse = false
                        }
                        if (name == currentTag) currentTag = ""
                    }
                }
                event = parser.next()
            }
        }
        return out
    }

    private suspend fun syncRestJson(
        baseUrl: String,
        config: SelfHostedSyncConfig,
        localContacts: List<Contact>,
        onApplyRemote: suspend (List<Contact>) -> Unit,
    ): SyncResult = runCatching {
        val endpoint = "${baseUrl.trimEnd('/')}/api/contacts"
        val conn = openConn(endpoint, "GET", config, isRest = true)
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()

        if (code == 401 || code == 403) {
            return SyncResult.Error("Authentication failed (HTTP $code). Check token or credentials.")
        }
        if (code !in 200..299) {
            return SyncResult.Error("REST server returned HTTP $code.")
        }

        val remoteContacts = json.decodeFromString<List<Contact>>(body)
        val localById = localContacts.associateBy { it.id }
        val remoteById = remoteContacts.associateBy { it.id }

        val pulled = mutableListOf<Contact>()
        var unchanged = 0

        for (r in remoteContacts) {
            val l = localById[r.id]
            if (l == null || r.etag != l.etag && r.updatedAt >= l.updatedAt) {
                pulled.add(r)
            } else {
                unchanged++
            }
        }

        var pushed = 0
        for (l in localContacts) {
            val r = remoteById[l.id]
            if (r == null || (l.etag != r.etag && l.updatedAt > r.updatedAt)) {
                val putConn = openConn("$endpoint/${l.id}", "PUT", config, isRest = true, contentType = "application/json; charset=utf-8")
                putConn.doOutput = true
                putConn.outputStream.use { it.write(json.encodeToString(Contact.serializer(), l).toByteArray(Charsets.UTF_8)) }
                val putCode = putConn.responseCode
                putConn.disconnect()
                if (putCode in 200..299) pushed++
            }
        }

        if (pulled.isNotEmpty()) {
            onApplyRemote(pulled)
        }

        SyncResult.Success(
            pulled = pulled.size,
            pushed = pushed,
            unchanged = unchanged,
            timestampIso = Instant.now().toString(),
        )
    }.getOrElse { e ->
        SyncResult.Error(e.message ?: "Could not reach REST server.")
    }
}
