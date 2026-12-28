package com.example.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject

enum class PlatformModuleId(
    val title: String,
    val backingScope: String,
    val mappedTab: PlatformTab? = null,
) {
    HOME(
        title = "Home Hub",
        backingScope = "App-private dashboard preferences & status summary",
        mappedTab = PlatformTab.HOME,
    ),
    COLLATERAL(
        title = "Web3 IP Collateral Wallet",
        backingScope = "Base RPC (INTERNET) + app-private vault store + wallet callbacks",
        mappedTab = PlatformTab.COLLATERAL,
    ),
    TOKENIZE(
        title = "Anika Tokenization Studio",
        backingScope = "Base/BSC RPC (INTERNET) + local proposals & IP metadata drafts",
        mappedTab = PlatformTab.TOKENIZE,
    ),
    EXPORT(
        title = "Royalty & Profit Export Center",
        backingScope = "Zero-permission Storage Access Framework (Save/Share)",
        mappedTab = PlatformTab.EXPORT,
    ),
    TEST(
        title = "Connections & Diagnostics",
        backingScope = "Live RPC probes + diagnostic storage round-trip + WorkManager",
        mappedTab = PlatformTab.TEST,
    ),
    CASINO(
        title = "Optional Casino Lounge",
        backingScope = "App-private virtual chip bankroll & round history store",
        mappedTab = null,
    ),
}

data class ModulePermissionState(
    val moduleId: PlatformModuleId,
    val canRead: Boolean = true,
    val canWrite: Boolean = true,
) {
    val isFullAccess: Boolean get() = canRead && canWrite
}

data class ModulePermissionSnapshot(
    val autoActivateOnLaunch: Boolean = true,
    val permissions: List<ModulePermissionState> = defaultAllEnabled(),
) {
    val fullAccessCount: Int get() = permissions.count { it.isFullAccess }
    val totalCount: Int get() = permissions.size
    val allReadWriteActive: Boolean get() = permissions.all { it.isFullAccess }

    fun forModule(moduleId: PlatformModuleId): ModulePermissionState =
        permissions.firstOrNull { it.moduleId == moduleId }
            ?: ModulePermissionState(moduleId = moduleId, canRead = true, canWrite = true)

    companion object {
        fun defaultAllEnabled(): List<ModulePermissionState> =
            PlatformModuleId.entries.map {
                ModulePermissionState(moduleId = it, canRead = true, canWrite = true)
            }
    }
}

data class SystemPermissionSummary(
    val internetGranted: Boolean,
    val notificationsGranted: Boolean,
    val notificationsRuntimeRequired: Boolean,
    val zeroPermissionSafReady: Boolean = true,
) {
    companion object {
        fun inspect(context: Context): SystemPermissionSummary {
            val internetGrantedCheck = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.INTERNET,
            ) == PackageManager.PERMISSION_GRANTED
            val internetInManifest = runCatching {
                @Suppress("DEPRECATION")
                val pkgInfo = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_PERMISSIONS,
                )
                pkgInfo.requestedPermissions?.contains(Manifest.permission.INTERNET) == true
            }.getOrDefault(false)
            val internet = internetGrantedCheck || internetInManifest
            val runtimeNotifRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            val notifGranted = if (runtimeNotifRequired) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            return SystemPermissionSummary(
                internetGranted = internet,
                notificationsGranted = notifGranted,
                notificationsRuntimeRequired = runtimeNotifRequired,
                zeroPermissionSafReady = true,
            )
        }
    }
}

interface ModulePermissionStore {
    fun load(): ModulePermissionSnapshot
    fun save(snapshot: ModulePermissionSnapshot)

    /**
     * Automatically activates Read & Write for all modules when auto-activation is enabled
     * or when called explicitly by the user.
     */
    fun activateAll(keepAutoActivateSetting: Boolean = true): ModulePermissionSnapshot {
        val current = load()
        val next = ModulePermissionSnapshot(
            autoActivateOnLaunch = if (keepAutoActivateSetting) current.autoActivateOnLaunch else true,
            permissions = ModulePermissionSnapshot.defaultAllEnabled(),
        )
        save(next)
        return next
    }

