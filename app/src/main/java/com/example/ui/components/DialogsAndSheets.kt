package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ApiRequestDraft
import com.example.data.model.HttpMethod
import com.example.data.model.RequestSettings
import com.example.ui.theme.CodeSmallTextStyle
import com.example.ui.theme.PulseTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MethodPickerSheet(
    selectedMethod: HttpMethod,
    onSelect: (HttpMethod) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "HTTP Method",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            HttpMethod.entries.forEach { method ->
                val isSelected = method == selectedMethod
                val color = PulseTheme.semantic.colorForMethod(method.label)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) color.copy(alpha = 0.14f) else PulseTheme.semantic.editorBackground,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) color.copy(alpha = 0.6f) else PulseTheme.semantic.subtleDivider,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(method) }
                        .testTag("method_option_${method.label.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MethodBadge(method = method)
                            Text(
                                text = when (method) {
                                    HttpMethod.GET -> "Retrieve resource"
                                    HttpMethod.POST -> "Create or submit payload"
                                    HttpMethod.PUT -> "Replace resource"
                                    HttpMethod.PATCH -> "Partially update resource"
                                    HttpMethod.DELETE -> "Delete resource"
                                    HttpMethod.HEAD -> "Headers only, no body"
                                    HttpMethod.OPTIONS -> "Inspect allowed methods"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = color)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SaveRequestDialog(
    draft: ApiRequestDraft,
    onSave: (name: String, collection: String, overwrite: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(draft) {
        mutableStateOf(
            draft.name.ifBlank { "${draft.method.label} ${draft.url.substringAfter("://").take(26)}" }
        )
    }
    var collection by remember(draft) { mutableStateOf(draft.collection.ifBlank { "General" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Request") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Request Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_request_name_input"),
                )
                OutlinedTextField(
                    value = collection,
                    onValueChange = { collection = it },
                    label = { Text("Collection / Folder") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_request_collection_input"),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MethodBadge(method = draft.method, compact = true)
                    Text(
                        text = draft.url,
                        style = CodeSmallTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (draft.savedId != null) {
                    OutlinedButton(onClick = { onSave(name, collection, false) }) {
                        Text("Save Copy")
                    }
                }
                Button(
                    onClick = { onSave(name, collection, draft.savedId != null) },
                    modifier = Modifier.testTag("confirm_save_request_button"),
                ) {
                    Text(if (draft.savedId != null) "Update" else stringResource(R.string.action_save))
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurlExportSheet(
    curlCommand: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Export as cURL",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PulseTheme.semantic.editorBackground,
                border = BorderStroke(1.dp, PulseTheme.semantic.editorBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectionContainer {
                    Text(
                        text = curlCommand,
                        style = CodeSmallTextStyle.copy(color = PulseTheme.semantic.syntaxString),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp),
                    )
                }
            }
            Button(
                onClick = onCopy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("copy_curl_confirm_button"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Copy cURL Command")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: RequestSettings,
    onApply: (timeoutSeconds: Int, followRedirects: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var timeout by remember(settings) { mutableFloatStateOf(settings.timeoutSeconds.toFloat()) }
    var followRedirects by remember(settings) { mutableStateOf(settings.followRedirects) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Request Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Timeout", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${timeout.roundToInt()} s",
                        style = CodeSmallTextStyle.copy(color = MaterialTheme.colorScheme.primary),
                    )
                }
                Slider(
                    value = timeout,
                    onValueChange = { timeout = it },
                    valueRange = 5f..120f,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Follow Redirects", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Automatically follow HTTP 3xx Location headers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = followRedirects,
                    onCheckedChange = { followRedirects = it },
                )
            }

            Button(
                onClick = {
                    onApply(timeout.roundToInt(), followRedirects)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Apply Settings")
            }
        }
    }
}
