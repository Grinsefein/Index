package com.example.data.sync

enum class SyncMode(val displayName: String) {
    LOCAL_ONLY("Local only"),
    CARDDAV("CardDAV"),
    REST_JSON("REST JSON"),
}

data class SelfHostedSyncConfig(
    val mode: SyncMode = SyncMode.LOCAL_ONLY,
    val serverUrl: String = "",
    val username: String = "",
    val secret: String = "",
    val lastSyncAt: String = "",
    val lastSyncSummary: String = "",
    val lastSyncError: String = "",
) {
    val isConfigured: Boolean
        get() = mode != SyncMode.LOCAL_ONLY && serverUrl.isNotBlank()
}

sealed interface SyncResult {
    data class Success(
        val pulled: Int,
        val pushed: Int,
        val unchanged: Int,
        val timestampIso: String,
    ) : SyncResult

    data class Error(val message: String) : SyncResult
}
