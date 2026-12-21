package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object ActionIntents {
    fun dial(context: Context, phone: String): Boolean = runCatching {
        val cleaned = phone.filter { it.isDigit() || it in "+*#,;" }
        if (cleaned.isEmpty()) return false
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun sms(context: Context, phone: String, body: String? = null): Boolean = runCatching {
        val cleaned = phone.filter { it.isDigit() || it == '+' }
        if (cleaned.isEmpty()) return false
        val uri = if (!body.isNullOrBlank()) {
            Uri.parse("smsto:$cleaned")
        } else {
            Uri.parse("sms:$cleaned")
        }
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            if (!body.isNullOrBlank()) putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun email(context: Context, email: String, subject: String? = null): Boolean = runCatching {
        val trimmed = email.trim()
        if (trimmed.isEmpty()) return false
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$trimmed")).apply {
            if (!subject.isNullOrBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openUrl(context: Context, url: String): Boolean = runCatching {
        val trimmed = url.trim()
        val parsed = Uri.parse(trimmed)
        if (parsed.scheme != "http" && parsed.scheme != "https") return false
        val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun shareTextFile(context: Context, filename: String, content: String, mimeType: String): Boolean = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, filename)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, filename)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share $filename").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun sharePlainText(context: Context, title: String, text: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun emailGroup(context: Context, emails: List<String>, subject: String? = null): Boolean = runCatching {
        val cleaned = emails.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleaned.isEmpty()) return false
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_BCC, cleaned.toTypedArray())
            if (!subject.isNullOrBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun smsGroup(context: Context, phones: List<String>, body: String? = null): Boolean = runCatching {
        val cleaned = phones.map { it.filter { ch -> ch.isDigit() || ch == '+' } }.filter { it.isNotEmpty() }.distinct()
        if (cleaned.isEmpty()) return false
        val joined = cleaned.joinToString(";")
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$joined")).apply {
            if (!body.isNullOrBlank()) putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openMap(context: Context, addressQuery: String): Boolean = runCatching {
        val cleaned = addressQuery.trim()
        if (cleaned.isEmpty()) return false
        val uri = Uri.parse("geo:0,0?q=${Uri.encode(cleaned)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun videoCall(context: Context, phone: String): Boolean = runCatching {
        val cleaned = phone.filter { it.isDigit() || it in "+*#,;" }
        if (cleaned.isEmpty()) return false
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            putExtra("android.telecom.extra.START_CALL_WITH_VIDEO_STATE", 3)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
