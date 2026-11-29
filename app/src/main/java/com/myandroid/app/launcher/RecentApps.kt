package com.myandroid.app.launcher

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Eine zuletzt benutzte App und wann. */
data class RecentApp(val app: LauncherApp, val lastUsedMillis: Long)

/**
 * Welche Apps du zuletzt benutzt hast – aus der Android-Nutzungsstatistik.
 * Braucht einmal die Erlaubnis "Zugriff auf Nutzungsdaten" (bleibt auf dem Handy).
 */
object RecentAppsSource {

    fun hasAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun requestAccess(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Die letzten Apps (neueste zuerst), nur Apps, die im Launcher vorkommen. */
    suspend fun recent(context: Context, apps: List<LauncherApp>, limit: Int = 12): List<RecentApp> =
        withContext(Dispatchers.IO) {
            if (!hasAccess(context)) return@withContext emptyList()
            val usm = context.getSystemService(UsageStatsManager::class.java)
            val now = System.currentTimeMillis()
            val stats = runCatching {
                usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 3L * 24 * 60 * 60 * 1000, now)
            }.getOrDefault(emptyList())
            val byPackage = apps.groupBy { it.component.packageName }
            stats
                .filter { it.lastTimeUsed > 0 && it.totalTimeInForeground > 0 && it.packageName != context.packageName }
                .groupBy { it.packageName }
                .mapNotNull { (pkg, list) ->
                    val app = byPackage[pkg]?.firstOrNull() ?: return@mapNotNull null
                    RecentApp(app, list.maxOf { it.lastTimeUsed })
                }
                .sortedByDescending { it.lastUsedMillis }
                .take(limit)
        }
}
