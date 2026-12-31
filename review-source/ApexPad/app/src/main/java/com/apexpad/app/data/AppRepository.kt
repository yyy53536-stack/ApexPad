package com.apexpad.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.apexpad.app.model.GameInfo

class AppRepository(private val context: Context) {

    private val knownGameKeywords = listOf(
        "game", "pubg", "cod", "minecraft", "roblox", "freefire", "garena",
        "clash", "brawl", "genshin", "fortnite", "fifa", "efootball", "pes",
        "asphalt", "subwaysurf", "temple", "emulator", "ppsspp", "retroarch",
        "dolphin", "aether", "citra", "drastic", "gta", "sonic", "mario", "arcade"
    )

    fun loadInstalledApps(prefs: PreferencesManager): List<GameInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seen = HashSet<String>()
        val result = ArrayList<GameInfo>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue

            val appInfo = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(pkg, 0)
                }
            } catch (_: Exception) {
                continue
            }

            val label = ri.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
            val icon = try {
                ri.loadIcon(pm)
            } catch (_: Exception) {
                null
            }

            val isGameFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appInfo.category == ApplicationInfo.CATEGORY_GAME
            } else {
                @Suppress("DEPRECATION")
                (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            }

            val lowerPkg = pkg.lowercase()
            val lowerLabel = label.lowercase()
            val isKeywordMatch = knownGameKeywords.any { lowerPkg.contains(it) || lowerLabel.contains(it) }

            result.add(
                GameInfo(
                    packageName = pkg,
                    label = label,
                    icon = icon,
                    isGame = isGameFlag || isKeywordMatch,
                    launchCount = prefs.getLaunchCount(pkg),
                    lastPlayed = prefs.getLastPlayed(pkg)
                )
            )
        }

        return result.sortedWith(
            compareByDescending<GameInfo> { it.lastPlayed }
                .thenByDescending { it.isGame }
                .thenBy { it.label.lowercase() }
        )
    }

    fun launchInSplitScreen(packageName: String): Boolean {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
        return try {
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            try {
                launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(launchIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
