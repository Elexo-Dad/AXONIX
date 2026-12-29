package com.axonix.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector

/** Tool destinations. Each one opens its own screen; none of them pretends to work yet. */
enum class ToolFeature(val key: String, val label: String, val description: String) {
    MACRO("macro", "Macro", "Record and replay touch sequences for supported games."),
    GFX_TOOL("gfx_tool", "GFX Tool", "Adjust graphics presets for supported games."),
    CROSSHAIR("crosshair", "Crosshair", "Show a custom crosshair over your games."),
    SENSITIVITY("sensitivity", "Sensitivity", "Manage touch sensitivity presets for supported games."),
    FPS_METER("fps_meter", "FPS Meter", "Show a live frame rate indicator while you play."),
    RECORD("record", "Record", "Capture gameplay video from your games."),
    FPS_BOOST("fps_boost", "FPS Boost", "Free memory and reduce background load before you play.");

    val icon: ImageVector
        get() = when (this) {
            MACRO -> Icons.Outlined.Tune
            GFX_TOOL -> Icons.Outlined.Monitor
            CROSSHAIR -> Icons.Outlined.MyLocation
            SENSITIVITY -> Icons.AutoMirrored.Outlined.ShowChart
            FPS_METER -> Icons.Outlined.Speed
            RECORD -> Icons.Outlined.FiberManualRecord
            FPS_BOOST -> Icons.Outlined.Speed
        }

    companion object {
        val gameTools: List<ToolFeature> = listOf(MACRO, GFX_TOOL, CROSSHAIR, SENSITIVITY, FPS_METER, RECORD)

        fun fromKey(key: String?): ToolFeature? = entries.firstOrNull { it.key == key }
    }
}
