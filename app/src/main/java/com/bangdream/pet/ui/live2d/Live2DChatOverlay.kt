@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.bangdream.pet.ui.live2d

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll

import android.graphics.Rect
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bangdream.pet.I18n
import com.bangdream.pet.ChatDisplayPreferences
import com.bangdream.pet.data.ModelChoice
import com.bangdream.pet.llm.ChatConversationSummary
import com.bangdream.pet.llm.ChatMessage
import com.bangdream.pet.llm.ChatTextSearch
import com.bangdream.pet.llm.ChatUiState
import com.bangdream.pet.llm.MessageVersionPosition
import com.bangdream.pet.llm.Live2DChatViewModel
import com.bangdream.pet.llm.LlmSettings
import com.bangdream.pet.ui.settings.LlmSettingsActivity
import com.bangdream.pet.ui.settings.rememberActiveLlmSettings
import com.bangdream.pet.llm.ChatContinuation
import com.bangdream.pet.llm.ChatStreamUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import com.bangdream.pet.loadLineUiEnabled
import com.bangdream.pet.AvatarManager
import com.bangdream.pet.ui.ImageBitmapCache
import com.bangdream.pet.ui.SampledImageDecoder
import com.bangdream.pet.ui.chat.PickedImage
import com.bangdream.pet.ui.chat.PickedImageThumb
import com.bangdream.pet.ui.chat.LineChatBackground
import com.bangdream.pet.ui.chat.RecollectionDialog
import androidx.compose.material3.HorizontalDivider
import com.bangdream.pet.ui.chat.contentUriToImageDataUrl
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun Live2DChatOverlay(
    model: ModelChoice,
    viewModel: Live2DChatViewModel,
    expanded: Boolean,
    launcherVisible: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val focusManager = LocalFocusManager.current
    val settings = rememberActiveLlmSettings()
    val input = remember(model.characterId) { mutableStateOf("") }
    var showingHistory by remember(model.characterId) { mutableStateOf(false) }
    var pendingDelete by remember(model.characterId) { mutableStateOf<ChatConversationSummary?>(null) }
    var overlayBottomOnScreenPx by remember { mutableStateOf(0f) }

    LaunchedEffect(model.characterId, expanded) { viewModel.selectCharacter(model, force = expanded) }
    LaunchedEffect(expanded) {
        if (!expanded) focusManager.clearFocus()
    }
    LaunchedEffect(showingHistory) {
        if (showingHistory) focusManager.clearFocus()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                overlayBottomOnScreenPx = coordinates.positionOnScreen().y + coordinates.size.height
            },
    ) {
        val density = LocalDensity.current
        val imeHeightPx = WindowInsets.ime.getBottom(density)
        val visibleWindowFrame = Rect().also(hostView::getWindowVisibleDisplayFrame)
        val imeOverlap = with(density) {
            calculateImeOverlapPx(
                containerBottomOnScreenPx = overlayBottomOnScreenPx,
                imeTopOnScreenPx = visibleWindowFrame.bottom,
                imeHeightPx = imeHeightPx,
            ).toDp()
        }
        // Keep the compact input-only design whenever the keyboard is visible.
        val compactForIme = imeHeightPx > 0

        val transition = updateTransition(targetState = expanded, label = "chatContainerMorph")
        val morphProgress by transition.animateFloat(
            transitionSpec = { tween(durationMillis = 360, easing = FastOutSlowInEasing) },
            label = "chatContainerMorphProgress",
        ) { isExpanded -> if (isExpanded) 1f else 0f }
        val panelContentAlpha = ((morphProgress - 0.28f) / 0.52f).coerceIn(0f, 1f)
        val launcherContentAlpha = (1f - morphProgress / 0.34f).coerceIn(0f, 1f)
        val dismissInteractionSource = remember { MutableInteractionSource() }
        val panelInteractionSource = remember { MutableInteractionSource() }

        if (transition.currentState || transition.targetState) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.12f * morphProgress))
                    .clickable(
                        interactionSource = dismissInteractionSource,
                        indication = null,
                    ) { onExpandedChange(false) },
            )
        }

        AnimatedVisibility(
            visible = expanded || launcherVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val launcherSize = 52.dp
                val panelWidth = minOf(maxWidth * 0.92f, 560.dp)
                val panelHeight = if (compactForIme) 80.dp else minOf(maxHeight * 0.60f, 620.dp)
                val containerWidth = launcherSize + (panelWidth - launcherSize) * morphProgress
                val containerHeight = launcherSize + (panelHeight - launcherSize) * morphProgress
                // The host window may already be resized to the IME top. Only add actual overlap once.
                val bottomPadding = if (compactForIme) 4.dp + imeOverlap else 18.dp - 2.dp * morphProgress
                val cornerRadius = 26.dp + (28.dp - 26.dp) * morphProgress
                val launcherColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f)
                val lineUiEnabled = loadLineUiEnabled(context)
                val panelColor = if (lineUiEnabled) Color(ChatDisplayPreferences.load(context).lineBackgroundColor) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.98f)
                val panelTextColor = if (lineUiEnabled && panelColor.luminance() < 0.45f) Color.White else Color(0xFF1B1B1B)

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = bottomPadding)
                        .size(containerWidth, containerHeight)
                        .clickable(
                            interactionSource = panelInteractionSource,
                            indication = null,
                        ) {
                            if (!expanded && !transition.isRunning) onExpandedChange(true)
                        },
                    shape = RoundedCornerShape(cornerRadius),
                    color = lerp(launcherColor, panelColor, morphProgress),
                    contentColor = if (lineUiEnabled) panelTextColor else MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 6.dp + 4.dp * morphProgress,
                    shadowElevation = 6.dp + 4.dp * morphProgress,
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (!transition.currentState || !transition.targetState) {
                            Icon(
                                Icons.Outlined.ChatBubbleOutline,
                                contentDescription = I18n.t("chat_open", model.characterName),
                                modifier = Modifier.graphicsLayer { alpha = launcherContentAlpha },
                            )
                        }

                        if (transition.currentState || transition.targetState) {
                            ChatPanelContent(
                                model = model,
                                viewModel = viewModel,
                                settings = settings,
                                compactForIme = compactForIme,
                                input = input,
                                showingHistory = showingHistory,
                                onHistoryRequest = { showingHistory = true },
                                onHistoryBack = { showingHistory = false },
                                onNewConversation = {
                                    input.value = ""
                                    viewModel.startNewConversation(model.characterId)
                                    showingHistory = false
                                },
                                onConversationSelected = { conversationId ->
                                    input.value = ""
                                    viewModel.selectConversation(model.characterId, conversationId)
                                    showingHistory = false
                                },
                                onDeleteRequest = { pendingDelete = it },
                                onCollapse = { onExpandedChange(false) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = panelContentAlpha }
                                    .padding(if (compactForIme) 4.dp else 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { conversation ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(I18n.t("chat_delete_conversation")) },
            text = {
                Text(
                    I18n.t(
                        "chat_delete_conversation_confirm",
                        conversation.title.ifBlank { I18n.t("chat_new_conversation") },
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteConversation(model.characterId, conversation.id)
                    pendingDelete = null
                }) { Text(I18n.t("confirm")) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(I18n.t("cancel")) } },
        )
    }
}

