package com.flipanddown.app.ui.components

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.flipanddown.app.R

internal fun batteryStatus(restricted: Boolean?, exempt: Boolean) =
    listOfNotNull(
        restricted?.let { if (it) R.string.power_restricted else R.string.power_allowed },
        if (exempt) R.string.power_exempt else R.string.power_standard,
    )

private fun Context.readBatteryStatus() =
    batteryStatus(
        if (Build.VERSION.SDK_INT >= 28)
            getSystemService(ActivityManager::class.java).isBackgroundRestricted
        else null,
        getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName),
    )

private fun Context.extraPowerSettings(): Intent? {
    val intent =
        Intent("com.transsion.batterylab.app_saving").setPackage("com.transsion.batterylab")
    val info =
        packageManager
            .resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo ?: return null
    if (
        !info.exported ||
            !info.enabled ||
            info.permission?.let {
                checkSelfPermission(it) != android.content.pm.PackageManager.PERMISSION_GRANTED
            } == true
    )
        return null
    return intent
}

@Composable
fun BatteryGuide() {
    val context = LocalContext.current
    var status by remember(context) { mutableStateOf(emptyList<Int>()) }
    var extra by remember(context) { mutableStateOf<Intent?>(null) }
    LifecycleResumeEffect(context) {
        status = context.readBatteryStatus()
        extra = context.extraPowerSettings()
        onPauseOrDispose {}
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Label(str(R.string.power_title), size = 17, bold = true)
        status.forEach { Label(str(it), size = 15, bold = true) }
        Label(str(R.string.power_limits), size = 13, muted = true)
        Label(str(R.string.power_why), size = 14)
        Action(str(R.string.app_info), Modifier.fillMaxWidth()) {
            context.open(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                )
            )
        }
        extra?.let { intent ->
            Label(str(R.string.power_extra), size = 14)
            Link(str(R.string.power_extra_button), Modifier.fillMaxWidth(), true) {
                context.open(intent)
            }
        }
    }
    Rule()
}
