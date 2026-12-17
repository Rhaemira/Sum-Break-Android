package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Manages switching the active Android launcher `<activity-alias>` so users can match the
 * home-screen Sum Break icon to their chosen theme palette or pick an independent icon style.
 */
object AppIconManager {

    private val aliasMap: Map<AppThemeOption, String> = mapOf(
        AppThemeOption.OBSIDIAN to "com.example.LauncherObsidian",
        AppThemeOption.TWILIGHT to "com.example.LauncherTwilight",
        AppThemeOption.GRAPHITE to "com.example.LauncherGraphite",
        AppThemeOption.EMERALD to "com.example.LauncherEmerald",
        AppThemeOption.CRIMSON to "com.example.LauncherCrimson",
        AppThemeOption.AMETHYST to "com.example.LauncherAmethyst",
        AppThemeOption.SUNSET to "com.example.LauncherSunset",
        AppThemeOption.MONOCHROME to "com.example.LauncherMonochrome",
    )

    fun aliasNameFor(option: AppThemeOption): String =
        aliasMap[option] ?: "com.example.LauncherObsidian"

    fun allAliasNames(): Collection<String> = aliasMap.values

    fun applyIconTheme(context: Context, option: AppThemeOption) {
        val pm = context.packageManager ?: return
        val pkg = context.packageName
        val targetAlias = aliasNameFor(option)

        // Check if already active to avoid unnecessary launcher cache invalidation
        val targetComponent = ComponentName(pkg, targetAlias)
        val currentState = runCatching { pm.getComponentEnabledSetting(targetComponent) }.getOrNull()
        val targetAlreadyEnabled = currentState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        val anyOtherEnabled = aliasMap.values.any { alias ->
            if (alias == targetAlias) false
            else {
                val st = runCatching { pm.getComponentEnabledSetting(ComponentName(pkg, alias)) }.getOrNull()
                st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }
        }
        if (targetAlreadyEnabled && !anyOtherEnabled) return

        // Enable target alias first so there is never a window where zero launcher icons exist
        runCatching {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
        aliasMap.values.forEach { alias ->
            if (alias != targetAlias) {
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, alias),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }
    }
}