@Composable
private fun ChatPanelContent(
    model: ModelChoice,
    viewModel: Live2DChatViewModel,
    settings: LlmSettings,
    compactForIme: Boolean,
    input: MutableState<String>,
    showingHistory: Boolean,
    onHistoryRequest: () -> Unit,
    onHistoryBack: () -> Unit,
    onNewConversation: () -> Unit,
    onConversationSelected: (String) -> Unit,
    onDeleteRequest: (ChatConversationSummary) -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lineMode = loadLineUiEnabled(context)
    val displayPreferences = ChatDisplayPreferences.load(context)
    val lineBackgroundColor = Color(displayPreferences.lineBackgroundColor)
    val lineForegroundColor = if (lineBackgroundColor.luminance() < 0.45f) Color.White else Color(0xFF1B1B1B)
    val scope = rememberCoroutineScope()
    val imageInputEnabled = settings.imageInputEnabled
    var selectedImages by remember { mutableStateOf<List<PickedImage>>(emptyList()) }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 9),
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val picked = uris.mapNotNull { uri ->
                    contentUriToImageDataUrl(context, uri)?.let { PickedImage(uri, it) }
                }
                selectedImages = (selectedImages + picked).distinctBy { it.uri }
            }
        }
    }

    if (showingHistory) {
        ChatHistoryPanel(
            state = state,
            onBack = onHistoryBack,
            onNewConversation = onNewConversation,
            onConversationSelected = onConversationSelected,
            onDeleteRequest = onDeleteRequest,
            modifier = modifier,
        )
        return
    }

    Column(modifier) {
        if (!compactForIme) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        model.characterName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "本机模式 · ${settings.model.ifBlank { I18n.t("chat_not_configured_short") }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lineMode) lineForegroundColor.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onHistoryRequest) {
                    Icon(Icons.Outlined.History, contentDescription = I18n.t("chat_history"))
                }
                IconButton(onClick = onCollapse) {
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = I18n.t("chat_minimize"))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (state.isHistoryLoading) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            if (!compactForIme) {
                ChatMessageList(
                    messages = state.messages,
                    streaming = viewModel.streaming,
                    isGenerating = state.isGenerating,
                    showReasoning = settings.showReasoning,
                    continuingReplyId = state.continuingReplyId,
                    revealingReplyId = state.revealingReplyId,
                    revealedSegmentCount = state.revealedSegmentCount,
                    onReplay = { message -> viewModel.replayMessage(model.characterId, message.content) },
                    characterId = model.characterId,
                    characterName = model.characterName,
                    lineMode = lineMode,
                    displayPreferences = displayPreferences,
                    versionPositions = state.versionPositions,
                    restoreReplyId = state.restoreReplyId,
                    onSwitchVersion = if (!state.isGenerating) viewModel::switchMessageVersion else null,
                    onEditMessage = if (!state.isGenerating) { message, text, keep ->
                        viewModel.editAndResend(model, message.id, text, keep)
                        Unit
                    } else null,
                    onRegenerateMessage = if (!state.isGenerating) { message ->
                        viewModel.regenerate(model, message.id)
                        Unit
                    } else null,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
            val hasPartialReply = ChatContinuation.canContinue(state.messages.lastOrNull())
            if (hasPartialReply && displayPreferences.showContinueGeneration && !displayPreferences.multiPartReplies && !state.isGenerating) {
                TextButton(
                    onClick = { viewModel.continueReply(model) },
                    modifier = Modifier.align(Alignment.End),
                ) { Text(I18n.t("chat_continue_generation")) }
            }
            ChatRequestError(state.error, displayPreferences.showRetryIcon, onRetry = { viewModel.retry(model) },
                retryEnabled = !hasPartialReply)
            if (!settings.isConfigured && !state.isGenerating) LlmSetupHint()
            if (!compactForIme && selectedImages.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    selectedImages.forEach { image ->
                        PickedImageThumb(
                            uri = image.uri,
                            onRemove = { selectedImages = selectedImages - image },
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
            ) {
                if (imageInputEnabled) {
                    IconButton(
                        onClick = { imagePicker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !state.isGenerating,
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = I18n.t("chat_add_image"))
                    }
                }
                OutlinedTextField(
                    value = input.value,
                    onValueChange = { input.value = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(I18n.t("chat_input_hint")) },
                    maxLines = if (compactForIme) 1 else 4,
                    enabled = !state.isGenerating,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        val message = input.value
                        val images = selectedImages.map { it.dataUrl }
                        if ((message.isNotBlank() || images.isNotEmpty()) && viewModel.send(model, message, images)) {
                            input.value = ""
                            selectedImages = emptyList()
                        }
                    }),
                    shape = RoundedCornerShape(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        val message = input.value
                        val images = selectedImages.map { it.dataUrl }
                        if (state.isGenerating) {
                            viewModel.stop()
                        } else if (message.isNotBlank() || images.isNotEmpty()) {
                            if (viewModel.send(model, message, images)) {
                                input.value = ""
                                selectedImages = emptyList()
                            }
                        }
                    },
                    enabled = state.isGenerating || (settings.isConfigured && (input.value.isNotBlank() || selectedImages.isNotEmpty())),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        if (state.isGenerating) Icons.Outlined.Stop else Icons.Outlined.Send,
                        contentDescription = I18n.t(if (state.isGenerating) "chat_stop" else "chat_send"),
                    )
                }
            }
        }
    }
    ContinuationModelDialog(state, viewModel, model)
}

