package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ApiResponseData
import com.example.data.model.ResponseState
import com.example.data.util.Formatters
import com.example.data.util.JsonTool
import com.example.ui.theme.CodeSmallTextStyle
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseTheme
import com.example.ui.viewmodel.ResponseTab

@Composable
fun ResponseInspectorScreen(
    responseState: ResponseState,
    activeTab: ResponseTab,
    prettyPrint: Boolean,
    wrapLines: Boolean,
    searchQuery: String,
    onTabSelected: (ResponseTab) -> Unit,
    onTogglePretty: () -> Unit,
    onToggleWrap: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCopyBody: (String) -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onJumpToComposer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = PulseTheme.semantic

    AnimatedContent(
        targetState = responseState,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
        modifier = modifier.fillMaxSize(),
        label = "response_state_content",
    ) { state ->
        when (state) {
            ResponseState.Idle -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Http,
                        title = stringResource(R.string.empty_response_title),
                        subtitle = stringResource(R.string.empty_response_subtitle),
                        action = {
                            OutlinedButton(
                                onClick = onJumpToComposer,
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open Request Composer")
                            }
                        },
                    )
                }
            }

            is ResponseState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Dispatching ${state.method.label}…",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.url,
                        style = CodeSmallTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(22.dp))
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.height(48.dp).testTag("loading_cancel_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
            }

            is ResponseState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = semantic.statusError.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, semantic.statusError.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = semantic.statusError,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = semantic.statusError,
                                    )
                                    Text(
                                        text = "${state.method.label} • ${Formatters.formatDuration(state.durationMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = state.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = state.url,
                                style = CodeSmallTextStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = onRetry,
                                modifier = Modifier.height(48.dp).testTag("retry_request_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Retry Request")
                            }
                        }
                    }
                }
            }

            is ResponseState.Success -> {
                ResponseSuccessContent(
                    data = state.data,
                    activeTab = activeTab,
                    prettyPrint = prettyPrint,
                    wrapLines = wrapLines,
                    searchQuery = searchQuery,
                    onTabSelected = onTabSelected,
                    onTogglePretty = onTogglePretty,
                    onToggleWrap = onToggleWrap,
                    onSearchQueryChange = onSearchQueryChange,
                    onCopyBody = onCopyBody,
                    onRetry = onRetry,
                )
            }
        }
    }
}

