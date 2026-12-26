package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.HttpMethod
import com.example.data.model.KeyValueRow
import com.example.ui.theme.CodeSmallTextStyle
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PulseSemanticColors
import com.example.ui.theme.PulseTheme

@Composable
fun PulseBrandBadge(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.linearGradient(listOf(primary, secondary))
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "⚡",
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun MethodBadge(
    method: HttpMethod,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val color = PulseTheme.semantic.colorForMethod(method.label)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 6.dp else 8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(if (compact) 6.dp else 8.dp))
            .padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = method.label,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun StatusPill(
    statusCode: Int?,
    modifier: Modifier = Modifier,
    labelOverride: String? = null,
) {
    val semantic = PulseTheme.semantic
    val color = if (statusCode != null) semantic.colorForStatus(statusCode) else semantic.statusError
    val text = labelOverride ?: statusCode?.toString() ?: "ERR"

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun KeyValueEditorList(
    rows: List<KeyValueRow>,
    keyPlaceholder: String,
    valuePlaceholder: String,
    addButtonLabel: String,
    testTagPrefix: String,
    onAdd: () -> Unit,
    onUpdate: (id: String, key: String, value: String, enabled: Boolean) -> Unit,
    onDelete: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, row ->
            KeyValueRowItem(
                row = row,
                keyPlaceholder = keyPlaceholder,
                valuePlaceholder = valuePlaceholder,
                testTag = "${testTagPrefix}_row_$index",
                onToggle = { onUpdate(row.id, row.key, row.value, !row.enabled) },
                onKeyChange = { newKey -> onUpdate(row.id, newKey, row.value, row.enabled) },
                onValueChange = { newValue -> onUpdate(row.id, row.key, newValue, row.enabled) },
                onDelete = { onDelete(row.id) },
            )
            if (index < rows.lastIndex) {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = onAdd,
            modifier = Modifier
                .testTag("${testTagPrefix}_add_button")
                .height(48.dp),
            colors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.primary
            ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = addButtonLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun KeyValueRowItem(
    row: KeyValueRow,
    keyPlaceholder: String,
    valuePlaceholder: String,
    testTag: String,
    onToggle: () -> Unit,
    onKeyChange: (String) -> Unit,
    onValueChange: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val semantic = PulseTheme.semantic
    val borderColor = if (row.enabled) semantic.editorBorder else semantic.subtleDivider
    val alpha = if (row.enabled) 1f else 0.52f

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = semantic.editorBackground,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Accessible 48dp toggle button with crisp 20dp checkbox visual inside
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggle)
                    .testTag("${testTag}_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (row.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            else Color.Transparent
                        )
                        .border(
                            1.5.dp,
                            if (row.enabled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            RoundedCornerShape(6.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (row.enabled) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.cd_toggle_row),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CompactCodeInput(
                    value = row.key,
                    onValueChange = onKeyChange,
                    placeholder = keyPlaceholder,
                    textColor = semantic.syntaxKey.copy(alpha = alpha),
                    bold = true,
                    testTag = "${testTag}_key",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(semantic.subtleDivider)
                )
                CompactCodeInput(
                    value = row.value,
                    onValueChange = onValueChange,
                    placeholder = valuePlaceholder,
                    textColor = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                    bold = false,
                    testTag = "${testTag}_value",
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("${testTag}_delete"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_row),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun CompactCodeInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    textColor: Color,
    bold: Boolean,
    testTag: String,
) {
    val style = CodeSmallTextStyle.copy(
        color = textColor,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = CodeSmallTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                        )
                    )
                )
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    RoundedCornerShape(18.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(20.dp))
            action()
        }
    }
}

fun buildJsonHighlightedString(
    source: String,
    semantic: PulseSemanticColors,
    highlightQuery: String = "",
    highlightBg: Color = Color(0x55FF8A3D),
): AnnotatedString {
    // Cap syntax scanning on huge payloads so UI stays 60fps
    val safeSource = if (source.length > 60_000) source.substring(0, 60_000) else source
    val keyStyle = SpanStyle(color = semantic.syntaxKey, fontWeight = FontWeight.Medium)
    val strStyle = SpanStyle(color = semantic.syntaxString)
    val numStyle = SpanStyle(color = semantic.syntaxNumber)
    val boolStyle = SpanStyle(color = semantic.syntaxBoolean, fontWeight = FontWeight.SemiBold)
    val punctStyle = SpanStyle(color = semantic.syntaxPunctuation)

    return buildAnnotatedString {
        append(safeSource)
        var i = 0
        val n = safeSource.length
        while (i < n) {
            val ch = safeSource[i]
            when {
                ch == '"' -> {
                    val start = i
                    i++
                    while (i < n) {
                        if (safeSource[i] == '\\') {
                            i += 2
                        } else if (safeSource[i] == '"') {
                            i++
                            break
                        } else {
                            i++
                        }
                    }
                    // Look ahead past whitespace to see if ':' follows (JSON key)
                    var look = i
                    while (look < n && safeSource[look].isWhitespace()) look++
                    val isKey = look < n && safeSource[look] == ':'
                    addStyle(if (isKey) keyStyle else strStyle, start, i.coerceAtMost(n))
                }
                ch == '{' || ch == '}' || ch == '[' || ch == ']' || ch == ':' || ch == ',' -> {
                    addStyle(punctStyle, i, i + 1)
                    i++
                }
                ch == '-' || ch.isDigit() -> {
                    val start = i
                    i++
                    while (i < n && (safeSource[i].isDigit() || safeSource[i] in ".eE+-")) {
                        i++
                    }
                    addStyle(numStyle, start, i)
                }
                safeSource.startsWith("true", i) && !safeSource.getOrNull(i + 4).isIdentChar() -> {
                    addStyle(boolStyle, i, i + 4)
                    i += 4
                }
                safeSource.startsWith("false", i) && !safeSource.getOrNull(i + 5).isIdentChar() -> {
                    addStyle(boolStyle, i, i + 5)
                    i += 5
                }
                safeSource.startsWith("null", i) && !safeSource.getOrNull(i + 4).isIdentChar() -> {
                    addStyle(boolStyle, i, i + 4)
                    i += 4
                }
                else -> i++
            }
        }

        if (highlightQuery.isNotBlank()) {
            var searchIndex = 0
            while (searchIndex < n) {
                val found = safeSource.indexOf(highlightQuery, searchIndex, ignoreCase = true)
                if (found < 0) break
                val end = (found + highlightQuery.length).coerceAtMost(n)
                addStyle(SpanStyle(background = highlightBg), found, end)
                searchIndex = end
            }
        }
    }
}

private fun Char?.isIdentChar(): Boolean = this != null && (this.isLetterOrDigit() || this == '_')

@Composable
fun CodeBlockWithLineNumbers(
    text: String,
    isJson: Boolean,
    searchQuery: String = "",
    modifier: Modifier = Modifier,
) {
    val semantic = PulseTheme.semantic
    val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
    val styledText = remember(text, isJson, semantic, searchQuery, highlightBg) {
        if (isJson) {
            buildJsonHighlightedString(text, semantic, searchQuery, highlightBg)
        } else {
            buildAnnotatedString {
                append(text)
                if (searchQuery.isNotBlank()) {
                    var idx = 0
                    while (idx < text.length) {
                        val found = text.indexOf(searchQuery, idx, ignoreCase = true)
                        if (found < 0) break
                        addStyle(SpanStyle(background = highlightBg), found, found + searchQuery.length)
                        idx = found + searchQuery.length
                    }
                }
            }
        }
    }
    val lineCount = remember(text) { text.count { it == '\n' } + 1 }
    val gutterText = remember(lineCount) {
        (1..lineCount.coerceAtMost(1500)).joinToString("\n")
    }

    Row(modifier = modifier.fillMaxWidth()) {
        Text(
            text = gutterText,
            style = CodeSmallTextStyle.copy(
                fontFamily = MonoFontFamily,
                color = semantic.lineNumberInk,
                textAlign = TextAlign.End,
            ),
            modifier = Modifier
                .width(if (lineCount >= 1000) 40.dp else if (lineCount >= 100) 32.dp else 24.dp)
                .padding(end = 10.dp),
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .padding(end = 10.dp)
        )
        Text(
            text = styledText,
            style = CodeSmallTextStyle.copy(
                color = MaterialTheme.colorScheme.onSurface,
            ),
        )
    }
}
