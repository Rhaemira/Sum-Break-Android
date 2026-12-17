package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Manages switching the active Android launcher `<activity-alias>` so users can match the
 * home-screen Sum Break icon to their chosen theme palette or pick an independent icon style.
 */
object AppIconManager {

    private const val DEFAULT_ENABLED_ALIAS = "com.example.LauncherObsidian"

    private val aliasMap: Map<AppThemeOption, String> = mapOf(
        AppThemeOption.OBSIDIAN to DEFAULT_ENABLED_ALIAS,
        AppThemeOption.TWILIGHT to "com.example.LauncherTwilight",
        AppThemeOption.GRAPHITE to "com.example.LauncherGraphite",
        AppThemeOption.EMERALD to "com.example.LauncherEmerald",
        AppThemeOption.CRIMSON to "com.example.LauncherCrimson",
        AppThemeOption.AMETHYST to "com.example.LauncherAmethyst",
        AppThemeOption.SUNSET to "com.example.LauncherSunset",
        AppThemeOption.MONOCHROME to "com.example.LauncherMonochrome",
    )

    fun aliasNameFor(option: AppThemeOption): String =
        aliasMap[option] ?: DEFAULT_ENABLED_ALIAS

    fun allAliasNames(): Collection<String> = aliasMap.values

    internal fun isAliasEffectivelyEnabled(aliasName: String, componentEnabledState: Int): Boolean {
        return when (componentEnabledState) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> aliasName == DEFAULT_ENABLED_ALIAS
            else -> false
        }
    }

    fun applyIconTheme(context: Context, option: AppThemeOption): Boolean {
        val pm = context.packageManager ?: return false
        val pkg = context.packageName
        val targetAlias = aliasNameFor(option)
        val targetComponent = ComponentName(pkg, targetAlias)

        val currentTargetState = runCatching {
            pm.getComponentEnabledSetting(targetComponent)
        }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)

        val targetAlreadyActive = isAliasEffectivelyEnabled(targetAlias, currentTargetState)
        val otherEnabledAliases = aliasMap.values.filter { alias ->
            if (alias == targetAlias) {
                false
            } else {
                val st = runCatching {
                    pm.getComponentEnabledSetting(ComponentName(pkg, alias))
                }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                isAliasEffectivelyEnabled(alias, st)
            }
        }

        if (targetAlreadyActive && otherEnabledAliases.isEmpty()) {
            return false
        }

        // Enable target alias first so the launcher always sees at least one active entry
        if (!targetAlreadyActive) {
            runCatching {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }

        otherEnabledAliases.forEach { alias ->
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, alias),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
        return true
    }
}