    fun ensureAutoActivated(): ModulePermissionSnapshot {
        val current = load()
        return if (current.autoActivateOnLaunch && !current.allReadWriteActive) {
            activateAll(keepAutoActivateSetting = true)
        } else {
            current
        }
    }

    /**
     * Ensures the requested module has Read (and optionally Write) permission before executing
     * a transaction engine operation. Automatically activates when autoActivateOnLaunch is true.
     */
    fun ensureModuleAccess(
        moduleId: PlatformModuleId,
        requiresWrite: Boolean = true,
    ): Result<ModulePermissionState> {
        val current = load()
        val perm = current.forModule(moduleId)
        val satisfied = perm.canRead && (!requiresWrite || perm.canWrite)
        if (satisfied) return Result.success(perm)

        if (current.autoActivateOnLaunch) {
            val upgraded = current.copy(
                permissions = current.permissions.map {
                    if (it.moduleId == moduleId) {
                        it.copy(canRead = true, canWrite = if (requiresWrite) true else it.canWrite)
                    } else {
                        it
                    }
                },
            )
            save(upgraded)
            return Result.success(upgraded.forModule(moduleId))
        }

        val missing = if (!perm.canRead) "Read & Write" else "Write"
        return Result.failure(
            IllegalStateException("${moduleId.title} requires $missing permission. Enable it in the Test tab or turn on Auto-Activate."),
        )
    }
}

class InMemoryModulePermissionStore(
    initial: ModulePermissionSnapshot = ModulePermissionSnapshot(),
) : ModulePermissionStore {
    private var snapshot: ModulePermissionSnapshot = initial

    override fun load(): ModulePermissionSnapshot = snapshot
    override fun save(snapshot: ModulePermissionSnapshot) {
        this.snapshot = snapshot
    }
}

class PrefsModulePermissionStore(context: Context) : ModulePermissionStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "anika_module_permissions",
        Context.MODE_PRIVATE,
    )

    override fun load(): ModulePermissionSnapshot {
        val autoActivate = prefs.getBoolean(KEY_AUTO_ACTIVATE, true)
        val raw = prefs.getString(KEY_PERMISSIONS_JSON, null)
            ?: return ModulePermissionSnapshot(
                autoActivateOnLaunch = autoActivate,
                permissions = ModulePermissionSnapshot.defaultAllEnabled(),
            )
        val parsed = runCatching {
            val arr = JSONArray(raw)
            val byId = mutableMapOf<PlatformModuleId, ModulePermissionState>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = PlatformModuleId.entries.firstOrNull { it.name == obj.optString("moduleId") }
                    ?: continue
                val canRead = obj.optBoolean("canRead", true)
                val canWrite = canRead && obj.optBoolean("canWrite", true)
                byId[id] = ModulePermissionState(
                    moduleId = id,
                    canRead = canRead,
                    canWrite = canWrite,
                )
            }
            PlatformModuleId.entries.map { id ->
                byId[id] ?: ModulePermissionState(moduleId = id, canRead = true, canWrite = true)
            }
        }.getOrElse {
            ModulePermissionSnapshot.defaultAllEnabled()
        }
        return ModulePermissionSnapshot(
            autoActivateOnLaunch = autoActivate,
            permissions = parsed,
        )
    }

    override fun save(snapshot: ModulePermissionSnapshot) {
        val arr = JSONArray()
        snapshot.permissions.forEach { state ->
            arr.put(
                JSONObject().apply {
                    put("moduleId", state.moduleId.name)
                    put("canRead", state.canRead)
                    put("canWrite", state.canRead && state.canWrite)
                },
            )
        }
        prefs.edit()
            .putBoolean(KEY_AUTO_ACTIVATE, snapshot.autoActivateOnLaunch)
            .putString(KEY_PERMISSIONS_JSON, arr.toString())
            .apply()
    }

    companion object {
        private const val KEY_AUTO_ACTIVATE = "auto_activate_on_launch"
        private const val KEY_PERMISSIONS_JSON = "permissions_json"
    }
}
