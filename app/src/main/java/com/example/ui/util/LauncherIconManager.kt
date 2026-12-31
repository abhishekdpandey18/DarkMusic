package com.example.ui.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.domain.model.LauncherIconStyle

/**
 * Safely switches the app's launcher icon using manifest <activity-alias> entries.
 * Only the selected alias remains enabled; all other aliases are disabled without killing the app.
 */
object LauncherIconManager {

    fun applyLauncherIcon(context: Context, style: LauncherIconStyle): Boolean {
        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            LauncherIconStyle.entries.forEach { entry ->
                val component = ComponentName(pkg, entry.aliasClassName)
                val targetState = if (entry == style) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                if (pm.getComponentEnabledSetting(component) != targetState) {
                    pm.setComponentEnabledSetting(
                        component,
                        targetState,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            true
        }.getOrDefault(false)
    }
}
