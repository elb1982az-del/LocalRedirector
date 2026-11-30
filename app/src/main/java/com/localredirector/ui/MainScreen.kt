package com.localredirector.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Dialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PasswordVisualTransformation
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localredirector.MainViewModel
import com.localredirector.RedirectService
import com.localredirector.model.ProxyConfig
import com.localredirector.util.Constants
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ArrowDropDown

@Composable
fun MainScreen(viewModel: MainViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) {
    val isRunning by viewModel.running.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val proxyConfig by viewModel.proxyCfg.collectAsStateWithLifecycle()

    var showLogs by remember { mutableStateOf(false) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    MaterialTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Status Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isRunning) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isRunning) "RUNNING" else "STOPPED",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isRunning) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                painter = painterResource(
                                    id = if (isRunning) Icons.Filled.CheckCircle else Icons.Filled.Cancel
                                ),
                                contentDescription = null,
                                tint = if (isRunning) Color.Green else Color.Red
                            )
                        }
                        Text(
                            text = if (isRunning) "Redirecting all local traffic via mitmproxy"
                            else "Tap START to begin capture",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Proxy Config Card
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Upstream Proxy (SOCKS5/HTTP)", style = MaterialTheme.typography.titleMedium)
                        ProxyConfigInput(
                            proxyConfig = proxyConfig,
                            onChange = viewModel::updCfg,
                            dropdownExpanded = dropdownExpanded,
                            onDropdownToggle = { dropdownExpanded = !dropdownExpanded }
                        )
                    }
                }

                // Control Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = { viewModel.toggle() },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Text(text = if (isRunning) "STOP" else "START", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { showLogs = true },
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        Text(text = "LOGS", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Recent logs preview
                Card(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Recent Logs", style = MaterialTheme.typography.titleMedium)
                            Text("${logs.size} entries", style = MaterialTheme.typography.bodySmall)
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                reverseLayout = true
                            ) {
                                items(logs.take(20).reversed()) { log ->
                                    Text(
                                        text = log,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Logs dialog
            if (showLogs) {
                LogDialog(logs = logs, onDismiss = { showLogs = false })
            }
        }
    }
}

@Composable
fun ProxyConfigInput(
    proxyConfig: ProxyConfig,
    onChange: (ProxyConfig) -> Unit,
    dropdownExpanded: Boolean,
    onDropdownToggle: () -> Unit
) {
    var enabled by remember { mutableStateOf(proxyConfig.enabled) }
    var type by remember { mutableStateOf(proxyConfig.type) }
    var host by remember { mutableStateOf(proxyConfig.host) }
    var port by remember { mutableStateOf(proxyConfig.port.toString()) }
    var username by remember { mutableStateOf(proxyConfig.username) }
    var password by remember { mutableStateOf(proxyConfig.password) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Enabled")
            Switch(checked = enabled, onCheckedChange = { enabled = it; update() })
        }

        ExposedDropdownMenuBox(expanded = dropdownExpanded, onExpandedChange = onDropdownToggle) {
            TextField(
                value = type.name,
                onValueChange = {},
                label = { Text("Type") },
                readOnly = true,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = null
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = onDropdownToggle
            ) {
                ProxyConfig.ProxyType.values().forEach { t ->
                    DropdownMenuItem(
                        text = { Text(t.name) },
                        onClick = { type = t; update(); onDropdownToggle() }
                    )
                }
            }
        }

        OutlinedTextField(
            value = host, onValueChange = { host = it; update() },
            label = { Text("Host") }, modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = port, onValueChange = { port = it; update() },
            label = { Text("Port") }, modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            value = username, onValueChange = { username = it; update() },
            label = { Text("Username (optional)") }, modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = password, onValueChange = { password = it; update() },
            label = { Text("Password (optional)") }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, visualTransformation = PasswordVisualTransformation()
        )
    }

    fun update() {
        onChange(ProxyConfig(
            enabled = enabled,
            type = type,
            host = host,
            port = port.toIntOrNull() ?: 9050,
            username = username,
            password = password
        ))
    }
}

@Composable
fun LogDialog(logs: List<String>, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.padding(16.dp).size(400.dp, 600.dp)) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Full Logs", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(logs.reversed()) { log ->
                        Text(
                            text = log,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}