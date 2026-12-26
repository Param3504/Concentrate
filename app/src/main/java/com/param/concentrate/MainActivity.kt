package com.param.concentrate

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                ConcentrateScreen()
            }
        }
    }
}

private data class InternetApp(val label: String, val packageName: String)

@Composable
private fun ConcentrateScreen() {
    val context = LocalContext.current
    val running by FocusVpnService.running.collectAsState()
    val apps by produceState(initialValue = emptyList<InternetApp>(), context) {
        value = withContext(Dispatchers.IO) { loadInternetApps(context) }
    }
    var keepOnline by rememberSaveable { mutableStateOf(setOf<String>()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startFocus(context, keepOnline)
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().systemBarsPadding().padding(20.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (running) {
                    stringResource(R.string.focus_on_status)
                } else {
                    stringResource(R.string.focus_off_status)
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (running) {
                OutlinedButton(
                    onClick = { stopFocus(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.stop_focus))
                }
            } else {
                Button(
                    onClick = {
                        val consent = VpnService.prepare(context)
                        if (consent == null) {
                            startFocus(context, keepOnline)
                        } else {
                            permissionLauncher.launch(consent)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.start_focus))
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.keep_online),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(apps, key = { it.packageName }) { app ->
                    val checked = app.packageName in keepOnline
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = checked,
                                enabled = !running,
                                role = Role.Checkbox
                            ) { isChecked ->
                                keepOnline = if (isChecked) {
                                    keepOnline + app.packageName
                                } else {
                                    keepOnline - app.packageName
                                }
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            enabled = !running
                        )
                        Text(text = app.label, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}

private fun startFocus(context: Context, keepOnline: Set<String>) {
    val intent = Intent(context, FocusVpnService::class.java)
        .setAction(FocusVpnService.ACTION_START)
        .putStringArrayListExtra(FocusVpnService.EXTRA_KEEP_ONLINE, ArrayList(keepOnline))
    context.startService(intent)
}

private fun stopFocus(context: Context) {
    val intent = Intent(context, FocusVpnService::class.java)
        .setAction(FocusVpnService.ACTION_STOP)
    context.startService(intent)
}

private fun loadInternetApps(context: Context): List<InternetApp> {
    val pm = context.packageManager
    return installedPackages(pm)
        .asSequence()
        .filter { it.packageName != context.packageName }
        .filter { it.requestedPermissions?.contains(Manifest.permission.INTERNET) == true }
        .mapNotNull { info ->
            val applicationInfo = info.applicationInfo ?: return@mapNotNull null
            InternetApp(pm.getApplicationLabel(applicationInfo).toString(), info.packageName)
        }
        .sortedWith(compareBy<InternetApp>(String.CASE_INSENSITIVE_ORDER) { it.label })
        .toList()
}

private fun installedPackages(pm: PackageManager): List<PackageInfo> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getInstalledPackages(
            PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
        )
    } else {
        @Suppress("DEPRECATION")
        pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
    }
}
