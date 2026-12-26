package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ApiKeyLocation
import com.example.data.model.ApiRequestDraft
import com.example.data.model.AuthType
import com.example.data.model.BodyMode
import com.example.data.model.QuickHeaderPresets
import com.example.data.model.ResponseState
import com.example.data.model.StarterApiPresets
import com.example.data.util.JsonCheckResult
import com.example.data.util.UrlTool
import com.example.ui.theme.CodeSmallTextStyle
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseTheme
import com.example.ui.viewmodel.ComposerTab

@Composable
fun RequestComposerScreen(
    draft: ApiRequestDraft,
    activeTab: ComposerTab,
    responseState: ResponseState,
    jsonStatus: JsonCheckResult,
    onTabSelected: (ComposerTab) -> Unit,
    onMethodClick: () -> Unit,
    onUrlChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onCancelClick: () -> Unit,
    onAddParam: () -> Unit,
    onUpdateParam: (id: String, key: String, value: String, enabled: Boolean) -> Unit,
    onDeleteParam: (id: String) -> Unit,
    onAddHeader: (key: String, value: String) -> Unit,
    onUpdateHeader: (id: String, key: String, value: String, enabled: Boolean) -> Unit,
    onDeleteHeader: (id: String) -> Unit,
    onBodyModeSelected: (BodyMode) -> Unit,
    onRawBodyChange: (String) -> Unit,
    onFormatJson: () -> Unit,
    onMinifyJson: () -> Unit,
    onInsertSampleJson: () -> Unit,
    onAddFormField: () -> Unit,
    onUpdateFormField: (id: String, key: String, value: String, enabled: Boolean) -> Unit,
    onDeleteFormField: (id: String) -> Unit,
    onAuthTypeChange: (AuthType) -> Unit,
    onBearerTokenChange: (String) -> Unit,
    onBasicAuthChange: (String, String) -> Unit,
    onApiKeyAuthChange: (String, String, ApiKeyLocation) -> Unit,
    onLoadPreset: (ApiRequestDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val isLoading = responseState is ResponseState.Loading
    val activeParamsCount = draft.queryParams.count { it.enabled && it.key.isNotBlank() }
    val activeHeadersCount = draft.headers.count { it.enabled && it.key.isNotBlank() }
    val hasBody = draft.method.supportsBody && draft.bodyMode != BodyMode.NONE &&
        (draft.rawBody.isNotBlank() || draft.formFields.any { it.enabled && it.key.isNotBlank() })
    val hasAuth = draft.auth.type != AuthType.NONE

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Unified Method + URL Request Bar
        RequestAddressBar(
            draft = draft,
            isLoading = isLoading,
            onMethodClick = onMethodClick,
            onUrlChange = onUrlChange,
            onSendClick = {
                focusManager.clearFocus()
                onSendClick()
            },
            onCancelClick = onCancelClick,
        )

        // Subtle live final URL preview when query params or query API key are active
        val finalUrl = remember(draft.url, draft.queryParams, draft.auth) {
            UrlTool.buildFinalUrl(draft)
        }
        if (activeParamsCount > 0 || (draft.auth.type == AuthType.API_KEY && draft.auth.apiKeyLocation == ApiKeyLocation.QUERY)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, PulseTheme.semantic.subtleDivider),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "RESOLVED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = finalUrl.ifBlank { "—" },
                        style = CodeSmallTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Quick-try public endpoint pills
        if (draft.url.isBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "TRY AN ENDPOINT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StarterApiPresets) { preset ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onLoadPreset(preset.draft) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MethodBadge(method = preset.draft.method, compact = true)
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Segmented Composer Tabs: Params | Headers | Body | Auth
        ComposerTabStrip(
            activeTab = activeTab,
            paramsCount = activeParamsCount,
            headersCount = activeHeadersCount,
            hasBody = hasBody,
            hasAuth = hasAuth,
            onTabSelected = onTabSelected,
        )

        // Editor Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, PulseTheme.semantic.editorBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                label = "composer_tab_content",
            ) { tab ->
                Box(modifier = Modifier.padding(14.dp)) {
                    when (tab) {
                        ComposerTab.PARAMS -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeaderRow(
                                    title = "Query Parameters",
                                    subtitle = "Encoded and appended automatically to the URL",
                                )
                                KeyValueEditorList(
                                    rows = draft.queryParams,
                                    keyPlaceholder = "param_name",
                                    valuePlaceholder = "value",
                                    addButtonLabel = "Add Parameter",
                                    testTagPrefix = "param",
                                    onAdd = onAddParam,
                                    onUpdate = onUpdateParam,
                                    onDelete = onDeleteParam,
                                )
                            }
                        }

                        ComposerTab.HEADERS -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SectionHeaderRow(
                                    title = "Request Headers",
                                    subtitle = "Tap a preset below to insert common HTTP headers",
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(end = 4.dp),
                                ) {
                                    items(QuickHeaderPresets) { (k, v) ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(1.dp, PulseTheme.semantic.editorBorder),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onAddHeader(k, v) }
                                                .testTag("header_preset_${k.lowercase()}"),
                                        ) {
                                            Text(
                                                text = "+ $k",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            )
                                        }
                                    }
                                }
                                KeyValueEditorList(
                                    rows = draft.headers,
                                    keyPlaceholder = "Header-Name",
                                    valuePlaceholder = "header value",
                                    addButtonLabel = "Add Header",
                                    testTagPrefix = "header",
                                    onAdd = { onAddHeader("", "") },
                                    onUpdate = onUpdateHeader,
                                    onDelete = onDeleteHeader,
                                )
                            }
                        }

                        ComposerTab.BODY -> {
                            BodyEditorPanel(
                                draft = draft,
                                jsonStatus = jsonStatus,
                                onBodyModeSelected = onBodyModeSelected,
                                onRawBodyChange = onRawBodyChange,
                                onFormatJson = onFormatJson,
                                onMinifyJson = onMinifyJson,
                                onInsertSampleJson = onInsertSampleJson,
                                onAddFormField = onAddFormField,
                                onUpdateFormField = onUpdateFormField,
                                onDeleteFormField = onDeleteFormField,
                            )
                        }

                        ComposerTab.AUTH -> {
                            AuthEditorPanel(
                                draft = draft,
                                onAuthTypeChange = onAuthTypeChange,
                                onBearerTokenChange = onBearerTokenChange,
                                onBasicAuthChange = onBasicAuthChange,
                                onApiKeyAuthChange = onApiKeyAuthChange,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun RequestAddressBar(
    draft: ApiRequestDraft,
    isLoading: Boolean,
    onMethodClick: () -> Unit,
    onUrlChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onCancelClick: () -> Unit,
) {
    val semantic = PulseTheme.semantic
    val methodColor = semantic.colorForMethod(draft.method.label)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.editorBorder),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top row: Method Selector + URL Input
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(semantic.editorBackground)
                    .border(1.dp, semantic.subtleDivider, RoundedCornerShape(12.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                        .clickable(onClick = onMethodClick)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .testTag("method_selector_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = draft.method.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = methodColor,
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_select_method),
                        tint = methodColor,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(semantic.editorBorder)
                )

                BasicTextField(
                    value = draft.url,
                    onValueChange = onUrlChange,
                    singleLine = true,
                    textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Send,
                        autoCorrectEnabled = false,
                    ),
                    keyboardActions = KeyboardActions(onSend = { onSendClick() }),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .testTag("url_input"),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (draft.url.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.hint_url),
                                    style = CodeTextStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )

                if (draft.url.isNotEmpty()) {
                    IconButton(
                        onClick = { onUrlChange("") },
                        modifier = Modifier.testTag("clear_url_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Bottom row: Primary Send / Cancel button
            Button(
                onClick = if (isLoading) onCancelClick else onSendClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(if (isLoading) "cancel_request_button" else "send_request_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isLoading) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primary,
                    contentColor = if (isLoading) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Cancel Request",
                        style = MaterialTheme.typography.titleSmall,
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Send ${draft.method.label} Request",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun ComposerTabStrip(
    activeTab: ComposerTab,
    paramsCount: Int,
    headersCount: Int,
    hasBody: Boolean,
    hasAuth: Boolean,
    onTabSelected: (ComposerTab) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, PulseTheme.semantic.subtleDivider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ComposerTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val badgeCount = when (tab) {
                    ComposerTab.PARAMS -> paramsCount.takeIf { it > 0 }
                    ComposerTab.HEADERS -> headersCount.takeIf { it > 0 }
                    else -> null
                }
                val showDot = when (tab) {
                    ComposerTab.BODY -> hasBody
                    ComposerTab.AUTH -> hasAuth
                    else -> false
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .clickable { onTabSelected(tab) }
                        .testTag("composer_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                        if (badgeCount != null) {
                            Text(
                                text = "$badgeCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        } else if (showDot) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BodyEditorPanel(
    draft: ApiRequestDraft,
    jsonStatus: JsonCheckResult,
    onBodyModeSelected: (BodyMode) -> Unit,
    onRawBodyChange: (String) -> Unit,
    onFormatJson: () -> Unit,
    onMinifyJson: () -> Unit,
    onInsertSampleJson: () -> Unit,
    onAddFormField: () -> Unit,
    onUpdateFormField: (id: String, key: String, value: String, enabled: Boolean) -> Unit,
    onDeleteFormField: (id: String) -> Unit,
) {
    val semantic = PulseTheme.semantic

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(
            title = "Request Body",
            subtitle = if (draft.method.supportsBody) {
                "Choose payload encoding for ${draft.method.label}"
            } else {
                "${draft.method.label} requests typically omit a body payload"
            },
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BodyMode.entries) { mode ->
                val selected = draft.bodyMode == mode
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else semantic.editorBackground,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else semantic.editorBorder,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onBodyModeSelected(mode) }
                        .testTag("body_mode_${mode.name.lowercase()}"),
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }

        if (!draft.method.supportsBody && draft.bodyMode != BodyMode.NONE) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = semantic.status4xx.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, semantic.status4xx.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = semantic.status4xx,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "${draft.method.label} requests don't send a body. Switch to POST, PUT, PATCH, or DELETE to include this payload.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        when (draft.bodyMode) {
            BodyMode.NONE -> {
                EmptyStatePanel(
                    icon = Icons.Rounded.Code,
                    title = "No body payload",
                    subtitle = "Select JSON, Text, XML, Form URL, or Multipart above to send a payload.",
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }

            BodyMode.JSON, BodyMode.TEXT, BodyMode.XML -> {
                if (draft.bodyMode == BodyMode.JSON) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onFormatJson,
                            modifier = Modifier.height(48.dp).testTag("format_json_button"),
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Prettify")
                        }
                        TextButton(
                            onClick = onMinifyJson,
                            modifier = Modifier.height(48.dp).testTag("minify_json_button"),
                        ) {
                            Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Minify")
                        }
                        TextButton(
                            onClick = onInsertSampleJson,
                            modifier = Modifier.height(48.dp).testTag("sample_json_button"),
                        ) {
                            Icon(Icons.Rounded.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Sample")
                        }
                    }

                    // Live JSON validity indicator
                    when (jsonStatus) {
                        is JsonCheckResult.Valid -> {
                            Text(
                                text = "● Valid JSON payload",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.status2xx,
                            )
                        }
                        is JsonCheckResult.Invalid -> {
                            Text(
                                text = "● ${jsonStatus.message}",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.syntaxError,
                            )
                        }
                        JsonCheckResult.Empty -> Unit
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.editorBackground,
                    border = BorderStroke(
                        1.dp,
                        if (draft.bodyMode == BodyMode.JSON && jsonStatus is JsonCheckResult.Invalid) {
                            semantic.syntaxError.copy(alpha = 0.7f)
                        } else {
                            semantic.editorBorder
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BasicTextField(
                        value = draft.rawBody,
                        onValueChange = onRawBodyChange,
                        textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 190.dp)
                            .padding(14.dp)
                            .testTag("raw_body_input"),
                        decorationBox = { innerTextField ->
                            Box {
                                if (draft.rawBody.isEmpty()) {
                                    Text(
                                        text = when (draft.bodyMode) {
                                            BodyMode.JSON -> "{\n  \"key\": \"value\"\n}"
                                            BodyMode.XML -> "<request>\n  <id>1</id>\n</request>"
                                            else -> "Enter raw request payload…"
                                        },
                                        style = CodeTextStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    )
                                }
                                innerTextField()
                            }
                        },
                    )
                }
            }

            BodyMode.FORM_URLENCODED, BodyMode.MULTIPART -> {
                KeyValueEditorList(
                    rows = draft.formFields,
                    keyPlaceholder = "field_name",
                    valuePlaceholder = "field value",
                    addButtonLabel = "Add Field",
                    testTagPrefix = "form",
                    onAdd = onAddFormField,
                    onUpdate = onUpdateFormField,
                    onDelete = onDeleteFormField,
                )
            }
        }
    }
}

@Composable
private fun AuthEditorPanel(
    draft: ApiRequestDraft,
    onAuthTypeChange: (AuthType) -> Unit,
    onBearerTokenChange: (String) -> Unit,
    onBasicAuthChange: (String, String) -> Unit,
    onApiKeyAuthChange: (String, String, ApiKeyLocation) -> Unit,
) {
    val auth = draft.auth
    var revealSecret by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(
            title = "Authorization",
            subtitle = "Credentials are injected automatically when sending",
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AuthType.entries) { type ->
                val selected = auth.type == type
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else PulseTheme.semantic.editorBackground,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else PulseTheme.semantic.editorBorder,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onAuthTypeChange(type) }
                        .testTag("auth_type_${type.name.lowercase()}"),
                ) {
                    Text(
                        text = type.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = PulseTheme.semantic.editorBorder,
            focusedContainerColor = PulseTheme.semantic.editorBackground,
            unfocusedContainerColor = PulseTheme.semantic.editorBackground,
        )

        when (auth.type) {
            AuthType.NONE -> {
                EmptyStatePanel(
                    icon = Icons.Rounded.Lock,
                    title = "No authentication",
                    subtitle = "Choose Bearer Token, Basic Auth, or API Key to attach credentials to this request.",
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }

            AuthType.BEARER -> {
                OutlinedTextField(
                    value = auth.bearerToken,
                    onValueChange = onBearerTokenChange,
                    label = { Text("Bearer Token") },
                    placeholder = { Text("eyJhbGciOiJIUzI1NiIs…", style = CodeSmallTextStyle) },
                    textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    visualTransformation = if (revealSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealSecret = !revealSecret }) {
                            Icon(
                                imageVector = if (revealSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_show_token),
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("bearer_token_input"),
                )
                Text(
                    text = "Adds header: Authorization: Bearer <token>",
                    style = CodeSmallTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AuthType.BASIC -> {
                OutlinedTextField(
                    value = auth.basicUsername,
                    onValueChange = { onBasicAuthChange(it, auth.basicPassword) },
                    label = { Text("Username") },
                    textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("basic_username_input"),
                )
                OutlinedTextField(
                    value = auth.basicPassword,
                    onValueChange = { onBasicAuthChange(auth.basicUsername, it) },
                    label = { Text("Password") },
                    textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    visualTransformation = if (revealSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealSecret = !revealSecret }) {
                            Icon(
                                imageVector = if (revealSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_show_token),
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("basic_password_input"),
                )
                Text(
                    text = "Encoded automatically as Base64 Authorization: Basic …",
                    style = CodeSmallTextStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AuthType.API_KEY -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApiKeyLocation.entries.forEach { loc ->
                        val selected = auth.apiKeyLocation == loc
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) MaterialTheme.colorScheme.tertiaryContainer else PulseTheme.semantic.editorBackground,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                                else PulseTheme.semantic.editorBorder,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onApiKeyAuthChange(auth.apiKeyName, auth.apiKeyValue, loc) },
                        ) {
                            Text(
                                text = "Add to ${loc.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = auth.apiKeyName,
                    onValueChange = { onApiKeyAuthChange(it, auth.apiKeyValue, auth.apiKeyLocation) },
                    label = { Text("Key Name") },
                    textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("api_key_name_input"),
                )
                OutlinedTextField(
                    value = auth.apiKeyValue,
                    onValueChange = { onApiKeyAuthChange(auth.apiKeyName, it, auth.apiKeyLocation) },
                    label = { Text("Key Value") },
                    textStyle = CodeTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                    visualTransformation = if (revealSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealSecret = !revealSecret }) {
                            Icon(
                                imageVector = if (revealSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_show_token),
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("api_key_value_input"),
                )
            }
        }
    }
}
