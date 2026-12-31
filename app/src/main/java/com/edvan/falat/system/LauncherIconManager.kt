package com.edvan.falat.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.edvan.falat.ui.theme.AccentPreset

/**
 * Safely switches between the six static launcher [activity-alias] declarations in AndroidManifest.
 * Guarantees at least one launcher component remains active at every step of the transition.
 */
object LauncherIconManager {

    fun componentNameFor(context: Context, preset: AccentPreset): ComponentName =
        ComponentName(context.packageName, preset.launcherAliasClassName)

    fun isEffectivelyEnabled(context: Context, preset: AccentPreset): Boolean {
        val state = context.packageManager.getComponentEnabledSetting(componentNameFor(context, preset))
        return when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED -> false
            else -> preset == AccentPreset.ROSE
        }
    }

    fun activePresets(context: Context): List<AccentPreset> =
        AccentPreset.entries.filter { isEffectivelyEnabled(context, it) }

    /**
     * Enables the target launcher alias FIRST with [PackageManager.DONT_KILL_APP],
     * then disables all non-matching aliases so the OS launcher never observes zero launchers.
     */
    fun applyPreset(context: Context, targetPreset: AccentPreset): Boolean {
        val pm = context.packageManager
        val currentlyActive = activePresets(context)
        if (currentlyActive.size == 1 && currentlyActive.first() == targetPreset) {
            return true
        }

        return runCatching {
            val targetCn = componentNameFor(context, targetPreset)
            if (!isEffectivelyEnabled(context, targetPreset)) {
                pm.setComponentEnabledSetting(
                    targetCn,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            for (other in AccentPreset.entries) {
                if (other == targetPreset) continue
                if (isEffectivelyEnabled(context, other)) {
                    pm.setComponentEnabledSetting(
                        componentNameFor(context, other),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            true
        }.getOrDefault(false)
    }
}