@Composable
private fun ResponseSuccessContent(
    data: ApiResponseData,
    activeTab: ResponseTab,
    prettyPrint: Boolean,
    wrapLines: Boolean,
    searchQuery: String,
    onTabSelected: (ResponseTab) -> Unit,
    onTogglePretty: () -> Unit,
    onToggleWrap: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCopyBody: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val semantic = PulseTheme.semantic
    val statusColor = semantic.colorForStatus(data.statusCode)
    val displayBody = remember(data.body, data.isJson, prettyPrint) {
        if (data.isJson && prettyPrint) JsonTool.tryPrettyPrint(data.body) else data.body
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Telemetry Hero Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                statusColor.copy(alpha = 0.14f),
                                statusColor.copy(alpha = 0.02f),
                            )
                        )
                    )
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "${data.statusCode}",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = DisplayFontFamily,
                                    color = statusColor,
                                ),
                            )
                            Column {
                                Text(
                                    text = data.statusMessage,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = data.requestMethod.label + " • " + data.protocol,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        IconButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("response_replay_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Replay request",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TelemetryChip(
                            label = "TIME",
                            value = Formatters.formatDuration(data.durationMs),
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryChip(
                            label = "SIZE",
                            value = Formatters.formatBytes(data.sizeBytes),
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryChip(
                            label = "HEADERS",
                            value = "${data.headers.size}",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Response Subtabs: Body | Headers | Raw | Info
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, semantic.subtleDivider),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ResponseTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .clickable { onTabSelected(tab) }
                            .testTag("response_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Tab Body Content
        when (activeTab) {
            ResponseTab.BODY -> {
                ResponseBodyPanel(
                    displayBody = displayBody,
                    isJson = data.isJson,
                    isTruncated = data.isTruncated,
                    prettyPrint = prettyPrint,
                    wrapLines = wrapLines,
                    searchQuery = searchQuery,
                    onTogglePretty = onTogglePretty,
                    onToggleWrap = onToggleWrap,
                    onSearchQueryChange = onSearchQueryChange,
                    onCopyBody = { onCopyBody(displayBody) },
                )
            }

            ResponseTab.HEADERS -> {
                ResponseHeadersPanel(
                    headers = data.headers,
                    onCopyAll = {
                        val text = data.headers.joinToString("\n") { "${it.first}: ${it.second}" }
                        onCopyBody(text)
                    },
                )
            }

            ResponseTab.RAW -> {
                val rawHttp = remember(data) {
                    buildString {
                        append("${data.protocol} ${data.statusCode} ${data.statusMessage}\n")
                        data.headers.forEach { (k, v) -> append("$k: $v\n") }
                        append("\n")
                        append(data.body)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.editorBackground,
                    border = BorderStroke(1.dp, semantic.editorBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "RAW HTTP TRANSCRIPT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            IconButton(onClick = { onCopyBody(rawHttp) }) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_body),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        SelectionContainer {
                            Text(
                                text = rawHttp.ifBlank { "(empty response)" },
                                style = CodeSmallTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                            )
                        }
                    }
                }
            }

            ResponseTab.INFO -> {
                ResponseInfoPanel(data = data)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun TelemetryChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = PulseTheme.semantic.editorBackground.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, PulseTheme.semantic.subtleDivider),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ResponseBodyPanel(
    displayBody: String,
    isJson: Boolean,
    isTruncated: Boolean,
    prettyPrint: Boolean,
    wrapLines: Boolean,
    searchQuery: String,
    onTogglePretty: () -> Unit,
    onToggleWrap: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCopyBody: () -> Unit,
) {
    val semantic = PulseTheme.semantic

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = semantic.editorBackground,
        border = BorderStroke(1.dp, semantic.editorBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Search inside response
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = CodeSmallTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f).testTag("response_search_input"),
                        decorationBox = { inner ->
                            Box {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Find in body…",
                                        style = CodeSmallTextStyle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSearchQueryChange("") },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_clear),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                if (isJson) {
                    IconButton(
                        onClick = onTogglePretty,
                        modifier = Modifier.testTag("toggle_pretty_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = stringResource(R.string.cd_format_json),
                            tint = if (prettyPrint) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onToggleWrap,
                    modifier = Modifier.testTag("toggle_wrap_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WrapText,
                        contentDescription = stringResource(R.string.cd_toggle_wrap),
                        tint = if (wrapLines) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }

                IconButton(
                    onClick = onCopyBody,
                    modifier = Modifier.testTag("copy_response_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_body),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(semantic.subtleDivider)
            )

            if (isTruncated) {
                Text(
                    text = "Response exceeds 1.5 MB; displaying preview slice.",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.status4xx,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }

            val codeModifier = if (wrapLines) {
                Modifier.fillMaxWidth().padding(12.dp)
            } else {
                Modifier.horizontalScroll(rememberScrollState()).padding(12.dp)
            }

            SelectionContainer {
                if (displayBody.isBlank()) {
                    Text(
                        text = "(Empty response body)",
                        style = CodeSmallTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    CodeBlockWithLineNumbers(
                        text = displayBody,
                        isJson = isJson,
                        searchQuery = searchQuery,
                        modifier = codeModifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResponseHeadersPanel(
    headers: List<Pair<String, String>>,
    onCopyAll: () -> Unit,
) {
    val semantic = PulseTheme.semantic

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.editorBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Response Headers (${headers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = onCopyAll) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (headers.isEmpty()) {
                Text(
                    text = "No headers returned.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                headers.forEachIndexed { idx, (name, value) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = name,
                            style = CodeSmallTextStyle.copy(
                                color = semantic.syntaxKey,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        SelectionContainer {
                            Text(
                                text = value,
                                style = CodeSmallTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                            )
                        }
                    }
                    if (idx < headers.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(semantic.subtleDivider)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResponseInfoPanel(data: ApiResponseData) {
    val semantic = PulseTheme.semantic
    val items = buildList {
        add("Final URL" to data.finalUrl)
        add("Protocol" to data.protocol)
        add("Content-Type" to data.contentType)
        add("Response Size" to Formatters.formatBytes(data.sizeBytes))
        add("Elapsed Time" to Formatters.formatDuration(data.durationMs))
        add("Redirects Followed" to "${data.redirectCount}")
        data.tlsInfo?.let { add("TLS / Cipher" to it) }
        add("Sent Method" to data.requestMethod.label)
        add("Sent Headers" to "${data.requestHeaders.size}")
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.editorBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Connection & Telemetry",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            items.forEachIndexed { i, (label, value) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SelectionContainer {
                        Text(
                            text = value,
                            style = CodeSmallTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        )
                    }
                }
                if (i < items.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(semantic.subtleDivider)
                    )
                }
            }
            if (data.requestBodyPreview.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(semantic.subtleDivider)
                )
                Text(
                    text = "SENT PAYLOAD PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = semantic.editorBackground,
                    border = BorderStroke(1.dp, semantic.subtleDivider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = data.requestBodyPreview.take(1200),
                        style = CodeSmallTextStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}
