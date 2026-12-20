package com.example.core.common

import android.os.Build

data class OemGuidance(
    val brandLabel: String,
    val batterySteps: List<String>,
    val buttonRemapSteps: List<String>,
)

object DeviceManufacturerHelper {
    fun getGuidance(manufacturer: String = Build.MANUFACTURER): OemGuidance {
        val m = manufacturer.lowercase()
        return when {
            "xiaomi" in m || "redmi" in m || "poco" in m -> OemGuidance(
                brandLabel = "Xiaomi / Redmi / POCO",
                batterySteps = listOf(
                    "Open Settings → Apps → Manage apps → MAX.",
                    "Enable Autostart so alarms survive reboots.",
                    "Set Battery saver to 'No restrictions'.",
                    "Lock MAX in Recents if reminders are delayed."
                ),
                buttonRemapSteps = listOf(
                    "Open Settings → Additional settings → Gesture shortcuts.",
                    "Assign Double press Power or Back Tap to launch Digital Assistant.",
                    "Select MAX as your optional voice capture assistant."
                )
            )
            "samsung" in m -> OemGuidance(
                brandLabel = "Samsung Galaxy",
                batterySteps = listOf(
                    "Open Settings → Apps → MAX → Battery → select Unrestricted.",
                    "Open Device care → Battery → Background usage limits.",
                    "Add MAX to 'Never auto sleeping apps'."
                ),
                buttonRemapSteps = listOf(
                    "Open Settings → Advanced features → Side button.",
                    "Under Double press, choose Open app → MAX Quick Capture.",
                    "Alternatively, add the MAX Quick Settings tile to your top shade."
                )
            )
            "oneplus" in m || "oppo" in m || "realme" in m -> OemGuidance(
                brandLabel = "OnePlus / OPPO / Realme",
                batterySteps = listOf(
                    "Open Settings → Apps → App management → MAX → Battery usage.",
                    "Enable 'Allow foreground activity' and 'Allow background activity'.",
                    "Enable Auto-launch so exact alarms recover after restarts."
                ),
                buttonRemapSteps = listOf(
                    "Open Settings → Additional settings → Power button.",
                    "Set Press and hold to Voice Assistant, or pin the MAX widget on your Home screen."
                )
            )
            "vivo" in m || "iqoo" in m -> OemGuidance(
                brandLabel = "Vivo / iQOO",
                batterySteps = listOf(
                    "Open Settings → Battery → Background power consumption management.",
                    "Set MAX to 'High background power consumption'.",
                    "Enable Autostart inside iManager → App manager."
                ),
                buttonRemapSteps = listOf(
                    "Open Settings → Shortcuts & accessibility → Smart click / Quick action.",
                    "Choose MAX Quick Capture or use the Quick Settings tile for one-tap start."
                )
            )
            else -> OemGuidance(
                brandLabel = if (manufacturer.isBlank()) "Android Device" else manufacturer.replaceFirstChar { it.uppercase() },
                batterySteps = listOf(
                    "Open Settings → Apps → MAX → App battery usage.",
                    "Choose 'Unrestricted' so scheduled alarms fire precisely.",
                    "Confirm Exact Alarms and Notifications are allowed."
                ),
                buttonRemapSteps = listOf(
                    "Add the MAX Quick Settings tile to your notification shade.",
                    "Pin the MAX Home or Lock-screen widget for one-tap recording.",
                    "On Pixel/stock Android, opt into Assistant role or Quick Tap to launch MAX."
                )
            )
        }
    }
}