@Composable
internal fun LlmSetupHint() {
    val context = LocalContext.current
    TextButton(onClick = {
        context.startActivity(android.content.Intent(context, LlmSettingsActivity::class.java))
    }) { Text(I18n.t("chat_not_configured")) }
}

@Composable
internal fun ContinuationModelDialog(state: ChatUiState, viewModel: Live2DChatViewModel, model: ModelChoice) {
    val fallback = state.continuationFallback?.takeIf { it.replyId == state.messages.lastOrNull()?.id } ?: return
    AlertDialog(
        onDismissRequest = viewModel::dismissContinuationFallback,
        title = { Text(I18n.t("llm_continue_model_title")) },
        text = { Text(I18n.t("llm_continue_model_confirm", fallback.label)) },
        confirmButton = {
            TextButton(onClick = { viewModel.continueReply(model, fallback) }) {
                Text(I18n.t("chat_continue_generation"))
            }
        },
        dismissButton = { TextButton(onClick = viewModel::dismissContinuationFallback) { Text(I18n.t("cancel")) } },
    )
}

@Composable
private fun ChatHistoryPanel(
    state: ChatUiState,
    onBack: () -> Unit,
    onNewConversation: () -> Unit,
    onConversationSelected: (String) -> Unit,
    onDeleteRequest: (ChatConversationSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = I18n.t("back"))
            }
            Text(
                I18n.t("chat_history"),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onNewConversation) {
                Icon(Icons.Outlined.AddComment, contentDescription = I18n.t("chat_new_conversation"))
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            state.isHistoryLoading -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            state.conversations.isEmpty() -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    I18n.t("chat_history_empty"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = state.conversations,
                    key = { it.id },
                    contentType = { "conversation" },
                ) { conversation ->
                    val selected = conversation.id == state.conversationId
                    Surface(
                        onClick = { onConversationSelected(conversation.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    conversation.title.ifBlank { I18n.t("chat_new_conversation") },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                                Text(
                                    conversation.preview.ifBlank { I18n.t("chat_empty_conversation") },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    formatConversationTimestamp(conversation.updatedAt),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = I18n.t("chat_current_conversation"),
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(onClick = { onDeleteRequest(conversation) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = I18n.t("chat_delete_conversation"),
                                )
                            }
                        }
                    }
                }
            }
        }
        state.error?.let { error ->
            Spacer(Modifier.height(8.dp))
            Text(
                chatErrorText(error),
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

// DateFormat 创建很贵（要读 locale 数据），而这两个方法在消息列表里逐条、逐次重组调用。
private val conversationTimestampFormat by lazy {
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
}

private fun formatConversationTimestamp(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return conversationTimestampFormat.format(Date(timestamp))
}

@Composable
internal fun ChatRequestError(
    error: String?,
    showRetryIcon: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retryEnabled: Boolean = true,
) {
    error?.let { error ->
        Surface(
            modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    I18n.t("chat_request_failed") + "\n" + chatErrorText(error),
                    modifier = Modifier.weight(1f).heightIn(max = 120.dp).verticalScroll(rememberScrollState()),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (retryEnabled && isRetryableChatError(error)) {
                    if (showRetryIcon) {
                        IconButton(onClick = onRetry) {
                            Icon(Icons.Outlined.Refresh, contentDescription = I18n.t("chat_retry"))
                        }
                    } else {
                        TextButton(onClick = onRetry) { Text(I18n.t("chat_retry")) }
                    }
                }
            }
        }
    }
}

private fun chatErrorText(error: String): String = when (error) {
    "CHAT_REPLY_FORMAT_INVALID" -> I18n.t("chat_reply_format_invalid")
    Live2DChatViewModel.ERROR_LLM_NOT_CONFIGURED -> I18n.t("chat_not_configured")
    Live2DChatViewModel.ERROR_HISTORY_LOAD -> I18n.t("chat_history_load_failed")
    Live2DChatViewModel.ERROR_HISTORY_SAVE -> I18n.t("chat_history_save_failed")
    Live2DChatViewModel.ERROR_HISTORY_DELETE -> I18n.t("chat_history_delete_failed")
    else -> com.bangdream.pet.llm.llmErrorText(error)
}

private fun isRetryableChatError(error: String): Boolean = error !in setOf(
    Live2DChatViewModel.ERROR_LLM_NOT_CONFIGURED,
    Live2DChatViewModel.ERROR_HISTORY_LOAD,
    Live2DChatViewModel.ERROR_HISTORY_SAVE,
    Live2DChatViewModel.ERROR_HISTORY_DELETE,
)

private fun calculateImeOverlapPx(
    containerBottomOnScreenPx: Float,
    imeTopOnScreenPx: Int,
    imeHeightPx: Int,
): Float {
    if (imeHeightPx <= 0 || containerBottomOnScreenPx <= 0f) return 0f
    return (containerBottomOnScreenPx - imeTopOnScreenPx).coerceIn(0f, imeHeightPx.toFloat())
}

@Composable
internal fun ChatMessageList(
    messages: List<ChatMessage>,
    streaming: StateFlow<ChatStreamUiState>,
    isGenerating: Boolean,
    showReasoning: Boolean,
    continuingReplyId: String? = null,
    revealingReplyId: String? = null,
    revealedSegmentCount: Int = Int.MAX_VALUE,
    onReplay: ((ChatMessage) -> Unit)? = null,
    highlightQuery: String? = null,
    scrollToMessageId: String? = null,
    characterId: String? = null,
    characterName: String? = null,
    lineMode: Boolean = false,
    displayPreferences: ChatDisplayPreferences = ChatDisplayPreferences(),
    versionPositions: Map<String, MessageVersionPosition> = emptyMap(),
    restoreReplyId: String? = null,
    onSwitchVersion: ((String) -> Unit)? = null,
    onEditMessage: ((ChatMessage, String, Boolean) -> Unit)? = null,
    onRegenerateMessage: ((ChatMessage) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val avatar = if (lineMode) rememberChatAvatar(characterId) else null
    val userAvatar: ImageBitmap? = null
    val context = LocalContext.current
    var actionMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var editDraft by remember { mutableStateOf("") }
    var keepImages by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val checkpoint = messages.lastOrNull { it.recollection != null }
    var showDiary by remember(checkpoint?.id) { mutableStateOf(false) }
    if (showDiary) checkpoint?.recollection?.let { RecollectionDialog(it) { showDiary = false } }
    val stream by streaming.collectAsStateWithLifecycle()
    val hasStreamContent by remember(streaming, showReasoning) {
        derivedStateOf { stream.text.isNotBlank() || (showReasoning && stream.reasoning.isNotBlank()) }
    }
    val showStreamRow = isGenerating && continuingReplyId == null && hasStreamContent
    val itemCount = messages.size + if (showStreamRow) 1 else 0
    val bottomTolerance = with(LocalDensity.current) { 24.dp.roundToPx() }
    var previousItemCount by remember { mutableIntStateOf(0) }
    var consumedJump by remember { mutableStateOf(false) }
    LaunchedEffect(scrollToMessageId, messages.size) {
        val targetId = scrollToMessageId ?: return@LaunchedEffect
        val index = messages.indexOfFirst { it.id == targetId }
        if (index >= 0) {
            listState.scrollToItem(index)
            // 标记本次跳转已被处理，避免随后被「自动跟随到底部」覆盖
            consumedJump = true
        }
    }
    LaunchedEffect(itemCount, messages.lastOrNull()?.id, revealingReplyId, revealedSegmentCount, checkpoint?.id) {
        val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        val wasNearBottom = shouldFollowNewChatContent(previousItemCount, lastVisibleIndex)
        previousItemCount = itemCount
        if (itemCount > 0 && wasNearBottom && !consumedJump) {
            listState.scrollToItem(itemCount - 1)
            if (messages.lastOrNull()?.segments?.size?.let { it > 1 } == true) delay(180)
            withFrameNanos { }
            val layout = listState.layoutInfo
            val last = layout.visibleItemsInfo.firstOrNull { it.index == itemCount - 1 }
            val offset = ((last?.size ?: 0) - (layout.viewportEndOffset - layout.viewportStartOffset)).coerceAtLeast(0)
            if (offset > 0) listState.scrollToItem(itemCount - 1, offset)
        }
        consumedJump = false
    }
    LaunchedEffect(isGenerating, itemCount, continuingReplyId, bottomTolerance) {
        if (!isGenerating || (!showStreamRow && continuingReplyId == null)) return@LaunchedEffect
        var previous: Pair<Int, Int>? = null
        snapshotFlow {
            val layout = listState.layoutInfo
            layout.visibleItemsInfo.lastOrNull()?.takeIf { it.index == itemCount - 1 }
                ?.let { it.size to (it.offset + it.size - layout.viewportEndOffset) }
        }.collect { tail ->
            val before = previous
            previous = tail
            // Only follow height added to the bottom bubble, without resetting the list position.
            if (tail != null && before != null && tail.first > before.first &&
                before.second <= bottomTolerance && tail.second > 0 && !listState.isScrollInProgress) {
                listState.scrollBy(tail.second.toFloat())
            }
        }
    }
    BoxWithConstraints(modifier = modifier) {
        val bubbleMaxWidth = (maxWidth * if (lineMode && displayPreferences.showMessageTime && displayPreferences.showMonthDay) 0.56f else if (lineMode) 0.68f else 0.82f).coerceAtMost(560.dp)
        Box(Modifier.fillMaxSize().then(if (lineMode) Modifier.background(Color(displayPreferences.lineBackgroundColor)) else Modifier)) {
            if (lineMode) LineChatBackground(displayPreferences.lineBackgroundImagePath, Modifier.fillMaxSize())
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                items = messages,
                key = { it.id },
                contentType = { "message" },
            ) { message ->
                val replay = if (displayPreferences.showReadAloud && onReplay != null && message.role == "assistant") {
                    { onReplay(message) }
                } else {
                    null
                }
                val continuing = isGenerating && message.id == continuingReplyId
                val live = if (continuing) stream else null
                val parts = message.segments.takeIf { message.role == "assistant" && it.isNotEmpty() }
                    ?: listOf(message.content + live?.text.orEmpty())
                val count = if (message.id == revealingReplyId) revealedSegmentCount.coerceIn(1, parts.size) else parts.size
                Column {
                    parts.forEachIndexed { partIndex, part ->
                        AnimatedVisibility(
                            visible = partIndex < count,
                            enter = fadeIn(tween(160)) + expandVertically(tween(160)),
                        ) {
                            Column {
                                if (partIndex > 0) Spacer(Modifier.height(5.dp))
                                val firstPart = partIndex == 0
                                val lastPart = partIndex == parts.lastIndex
                                ChatBubble(
                                    message.role,
                                    part,
                                    reasoning = if (showReasoning && firstPart) {
                                        if (live == null) message.reasoning
                                        else listOfNotNull(message.reasoning, live.reasoning.takeIf(String::isNotBlank))
                                            .joinToString("\n\n").takeIf(String::isNotBlank)
                                    } else null,
                                    highlightQuery = highlightQuery,
                                    onReplay = replay.takeIf { lastPart },
                                    groupContinuation = !firstPart,
                                    showMessageMetadata = lastPart,
                                    timestamp = message.timestamp,
                                    images = message.images,
                                    avatar = avatar,
                                    userAvatar = userAvatar,
                                    lineMode = lineMode,
                                    senderName = characterName,
                                    displayPreferences = displayPreferences,
                                    versionPosition = versionPositions[message.id].takeIf { lastPart },
                                    onSwitchVersion = onSwitchVersion,
                                    onRestoreReply = if (lastPart && message.id == messages.lastOrNull()?.id && restoreReplyId != null && onSwitchVersion != null) {
                                        { onSwitchVersion(restoreReplyId) }
                                    } else null,
                                    onRegenerate = if (lastPart && message.role == "assistant" && onRegenerateMessage != null) {
                                        { onRegenerateMessage(message) }
                                    } else null,
                                    onLongPress = if ((message.role == "user" && onEditMessage != null) ||
                                        (message.role == "assistant" && onRegenerateMessage != null)) {
                                        { actionMessage = message }
                                    } else null,
                                    read = message.read,
                                    maxBubbleWidth = bubbleMaxWidth,
                                )
                            }
                        }
                    }
                    if (message.id == checkpoint?.id) {
                        Row(
                            Modifier.fillMaxWidth().clickable { showDiary = true }.padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HorizontalDivider(Modifier.weight(1f))
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(I18n.t("chat_compressed"), Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium)
                            }
                            HorizontalDivider(Modifier.weight(1f))
                        }
                    }
                }
            }
            if (showStreamRow) {
                item(key = "streaming", contentType = "message") {
                    val live = stream
                    ChatBubble(
                        "assistant",
                        live.text,
                        reasoning = live.reasoning.takeIf { showReasoning },
                        avatar = avatar,
                        userAvatar = userAvatar,
                        lineMode = lineMode,
                        senderName = characterName,
                        displayPreferences = displayPreferences,
                        maxBubbleWidth = bubbleMaxWidth,
                    )
                }
            }
        }
        }
    }
    actionMessage?.let { selected ->
        AlertDialog(
            onDismissRequest = { actionMessage = null },
            title = { Text(I18n.t(if (selected.role == "user") "chat_user_message_actions" else "chat_assistant_message_actions")) },
            text = { Text(selected.content.take(160)) },
            confirmButton = {
                TextButton(onClick = {
                    actionMessage = null
                    if (selected.role == "user") {
                        editDraft = selected.content
                        keepImages = true
                        editMessage = selected
                    } else {
                        onRegenerateMessage?.invoke(selected)
                    }
                }) { Text(I18n.t(if (selected.role == "user") "chat_edit_and_resend" else "chat_regenerate")) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("message", selected.content))
                        actionMessage = null
                    }) { Text(I18n.t("chat_copy")) }
                    TextButton(onClick = { actionMessage = null }) { Text(I18n.t("cancel")) }
                }
            },
        )
    }
    editMessage?.let { selected ->
        AlertDialog(
            onDismissRequest = { editMessage = null },
            title = { Text(I18n.t("chat_edit_message")) },
            text = {
                Column {
                    Text(I18n.t("chat_edit_branch_hint"))
                    OutlinedTextField(
                        value = editDraft,
                        onValueChange = { editDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 8,
                    )
                    if (selected.images.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(I18n.t("chat_keep_images", selected.images.size), modifier = Modifier.weight(1f))
                            Switch(checked = keepImages, onCheckedChange = { keepImages = it })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onEditMessage?.invoke(selected, editDraft, keepImages)
                    editMessage = null
                }, enabled = editDraft.isNotBlank() || (keepImages && selected.images.isNotEmpty())) { Text(I18n.t("chat_resend_generate")) }
            },
            dismissButton = { TextButton(onClick = { editMessage = null }) { Text(I18n.t("cancel")) } },
        )
    }
}

