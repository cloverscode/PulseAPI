package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.ResponseState
import com.example.ui.components.CurlExportSheet
import com.example.ui.components.LibraryScreen
import com.example.ui.components.MethodPickerSheet
import com.example.ui.components.PulseBrandBadge
import com.example.ui.components.RequestComposerScreen
import com.example.ui.components.ResponseInspectorScreen
import com.example.ui.components.SaveRequestDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.PulseAPITheme
import com.example.ui.theme.PulseTheme
import com.example.ui.viewmodel.ApiViewModel
import com.example.ui.viewmodel.PrimaryDestination
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseApiApp(
    viewModel: ApiViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val saved by viewModel.savedRequests.collectAsStateWithLifecycle()
    val history by viewModel.historyEntries.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showOverflow by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Handle system Back on secondary tabs to return cleanly to Composer
    BackHandler(enabled = state.destination != PrimaryDestination.COMPOSER) {
        viewModel.setDestination(PrimaryDestination.COMPOSER)
    }

    fun copyToClipboard(label: String, content: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, content))
        viewModel.emitMessage("Copied $label")
    }

    PulseAPITheme(darkTheme = state.isDarkTheme) {
        val semantic = PulseTheme.semantic

        // Ambient top radial glow to give the developer workbench subtle depth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(semantic.heroGlowStart, semantic.heroGlowEnd, Color.Transparent),
                        startY = 0f,
                        endY = 480f,
                    )
                )
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isExpanded = maxWidth >= 840.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    PulseBrandBadge()
                                    Column {
                                        Text(
                                            text = "PulseAPI",
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = DisplayFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                        val subtitle = state.draft.name.ifBlank { "Untitled Request" }
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.setShowSaveDialog(true) },
                                    modifier = Modifier.testTag("top_save_button"),
                                ) {
                                    Icon(
                                        imageVector = if (state.draft.savedId != null) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = stringResource(R.string.cd_save_request),
                                        tint = if (state.draft.savedId != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.openCurlSheet() },
                                    modifier = Modifier.testTag("top_curl_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Code,
                                        contentDescription = stringResource(R.string.cd_copy_curl),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Box {
                                    IconButton(
                                        onClick = { showOverflow = true },
                                        modifier = Modifier.testTag("top_overflow_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.cd_more_options),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showOverflow,
                                        onDismissRequest = { showOverflow = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("New Blank Request") },
                                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                            onClick = {
                                                showOverflow = false
                                                viewModel.newBlankRequest()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Request Settings") },
                                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                            onClick = {
                                                showOverflow = false
                                                viewModel.setShowSettingsSheet(true)
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(if (state.isDarkTheme) "Light Theme" else "Dark Theme") },
                                            leadingIcon = {
                                                Icon(
                                                    if (state.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                    contentDescription = null,
                                                )
                                            },
                                            onClick = {
                                                showOverflow = false
                                                viewModel.toggleTheme()
                                            },
                                        )
                                    }
                                }
                            },
                        )
                    },
                    bottomBar = {
                        if (!isExpanded) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                            ) {
                                val statusDotColor = when (val res = state.responseState) {
                                    is ResponseState.Success -> semantic.colorForStatus(res.data.statusCode)
                                    is ResponseState.Error -> semantic.statusError
                                    else -> null
                                }

                                NavigationBarItem(
                                    selected = state.destination == PrimaryDestination.COMPOSER,
                                    onClick = { viewModel.setDestination(PrimaryDestination.COMPOSER) },
                                    icon = {
                                        Icon(
                                            imageVector = if (state.destination == PrimaryDestination.COMPOSER) Icons.Rounded.EditNote else Icons.Outlined.EditNote,
                                            contentDescription = null,
                                        )
                                    },
                                    label = { Text(stringResource(R.string.tab_composer)) },
                                    modifier = Modifier.testTag("nav_composer"),
                                )
                                NavigationBarItem(
                                    selected = state.destination == PrimaryDestination.RESPONSE,
                                    onClick = { viewModel.setDestination(PrimaryDestination.RESPONSE) },
                                    icon = {
                                        Box {
                                            Icon(
                                                imageVector = if (state.destination == PrimaryDestination.RESPONSE) Icons.Rounded.Terminal else Icons.Outlined.Terminal,
                                                contentDescription = null,
                                            )
                                            if (statusDotColor != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .align(Alignment.TopEnd)
                                                        .clip(CircleShape)
                                                        .background(statusDotColor)
                                                )
                                            }
                                        }
                                    },
                                    label = { Text(stringResource(R.string.tab_response)) },
                                    modifier = Modifier.testTag("nav_response"),
                                )
                                NavigationBarItem(
                                    selected = state.destination == PrimaryDestination.LIBRARY,
                                    onClick = { viewModel.setDestination(PrimaryDestination.LIBRARY) },
                                    icon = {
                                        Icon(
                                            imageVector = if (state.destination == PrimaryDestination.LIBRARY) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = null,
                                        )
                                    },
                                    label = { Text(stringResource(R.string.tab_saved)) },
                                    modifier = Modifier.testTag("nav_library"),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    if (isExpanded) {
                        // Canonical tablet/foldable split-pane workbench layout
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                Spacer(Modifier.height(8.dp))
                                NavigationRailItem(
                                    selected = state.destination != PrimaryDestination.LIBRARY,
                                    onClick = { viewModel.setDestination(PrimaryDestination.COMPOSER) },
                                    icon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                                    label = { Text("Studio") },
                                )
                                NavigationRailItem(
                                    selected = state.destination == PrimaryDestination.LIBRARY,
                                    onClick = { viewModel.setDestination(PrimaryDestination.LIBRARY) },
                                    icon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
                                    label = { Text("Library") },
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(semantic.subtleDivider)
                            )

                            if (state.destination == PrimaryDestination.LIBRARY) {
                                LibraryScreen(
                                    activeTab = state.libraryTab,
                                    history = history,
                                    saved = saved,
                                    searchQuery = state.librarySearchQuery,
                                    methodFilter = state.libraryMethodFilter,
                                    onTabSelected = viewModel::setLibraryTab,
                                    onSearchQueryChange = viewModel::setLibrarySearchQuery,
                                    onMethodFilterToggle = viewModel::setLibraryMethodFilter,
                                    onLoadDraft = { viewModel.loadDraft(it, openComposer = true) },
                                    onDeleteHistory = viewModel::deleteHistoryEntry,
                                    onClearHistory = viewModel::clearAllHistory,
                                    onDeleteSaved = viewModel::deleteSavedRequest,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    RequestComposerScreen(
                                        draft = state.draft,
                                        activeTab = state.composerTab,
                                        responseState = state.responseState,
                                        jsonStatus = state.jsonStatus,
                                        onTabSelected = viewModel::setComposerTab,
                                        onMethodClick = { viewModel.setShowMethodSheet(true) },
                                        onUrlChange = viewModel::updateUrl,
                                        onSendClick = { viewModel.sendRequest(switchToResponseOnCompact = false) },
                                        onCancelClick = viewModel::cancelRequest,
                                        onAddParam = { viewModel.addParamRow() },
                                        onUpdateParam = viewModel::updateParamRow,
                                        onDeleteParam = viewModel::removeParamRow,
                                        onAddHeader = viewModel::addHeaderRow,
                                        onUpdateHeader = viewModel::updateHeaderRow,
                                        onDeleteHeader = viewModel::removeHeaderRow,
                                        onBodyModeSelected = viewModel::selectBodyMode,
                                        onRawBodyChange = viewModel::updateRawBody,
                                        onFormatJson = viewModel::formatJsonBody,
                                        onMinifyJson = viewModel::minifyJsonBody,
                                        onInsertSampleJson = viewModel::insertJsonSample,
                                        onAddFormField = viewModel::addFormRow,
                                        onUpdateFormField = viewModel::updateFormRow,
                                        onDeleteFormField = viewModel::removeFormRow,
                                        onAuthTypeChange = viewModel::updateAuthType,
                                        onBearerTokenChange = viewModel::updateBearerToken,
                                        onBasicAuthChange = viewModel::updateBasicAuth,
                                        onApiKeyAuthChange = viewModel::updateApiKeyAuth,
                                        onLoadPreset = { viewModel.loadDraft(it, openComposer = false) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(semantic.subtleDivider)
                                    )
                                    ResponseInspectorScreen(
                                        responseState = state.responseState,
                                        activeTab = state.responseTab,
                                        prettyPrint = state.prettyPrintResponse,
                                        wrapLines = state.wrapResponseLines,
                                        searchQuery = state.responseSearchQuery,
                                        onTabSelected = viewModel::setResponseTab,
                                        onTogglePretty = viewModel::togglePrettyPrint,
                                        onToggleWrap = viewModel::toggleWrapLines,
                                        onSearchQueryChange = viewModel::setResponseSearchQuery,
                                        onCopyBody = { copyToClipboard("response", it) },
                                        onRetry = { viewModel.sendRequest(switchToResponseOnCompact = false) },
                                        onCancel = viewModel::cancelRequest,
                                        onJumpToComposer = { viewModel.setDestination(PrimaryDestination.COMPOSER) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    } else {
                        // Compact phone layout
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            when (state.destination) {
                                PrimaryDestination.COMPOSER -> {
                                    RequestComposerScreen(
                                        draft = state.draft,
                                        activeTab = state.composerTab,
                                        responseState = state.responseState,
                                        jsonStatus = state.jsonStatus,
                                        onTabSelected = viewModel::setComposerTab,
                                        onMethodClick = { viewModel.setShowMethodSheet(true) },
                                        onUrlChange = viewModel::updateUrl,
                                        onSendClick = { viewModel.sendRequest(switchToResponseOnCompact = true) },
                                        onCancelClick = viewModel::cancelRequest,
                                        onAddParam = { viewModel.addParamRow() },
                                        onUpdateParam = viewModel::updateParamRow,
                                        onDeleteParam = viewModel::removeParamRow,
                                        onAddHeader = viewModel::addHeaderRow,
                                        onUpdateHeader = viewModel::updateHeaderRow,
                                        onDeleteHeader = viewModel::removeHeaderRow,
                                        onBodyModeSelected = viewModel::selectBodyMode,
                                        onRawBodyChange = viewModel::updateRawBody,
                                        onFormatJson = viewModel::formatJsonBody,
                                        onMinifyJson = viewModel::minifyJsonBody,
                                        onInsertSampleJson = viewModel::insertJsonSample,
                                        onAddFormField = viewModel::addFormRow,
                                        onUpdateFormField = viewModel::updateFormRow,
                                        onDeleteFormField = viewModel::removeFormRow,
                                        onAuthTypeChange = viewModel::updateAuthType,
                                        onBearerTokenChange = viewModel::updateBearerToken,
                                        onBasicAuthChange = viewModel::updateBasicAuth,
                                        onApiKeyAuthChange = viewModel::updateApiKeyAuth,
                                        onLoadPreset = { viewModel.loadDraft(it, openComposer = true) },
                                    )
                                }

                                PrimaryDestination.RESPONSE -> {
                                    ResponseInspectorScreen(
                                        responseState = state.responseState,
                                        activeTab = state.responseTab,
                                        prettyPrint = state.prettyPrintResponse,
                                        wrapLines = state.wrapResponseLines,
                                        searchQuery = state.responseSearchQuery,
                                        onTabSelected = viewModel::setResponseTab,
                                        onTogglePretty = viewModel::togglePrettyPrint,
                                        onToggleWrap = viewModel::toggleWrapLines,
                                        onSearchQueryChange = viewModel::setResponseSearchQuery,
                                        onCopyBody = { copyToClipboard("response", it) },
                                        onRetry = { viewModel.sendRequest(switchToResponseOnCompact = true) },
                                        onCancel = viewModel::cancelRequest,
                                        onJumpToComposer = { viewModel.setDestination(PrimaryDestination.COMPOSER) },
                                    )
                                }

                                PrimaryDestination.LIBRARY -> {
                                    LibraryScreen(
                                        activeTab = state.libraryTab,
                                        history = history,
                                        saved = saved,
                                        searchQuery = state.librarySearchQuery,
                                        methodFilter = state.libraryMethodFilter,
                                        onTabSelected = viewModel::setLibraryTab,
                                        onSearchQueryChange = viewModel::setLibrarySearchQuery,
                                        onMethodFilterToggle = viewModel::setLibraryMethodFilter,
                                        onLoadDraft = { viewModel.loadDraft(it, openComposer = true) },
                                        onDeleteHistory = viewModel::deleteHistoryEntry,
                                        onClearHistory = viewModel::clearAllHistory,
                                        onDeleteSaved = viewModel::deleteSavedRequest,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Modals & Bottom Sheets
        if (state.showMethodSheet) {
            MethodPickerSheet(
                selectedMethod = state.draft.method,
                onSelect = viewModel::selectMethod,
                onDismiss = { viewModel.setShowMethodSheet(false) },
            )
        }

        if (state.showSaveDialog) {
            SaveRequestDialog(
                draft = state.draft,
                onSave = viewModel::saveCurrentRequest,
                onDismiss = { viewModel.setShowSaveDialog(false) },
            )
        }

        if (state.showCurlSheet) {
            CurlExportSheet(
                curlCommand = state.curlPreview,
                onCopy = {
                    copyToClipboard("cURL command", state.curlPreview)
                    viewModel.closeCurlSheet()
                },
                onDismiss = viewModel::closeCurlSheet,
            )
        }

        if (state.showSettingsSheet) {
            SettingsSheet(
                settings = state.settings,
                onApply = viewModel::updateSettings,
                onDismiss = { viewModel.setShowSettingsSheet(false) },
            )
        }
    }
}
