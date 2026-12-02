package com.aarush.monofocus.vault

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.edit
import com.aarush.monofocus.util.Whitelist
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val PREFS_NAME = "focus_vault_prefs"
private const val KEY_PINNED_FILES = "pinned_files"
private const val KEY_PINNED_APPS = "pinned_app_packages"
private const val KEY_SEEDED = "vault_seeded"

private val DEFAULT_STUDY_APPS = listOf(
    "com.whatsapp",
    "com.google.android.apps.bard",
    "com.google.android.googlequicksearchbox",
    "com.openai.chatgpt",
    "com.anthropic.claude"
)

@Serializable
data class PinnedFile(
    val uri: String,
    val name: String,
    val mimeType: String
)

data class AllowedQuickApp(
    val packageName: String,
    val label: String,
    val isInstalled: Boolean
)

object FocusVaultManager {

    private val json = Json { ignoreUnknownKeys = true }

    private var prefs: SharedPreferences? = null

    private val _pinnedFiles = MutableStateFlow<List<PinnedFile>>(emptyList())
    val pinnedFiles: StateFlow<List<PinnedFile>> = _pinnedFiles.asStateFlow()

    private val _pinnedAppPackages = MutableStateFlow<List<String>>(emptyList())
    val pinnedAppPackages: StateFlow<List<String>> = _pinnedAppPackages.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        val appContext = context.applicationContext
        val store = prefs ?: appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).also {
            prefs = it
        }

        _pinnedFiles.value = loadFiles(store)

        val packages = if (!store.getBoolean(KEY_SEEDED, false)) {
            val installedDefaults = DEFAULT_STUDY_APPS.filter { isPackageInstalled(appContext, it) }
            persistApps(store, installedDefaults)
            store.edit { putBoolean(KEY_SEEDED, true) }
            installedDefaults
        } else {
            loadApps(store)
        }

        _pinnedAppPackages.value = packages
        packages.forEach { ensureWhitelisted(appContext, it) }
    }

    fun pinFile(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        val store = ensureStore(appContext)

        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        val name = resolveDisplayName(appContext, uri)
        val mimeType = resolveMimeType(appContext, uri, name)
        val entry = PinnedFile(uri = uri.toString(), name = name, mimeType = mimeType)

        val updated = _pinnedFiles.value
            .filterNot { it.uri == entry.uri }
            .plus(entry)

        _pinnedFiles.value = updated
        persistFiles(store, updated)
    }

    fun unpinFile(context: Context, uri: String) {
        val appContext = context.applicationContext
        val store = ensureStore(appContext)

        val updated = _pinnedFiles.value.filterNot { it.uri == uri }
        _pinnedFiles.value = updated
        persistFiles(store, updated)

        runCatching {
            appContext.contentResolver.releasePersistableUriPermission(
                Uri.parse(uri),
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    fun togglePinnedApp(context: Context, packageName: String) {
        val appContext = context.applicationContext
        val store = ensureStore(appContext)

        val current = _pinnedAppPackages.value
        val updated = if (packageName in current) {
            current.filterNot { it == packageName }
        } else {
            ensureWhitelisted(appContext, packageName)
            current + packageName
        }

        _pinnedAppPackages.value = updated
        persistApps(store, updated)
    }

    fun resolveQuickApps(context: Context): List<AllowedQuickApp> {
        val appContext = context.applicationContext
        ensureStore(appContext)
        val pm = appContext.packageManager

        return _pinnedAppPackages.value.mapNotNull { pkg ->
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
                ?: return@mapNotNull null
            if (pm.getLaunchIntentForPackage(pkg) == null) return@mapNotNull null

            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrDefault(pkg)
            AllowedQuickApp(
                packageName = pkg,
                label = label,
                isInstalled = true
            )
        }
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    private fun ensureStore(context: Context): SharedPreferences {
        if (prefs == null) init(context)
        return prefs!!
    }

    private fun ensureWhitelisted(context: Context, packageName: String) {
        runCatching {
            Whitelist.whitelist(packageName)
        }.onFailure {
            runCatching {
                Whitelist.init(context)
                Whitelist.whitelist(packageName)
            }
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getLaunchIntentForPackage(packageName) != null
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    val value = cursor.getString(idx)
                    if (!value.isNullOrBlank()) return value
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Document"
    }

    private fun resolveMimeType(context: Context, uri: Uri, name: String): String {
        val detected = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        if (!detected.isNullOrBlank()) return detected
        return if (name.endsWith(".pdf", ignoreCase = true)) {
            "application/pdf"
        } else {
            "application/octet-stream"
        }
    }

    private fun loadFiles(store: SharedPreferences): List<PinnedFile> {
        val raw = store.getString(KEY_PINNED_FILES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<PinnedFile>>(raw) }.getOrDefault(emptyList())
    }

    private fun persistFiles(store: SharedPreferences, files: List<PinnedFile>) {
        val encoded = json.encodeToString(files)
        store.edit { putString(KEY_PINNED_FILES, encoded) }
    }

    private fun loadApps(store: SharedPreferences): List<String> {
        val raw = store.getString(KEY_PINNED_APPS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    private fun persistApps(store: SharedPreferences, packages: List<String>) {
        val encoded = json.encodeToString(packages)
        store.edit { putString(KEY_PINNED_APPS, encoded) }
    }
}