internal fun shouldFollowNewChatContent(previousItemCount: Int, lastVisibleIndex: Int): Boolean =
    previousItemCount <= 0 || lastVisibleIndex < 0 || lastVisibleIndex >= previousItemCount - 2

/** 气泡与指向头像的短尾巴共用同一轮廓，避免独立叠图留下接缝。 */
private class LineBubbleShape(private val fromUser: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val tail = with(density) { 7.dp.toPx() }
        val radius = minOf(with(density) { 18.dp.toPx() }, size.height / 2f, (size.width - tail) / 2f)
        val left = if (fromUser) 0f else tail
        val right = if (fromUser) size.width - tail else size.width
        val bottom = size.height
        val path = Path().apply {
            if (fromUser) {
                moveTo(left + radius, 0f)
                lineTo(right - tail, 0f)
                quadraticTo(right - tail * 0.25f, tail * 0.55f, size.width, tail)
                quadraticTo(right, tail * 1.4f, right, tail * 2f)
            } else {
                moveTo(left + tail, 0f)
                lineTo(right - radius, 0f)
                quadraticTo(right, 0f, right, radius)
            }
            lineTo(right, bottom - radius)
            quadraticTo(right, bottom, right - radius, bottom)
            lineTo(left + radius, bottom)
            quadraticTo(left, bottom, left, bottom - radius)
            if (fromUser) {
                lineTo(left, radius)
                quadraticTo(left, 0f, left + radius, 0f)
            } else {
                lineTo(left, tail * 2f)
                quadraticTo(left, tail * 1.4f, 0f, tail)
                quadraticTo(left + tail * 0.25f, tail * 0.55f, left + tail, 0f)
            }
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
internal fun ChatBubble(
    role: String,
    content: String,
    reasoning: String? = null,
    highlightQuery: String? = null,
    onReplay: (() -> Unit)? = null,
    timestamp: Long = 0L,
    images: List<String> = emptyList(),
    avatar: ImageBitmap? = null,
    userAvatar: ImageBitmap? = null,
    lineMode: Boolean = false,
    senderName: String? = null,
    displayPreferences: ChatDisplayPreferences = ChatDisplayPreferences(),
    versionPosition: MessageVersionPosition? = null,
    onSwitchVersion: ((String) -> Unit)? = null,
    onRestoreReply: (() -> Unit)? = null,
    onRegenerate: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    read: Boolean = false,
    maxBubbleWidth: Dp = 420.dp,
    groupContinuation: Boolean = false,
    showMessageMetadata: Boolean = true,
) {
    val fromUser = role == "user"
    val lineBubbleColor = Color(if (fromUser) displayPreferences.lineOwnBubbleColor else displayPreferences.lineOtherBubbleColor)
    val lineBubbleTextColor = if (lineBubbleColor.luminance() < 0.45f) Color.White else Color(0xFF1B1B1B)
    val context = LocalContext.current
    var previewImage by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (fromUser) Alignment.End else Alignment.Start,
    ) {
        if (!reasoning.isNullOrBlank()) {
            ReasoningFold(reasoning, maxBubbleWidth)
            Spacer(Modifier.height(6.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top,
        ) {
            if (!fromUser && lineMode) {
                if (groupContinuation) Spacer(Modifier.size(40.dp)) else LineAvatar(avatar, isUser = false)
                Spacer(Modifier.width(8.dp))
            }
            Column(
                modifier = Modifier.widthIn(max = maxBubbleWidth + if (lineMode) 80.dp else 0.dp).padding(
                    start = if (lineMode && !fromUser && groupContinuation) 7.dp else 0.dp,
                    end = if (lineMode && fromUser && groupContinuation) 7.dp else 0.dp,
                ),
                horizontalAlignment = if (fromUser) Alignment.End else Alignment.Start,
            ) {
                if (!fromUser && lineMode && !groupContinuation && !senderName.isNullOrBlank()) {
                    Text(
                        senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF354B59),
                        modifier = Modifier.padding(start = 7.dp, bottom = 3.dp),
                    )
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    if (showMessageMetadata && fromUser && lineMode && (displayPreferences.showMessageTime || read)) {
                        LineMessageMetadata(
                            time = if (displayPreferences.showMessageTime) formatMessageTime(context, timestamp, displayPreferences.showMonthDay) else "",
                            read = read,
                            displayPreferences = displayPreferences,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                Surface(
                    modifier = Modifier.widthIn(max = maxBubbleWidth).then(
                        if (onLongPress != null) Modifier.combinedClickable(onClick = {}, onLongClick = onLongPress) else Modifier
                    ),
                    shape = if (lineMode) {
                        if (groupContinuation) RoundedCornerShape(18.dp) else remember(fromUser) { LineBubbleShape(fromUser) }
                    } else RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (fromUser) 20.dp else 6.dp,
                        bottomEnd = if (fromUser) 6.dp else 20.dp,
                    ),
                    color = if (lineMode) {
                        lineBubbleColor
                    } else if (fromUser) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                ) {
                    Column(Modifier.padding(
                        start = if (lineMode && !fromUser && !groupContinuation) 21.dp else 14.dp,
                        end = if (lineMode && fromUser && !groupContinuation) 21.dp else 14.dp,
                        top = 10.dp,
                        bottom = 10.dp,
                    )) {
                        val ranges = remember(content, highlightQuery) {
                            if (highlightQuery.isNullOrBlank()) {
                                emptyList()
                            } else {
                                ChatTextSearch.findHighlightRanges(content, highlightQuery)
                            }
                        }
                        if (onLongPress == null) SelectionContainer {
                            if (ranges.isEmpty()) {
                                Text(content, style = MaterialTheme.typography.bodyMedium, color = if (lineMode) lineBubbleTextColor else Color.Unspecified)
                            } else {
                                val annotated = buildAnnotatedString {
                                    var last = 0
                                    for (range in ranges.sortedBy { it.first }) {
                                        val start = range.first.coerceIn(0, content.length)
                                        val end = range.last.plus(1).coerceIn(start, content.length)
                                        if (start > last) append(content.substring(last, start))
                                        withStyle(
                                            SpanStyle(
                                                background = Color(0x66FFD54F),
                                                fontWeight = FontWeight.Bold,
                                            )
                                        ) {
                                            append(content.substring(start, end))
                                        }
                                        last = end
                                    }
                                    if (last < content.length) append(content.substring(last))
                                }
                                Text(annotated, style = MaterialTheme.typography.bodyMedium, color = if (lineMode) lineBubbleTextColor else Color.Unspecified)
                            }
                        } else {
                            Text(content, style = MaterialTheme.typography.bodyMedium, color = if (lineMode) lineBubbleTextColor else Color.Unspecified)
                        }
                        if (images.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                images.take(9).forEach { dataUrl ->
                                    MessageImageThumb(dataUrl = dataUrl, onClick = { previewImage = dataUrl })
                                }
                            }
                        }
                    }
                }
                    if (showMessageMetadata && !fromUser && lineMode) {
                        LineMessageMetadata(
                            time = if (displayPreferences.showMessageTime) formatMessageTime(context, timestamp, displayPreferences.showMonthDay) else "",
                            read = false,
                            displayPreferences = displayPreferences,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
                if (!lineMode && showMessageMetadata) {
                    Row(
                        modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (fromUser && read) {
                            Text(
                                I18n.t("chat_read_receipt"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                            )
                            if (timestamp > 0L && displayPreferences.showMessageTime) Spacer(Modifier.width(6.dp))
                        }
                        if (timestamp > 0L && displayPreferences.showMessageTime) {
                            Text(
                                formatMessageTime(context, timestamp, displayPreferences.showMonthDay),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (onReplay != null) {
                            if ((timestamp > 0L && displayPreferences.showMessageTime) || read) Spacer(Modifier.width(6.dp))
                            IconButton(
                                onClick = onReplay,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.VolumeUp,
                                    contentDescription = I18n.t("chat_speak"),
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (onRegenerate != null && displayPreferences.showRetryIcon) {
                            IconButton(onClick = onRegenerate, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.Refresh, contentDescription = I18n.t("chat_regenerate"), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                if (lineMode && (onReplay != null || (onRegenerate != null && displayPreferences.showRetryIcon))) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onReplay != null) {
                            IconButton(onClick = onReplay, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.VolumeUp, contentDescription = I18n.t("chat_speak"), modifier = Modifier.size(16.dp))
                            }
                        }
                        if (onRegenerate != null && displayPreferences.showRetryIcon) {
                            IconButton(onClick = onRegenerate, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.Refresh, contentDescription = I18n.t("chat_regenerate"), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                if (versionPosition != null && versionPosition.total > 1 && onSwitchVersion != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { onSwitchVersion(versionPosition.siblingIds[versionPosition.index - 1]) },
                            enabled = versionPosition.index > 0,
                        ) { Text("‹") }
                        Text("${versionPosition.index + 1}/${versionPosition.total}", style = MaterialTheme.typography.labelSmall)
                        TextButton(
                            onClick = { onSwitchVersion(versionPosition.siblingIds[versionPosition.index + 1]) },
                            enabled = versionPosition.index < versionPosition.total - 1,
                        ) { Text("›") }
                    }
                }
                if (onRestoreReply != null) {
                    TextButton(onClick = onRestoreReply) { Text(I18n.t("chat_view_previous_replies")) }
                }
            }
        }
    }

    previewImage?.let { dataUrl ->
        MessageImagePreview(dataUrl = dataUrl, onDismiss = { previewImage = null })
    }
}

@Composable
private fun rememberChatAvatar(characterId: String?): ImageBitmap? {
    if (characterId == null) return null
    val context = LocalContext.current
    val appContext = context.applicationContext
    val customFile = remember(characterId) { AvatarManager.customAvatarFile(appContext, characterId) }
    val defaultPath = remember(characterId) { AvatarManager.defaultAvatarAssetPath(appContext, characterId) }
    val key = remember(characterId, customFile?.lastModified()) {
        if (customFile != null) {
            "chat-avatar:custom:$characterId:${customFile.lastModified()}"
        } else {
            "chat-avatar:default:$characterId"
        }
    }
    var avatar by remember(key) { mutableStateOf(ImageBitmapCache.get(key)) }
    LaunchedEffect(key) {
        if (avatar != null || ImageBitmapCache.isKnownMissing(key)) return@LaunchedEffect
        val decoded = withContext(Dispatchers.IO) {
            when {
                customFile != null -> SampledImageDecoder.decodeBytes(customFile.readBytes(), 128)
                defaultPath != null -> SampledImageDecoder.decodeAsset(appContext, defaultPath, 128)
                else -> null
            }
        }
        if (decoded == null) ImageBitmapCache.markMissing(key) else ImageBitmapCache.put(key, decoded)
        avatar = decoded
    }
    return avatar
}

@Composable
private fun LineAvatar(bitmap: ImageBitmap?, isUser: Boolean) {
    val background = if (isUser) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
        } else if (isUser) {
            Text(
                "我",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                "AI",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MessageImageThumb(dataUrl: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        DecodedImage(dataUrl = dataUrl, maxEdge = 256, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun MessageImagePreview(dataUrl: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            DecodedImage(
                dataUrl = dataUrl,
                maxEdge = 2048,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Fit,
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Icon(Icons.Outlined.Close, contentDescription = I18n.t("close"), tint = Color.White)
            }
        }
    }
}

@Composable
private fun DecodedImage(
    dataUrl: String,
    maxEdge: Int,
    modifier: Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    // key 必须包含完整 dataUrl：不同图片 base64 前缀可能相同，短 key 会碰撞导致重复展示第一张
    val key = "chat-img:$maxEdge:$dataUrl"
    var bitmap by remember(key) { mutableStateOf(ImageBitmapCache.get(key)) }
    LaunchedEffect(key) {
        if (bitmap != null || ImageBitmapCache.isKnownMissing(key)) return@LaunchedEffect
        val bytes = dataUrlToBytes(dataUrl)
        val decoded = bytes?.let {
            withContext(Dispatchers.IO) { SampledImageDecoder.decodeBytes(it, maxEdge) }
        }
        if (decoded == null) ImageBitmapCache.markMissing(key) else ImageBitmapCache.put(key, decoded)
        bitmap = decoded
    }
    if (bitmap != null) {
        Image(bitmap = bitmap!!, contentDescription = null, modifier = modifier, contentScale = contentScale)
    }
}

private fun dataUrlToBytes(dataUrl: String): ByteArray? {
    val comma = dataUrl.indexOf(',')
    if (comma < 0) return null
    return runCatching { Base64.decode(dataUrl.substring(comma + 1), Base64.NO_WRAP) }.getOrNull()
}

private fun formatMessageTime(context: android.content.Context, timestamp: Long, showMonthDay: Boolean): String {
    if (timestamp <= 0L) return ""
    val time = android.text.format.DateFormat.getTimeFormat(context).format(Date(timestamp))
    if (!showMonthDay) return time
    val datePattern = android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "Md")
    return "${SimpleDateFormat(datePattern, Locale.getDefault()).format(Date(timestamp))} $time"
}

@Composable
private fun LineMessageMetadata(
    time: String,
    read: Boolean,
    displayPreferences: ChatDisplayPreferences,
    modifier: Modifier = Modifier,
) {
    if (time.isBlank() && !read) return
    val imageBackground = !displayPreferences.lineBackgroundImagePath.isNullOrBlank()
    val textColor = if (imageBackground || Color(displayPreferences.lineBackgroundColor).luminance() < 0.45f) Color.White else Color(0xFF435B69)
    val metadataModifier = if (imageBackground) {
        modifier.background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(5.dp)).padding(horizontal = 3.dp, vertical = 2.dp)
    } else modifier
    Column(metadataModifier, horizontalAlignment = Alignment.End) {
        if (read) Text(I18n.t("chat_read_receipt"), style = MaterialTheme.typography.labelSmall, color = textColor)
        if (time.isNotBlank()) Text(time, style = MaterialTheme.typography.labelSmall, color = textColor)
    }
}

/** 可折叠的深度思考（思维链）块。 */
@Composable
private fun ReasoningFold(reasoning: String, maxBubbleWidth: Dp = 420.dp) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        onClick = { expanded = !expanded },
        modifier = Modifier.widthIn(max = maxBubbleWidth),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "深度思考",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (expanded) {
                Text(
                    reasoning,
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
