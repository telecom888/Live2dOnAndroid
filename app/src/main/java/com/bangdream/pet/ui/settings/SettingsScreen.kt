package com.bangdream.pet.ui.settings

import android.app.WallpaperManager
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import com.bangdream.pet.data.DataRepository
import com.bangdream.pet.llm.ChatConversationSummary
import com.bangdream.pet.llm.ChatHistoryRepository
import androidx.compose.foundation.lazy.LazyListScope
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bangdream.pet.DarkModeSetting
import com.bangdream.pet.ChatDisplayPreferences
import com.bangdream.pet.LineBackgroundImageStore
import com.bangdream.pet.I18n
import com.bangdream.pet.RenderResolution
import com.bangdream.pet.RenderSettings
import com.bangdream.pet.ui.design.VisualGuard
import com.bangdream.pet.ui.design.appEntrance
import com.bangdream.pet.ui.design.appHazeSource
import com.bangdream.pet.ui.design.appLiquidGlass
import com.bangdream.pet.ui.design.appPressScale
import com.bangdream.pet.ui.design.rememberLiquidGlassState
import com.bangdream.pet.ui.design.emphasizedTween
import com.bangdream.pet.ui.design.expressiveTween
import com.bangdream.pet.ThemeSettings
import android.widget.Toast
import com.bangdream.pet.ANIMATION_CHOICES
import com.bangdream.pet.VOICE_PROVIDER_CUSTOM
import com.bangdream.pet.VOICE_PROVIDER_MIMO
import com.bangdream.pet.VoiceSettings
import com.bangdream.pet.loadBubbleEnabled
import com.bangdream.pet.loadLineUiEnabled
import com.bangdream.pet.saveLineUiEnabled
import com.bangdream.pet.loadLineNavEnabled
import com.bangdream.pet.saveLineNavEnabled
import com.bangdream.pet.loadBubbleDurationSeconds
import com.bangdream.pet.saveBubbleDurationSeconds
import com.bangdream.pet.loadReplyVoiceEnabled
import com.bangdream.pet.BuiltinVoiceLanguage
import com.bangdream.pet.loadBuiltinVoiceLanguage
import com.bangdream.pet.loadDesktopLipSyncEnabled
import com.bangdream.pet.loadDesktopVoiceEnabled
import com.bangdream.pet.saveBuiltinVoiceLanguage
import com.bangdream.pet.saveDesktopLipSyncEnabled
import com.bangdream.pet.saveDesktopVoiceEnabled
import com.bangdream.pet.saveReplyVoiceEnabled
import com.bangdream.pet.saveBubbleEnabled
import com.bangdream.pet.data.ModelChoice
import com.bangdream.pet.AvatarManager
import com.bangdream.pet.ui.ImageBitmapCache
import com.bangdream.pet.ui.chat.LineChatBackground
import com.bangdream.pet.ui.SampledImageDecoder
import com.bangdream.pet.isWallpaperEnabled
import com.bangdream.pet.loadWallpaperMode
import com.bangdream.pet.saveWallpaperMode
import com.bangdream.pet.loadIdleAnimationEnabled
import com.bangdream.pet.loadIdleAnimations
import com.bangdream.pet.loadIdleIntervalMs
import com.bangdream.pet.loadSwipeAnimationEnabled
import com.bangdream.pet.loadTouchAnimationEnabled
import com.bangdream.pet.loadTouchAnimations
import com.bangdream.pet.loadWallpaperBackgroundUri
import com.bangdream.pet.persistBackgroundUri
import com.bangdream.pet.saveIdleAnimationEnabled
import com.bangdream.pet.saveIdleAnimations
import com.bangdream.pet.saveIdleIntervalMs
import com.bangdream.pet.saveSwipeAnimationEnabled
import com.bangdream.pet.saveTouchAnimationEnabled
import com.bangdream.pet.saveTouchAnimations
import com.bangdream.pet.saveWallpaperBackgroundUri
import com.bangdream.pet.setWallpaperEnabled
import com.bangdream.pet.voice.BuiltinVoiceManager
import com.bangdream.pet.voice.VoiceSamples
import com.bangdream.pet.wallpaper.Live2DWallpaperService
import com.bangdream.pet.wallpaper.WallpaperBackup
import com.bangdream.pet.wallpaper.WallpaperUtils
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun SettingsScreen(
    selectedModel: ModelChoice?,
    themeSettings: ThemeSettings,
    onThemeSettingsChanged: (ThemeSettings) -> Unit,
    renderSettings: RenderSettings,
    onRenderSettingsChanged: (RenderSettings) -> Unit,
    updates: AppUpdateViewModel,
    topInset: Dp = 0.dp,
    onDetailActiveChange: (Boolean) -> Unit = {},
) {
    var route by rememberSaveable { mutableStateOf<SettingsDetail?>(null) }
    val homeListState = rememberLazyListState()
    val stateHolder = rememberSaveableStateHolder()
    LaunchedEffect(route) { onDetailActiveChange(route != null) }
    BackHandler(enabled = route != null) { route = null }
    AnimatedContent(
        targetState = route,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(emphasizedTween(), initialOffsetX = { it }) + fadeIn(emphasizedTween()))
                    .togetherWith(slideOutHorizontally(expressiveTween(), targetOffsetX = { -it / 4 }) + fadeOut(expressiveTween()))
            } else {
                (slideInHorizontally(emphasizedTween(), initialOffsetX = { -it / 4 }) + fadeIn(emphasizedTween()))
                    .togetherWith(slideOutHorizontally(expressiveTween(), targetOffsetX = { it }) + fadeOut(expressiveTween()))
            }
        },
        contentKey = { it?.name ?: "home" },
        label = "settingsDetail",
    ) { target ->
        stateHolder.SaveableStateProvider(target?.name ?: "home") {
            when (target) {
                SettingsDetail.WALLPAPER -> DesktopWallpaperPage(topInset = topInset, onBack = { route = null })
                SettingsDetail.INTERACTION -> DesktopInteractionPage(topInset = topInset, onBack = { route = null })
                SettingsDetail.RENDER -> RenderPerformancePage(
                    settings = renderSettings,
                    onSettingsChanged = onRenderSettingsChanged,
                    topInset = topInset,
                    onBack = { route = null },
                )
                SettingsDetail.VOICE -> VoicePage(selectedModel = selectedModel, topInset = topInset, onBack = { route = null })
                SettingsDetail.LLM -> LlmSettingsScreen(onBack = { route = null }, topInsetOverride = topInset)
                SettingsDetail.PERSONALIZATION -> PersonalizationPage(topInset = topInset, onBack = { route = null })
                SettingsDetail.ARCHIVE -> ArchivePage(topInset = topInset, onBack = { route = null })
                null -> SettingsHomeList(
                    themeSettings = themeSettings,
                    onThemeSettingsChanged = onThemeSettingsChanged,
                    onOpenDetail = { route = it },
                    topInset = topInset,
                    listState = homeListState,
                    updates = updates,
                )
            }
        }
    }
}

@Composable
private fun LineUiSettingsCard() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    var lineUiEnabled by remember { mutableStateOf(loadLineUiEnabled(appContext)) }
    var lineNavEnabled by remember { mutableStateOf(loadLineNavEnabled(appContext)) }
    var showLineNavWarning by remember { mutableStateOf(false) }
    var userAvatarTick by remember { mutableStateOf(0) }
    val userAvatarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val ok = AvatarManager.importUserAvatar(appContext, uri)
            Toast.makeText(appContext, if (ok) I18n.t("settings_avatar_set_done") else I18n.t("settings_avatar_import_failed"), Toast.LENGTH_SHORT).show()
            userAvatarTick++
        }
    }
    SettingsSectionCard {
        Column(Modifier.padding(vertical = 4.dp)) {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 10.dp, bottom = 6.dp)) {
                Text(I18n.t("settings_chat_ui_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            SettingsSwitchRow(
                title = I18n.t("settings_line_ui"),
                subtitle = I18n.t("settings_line_ui_desc"),
                checked = lineUiEnabled,
                onCheckedChange = {
                    lineUiEnabled = it
                    saveLineUiEnabled(appContext, it)
                },
            )
            SettingsSwitchRow(
                title = I18n.t("settings_line_nav"),
                subtitle = I18n.t("settings_line_nav_desc"),
                checked = lineNavEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        showLineNavWarning = true
                    } else {
                        lineNavEnabled = false
                        saveLineNavEnabled(appContext, false)
                    }
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                UserAvatarPreview(userAvatarTick)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(I18n.t("settings_avatar_title"), fontWeight = FontWeight.SemiBold)
                    Text(
                        I18n.t("settings_avatar_desc"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (remember(userAvatarTick) { AvatarManager.userAvatarFile(appContext) } != null) {
                    TextButton(onClick = {
                        AvatarManager.clearUserAvatar(appContext)
                        userAvatarTick++
                        Toast.makeText(appContext, I18n.t("settings_avatar_cleared"), Toast.LENGTH_SHORT).show()
                    }) { Text(I18n.t("settings_action_clear")) }
                }
                FilledTonalButton(onClick = { userAvatarLauncher.launch("image/*") }) { Text(I18n.t("settings_action_set")) }
            }
        }
    }

    if (showLineNavWarning) {
        AlertDialog(
            onDismissRequest = { showLineNavWarning = false },
            title = { Text(I18n.t("settings_experimental_title")) },
            text = {
                Text(I18n.t("settings_experimental_line_body"))
            },
            confirmButton = {
                TextButton(onClick = {
                    lineNavEnabled = true
                    saveLineNavEnabled(appContext, true)
                    showLineNavWarning = false
                }) { Text(I18n.t("settings_action_enable")) }
            },
            dismissButton = {
                TextButton(onClick = { showLineNavWarning = false }) { Text(I18n.t("cancel")) }
            },
        )
    }
}

@Composable
private fun UserAvatarPreview(tick: Int, size: Dp = 44.dp) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val file = remember(tick) { AvatarManager.userAvatarFile(appContext) }
    val key = remember(tick, file?.lastModified()) {
        if (file != null) "user-avatar:${file.lastModified()}" else "user-avatar:none"
    }
    var bitmap by remember(key) { mutableStateOf(ImageBitmapCache.get(key)) }
    LaunchedEffect(key) {
        if (bitmap != null || ImageBitmapCache.isKnownMissing(key)) return@LaunchedEffect
        val decoded = file?.let {
            withContext(Dispatchers.IO) { SampledImageDecoder.decodeBytes(it.readBytes(), 128) }
        }
        if (decoded == null) ImageBitmapCache.markMissing(key) else ImageBitmapCache.put(key, decoded)
        bitmap = decoded
    }
    Box(
        modifier = Modifier.size(size).clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LlmSettingsEntryCard(onOpen: () -> Unit) {
    val settings = rememberLlmProviders()
    val model = settings.model(settings.defaultModel)
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().appPressScale(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(I18n.t("settings_llm_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    model?.let { I18n.t("settings_llm_configured", it.label) } ?: I18n.t("settings_llm_not_configured"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
private fun ThemeSettingsCard(
    settings: ThemeSettings,
    onSettingsChanged: (ThemeSettings) -> Unit,
) {
    SettingsSectionCard {
        Column(Modifier.padding(vertical = 4.dp)) {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 10.dp, bottom = 6.dp)) {
                Text(I18n.t("settings_theme_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    I18n.t("settings_theme_desc"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            SettingsDropdownRow(
                title = I18n.t("settings_theme_accent"),
                subtitle = null,
                selected = settings.accentColor,
                options = ThemeSettings.ACCENT_OPTIONS.map { accent -> accent to ThemeSettings.accentLabel(accent) },
                onSelected = { accent ->
                    onSettingsChanged(
                        settings.copy(
                            accentColor = accent,
                            dynamicColorEnabled = accent == ThemeSettings.ACCENT_MONET,
                        ),
                    )
                },
            )
            SettingsSwitchRow(
                title = I18n.t("settings_dynamic_color"),
                subtitle = if (settings.dynamicColorEnabled) I18n.t("settings_dynamic_color_on") else I18n.t("settings_dynamic_color_off"),
                checked = settings.dynamicColorEnabled,
                onCheckedChange = { enabled ->
                    onSettingsChanged(settings.copy(dynamicColorEnabled = enabled))
                },
            )
            SettingsDropdownRow(
                title = I18n.t("settings_dark_mode"),
                subtitle = darkModeDescription(settings.darkMode),
                selected = settings.darkMode,
                options = DarkModeSetting.entries.map { mode -> mode to darkModeLabel(mode) },
                onSelected = { mode -> onSettingsChanged(settings.copy(darkMode = mode)) },
            )
            SettingsSwitchRow(
                title = I18n.t("settings_liquid_glass"),
                subtitle = if (settings.liquidGlassEnabled) I18n.t("settings_liquid_glass_on") else I18n.t("settings_liquid_glass_off"),
                checked = settings.liquidGlassEnabled,
                onCheckedChange = { enabled ->
                    onSettingsChanged(settings.copy(liquidGlassEnabled = enabled))
                },
                divider = false,
            )
        }
    }
}

@Composable
private fun RenderSettingsCard(
    settings: RenderSettings,
    onSettingsChanged: (RenderSettings) -> Unit,
) {
    val context = LocalContext.current
    var fpsLimit by remember(settings.fpsLimit) { mutableFloatStateOf(settings.fpsLimit.toFloat()) }
    var renderResolutionIndex by remember(settings.renderResolution) {
        mutableFloatStateOf(settings.renderResolution.ordinal.toFloat())
    }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        persistBackgroundUri(context.applicationContext, uri)
        onSettingsChanged(settings.copy(backgroundUri = uri.toString()))
    }

    SettingsSectionCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(I18n.t("settings_live2d_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    I18n.t("settings_live2d_desc"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(I18n.t("settings_fps_limit"), fontWeight = FontWeight.SemiBold)
                    Text(
                        "${fpsLimit.roundToInt()} FPS",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Slider(
                    value = fpsLimit,
                    onValueChange = { value ->
                        fpsLimit = ((value / 5f).roundToInt().coerceIn(3, 24) * 5).toFloat()
                    },
                    onValueChangeFinished = {
                        val fps = fpsLimit.roundToInt()
                        if (fps != settings.fpsLimit) onSettingsChanged(settings.copy(fpsLimit = fps))
                    },
                    valueRange = 15f..120f,
                    steps = 20,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(I18n.t("settings_render_resolution"), fontWeight = FontWeight.SemiBold)
                    Text(
                        renderResolutionLabel(RenderResolution.entries[renderResolutionIndex.roundToInt()]),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Slider(
                    value = renderResolutionIndex,
                    onValueChange = { value ->
                        renderResolutionIndex = value.roundToInt()
                            .coerceIn(RenderResolution.entries.indices)
                            .toFloat()
                    },
                    onValueChangeFinished = {
                        val resolution = RenderResolution.entries[renderResolutionIndex.roundToInt()]
                        if (resolution != settings.renderResolution) {
                            onSettingsChanged(settings.copy(renderResolution = resolution))
                        }
                    },
                    valueRange = 0f..RenderResolution.entries.lastIndex.toFloat(),
                    steps = RenderResolution.entries.size - 2,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(I18n.t("settings_fps_display"), fontWeight = FontWeight.SemiBold)
                    Text(
                        if (settings.fpsDisplayEnabled) {
                            I18n.t("settings_fps_display_on")
                        } else {
                            I18n.t("settings_fps_display_off")
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(
                    checked = settings.fpsDisplayEnabled,
                    onCheckedChange = { enabled -> onSettingsChanged(settings.copy(fpsDisplayEnabled = enabled)) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(I18n.t("settings_vsync"), fontWeight = FontWeight.SemiBold)
                    Text(
                        if (settings.vsyncEnabled) I18n.t("settings_vsync_on") else I18n.t("settings_vsync_off"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(
                    checked = settings.vsyncEnabled,
                    onCheckedChange = { enabled -> onSettingsChanged(settings.copy(vsyncEnabled = enabled)) },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(I18n.t("settings_gaze"), fontWeight = FontWeight.SemiBold)
                    Text(
                        if (settings.gazeFollowEnabled) {
                            I18n.t("settings_gaze_on")
                        } else {
                            I18n.t("settings_gaze_off")
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(
                    checked = settings.gazeFollowEnabled,
                    onCheckedChange = { enabled -> onSettingsChanged(settings.copy(gazeFollowEnabled = enabled)) },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(I18n.t("settings_bg_label"), fontWeight = FontWeight.SemiBold)
                        Text(
                            if (settings.backgroundUri == null) I18n.t("settings_bg_default") else I18n.t("settings_bg_selected"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            backgroundPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    ) {
                        Text(if (settings.backgroundUri == null) I18n.t("settings_select") else I18n.t("settings_change"))
                    }
                }
                if (settings.backgroundUri != null) {
                    TextButton(onClick = { onSettingsChanged(settings.copy(backgroundUri = null)) }) {
                        Text(I18n.t("settings_clear_bg"))
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperSettingsCard(
    enabled: Boolean,
    backgroundUri: String?,
    mode: com.bangdream.pet.WallpaperMode,
    onModeChanged: (com.bangdream.pet.WallpaperMode) -> Unit,
    onEnabledChanged: (Boolean) -> Unit,
    onBackgroundChanged: (String?) -> Unit,
    onAdjustPosition: () -> Unit,
    showMaster: Boolean = true,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        persistBackgroundUri(appContext, uri)
        onBackgroundChanged(uri.toString())
    }
    val scope = rememberCoroutineScope()
    var wallpaperStatus by remember { mutableStateOf("") }
    LaunchedEffect(appContext, backgroundUri) {
        // 读系统壁纸状态要走 WallpaperManager + 磁盘，不能在组合期同步做
        wallpaperStatus = withContext(Dispatchers.IO) { WallpaperBackup.wallpaperStatus(appContext) }
    }
    var showAllFilesAccessDialog by remember { mutableStateOf(false) }
    val allFilesAccessLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        showAllFilesAccessDialog = false
    }
    val beginWallpaperSetup: () -> Unit = {
        scope.launch {
            if (loadWallpaperBackgroundUri(appContext).isNullOrBlank()) {
                when (val result = withContext(Dispatchers.IO) {
                    WallpaperBackup.captureAndUseAsBackgroundResult(appContext)
                }) {
                    is WallpaperBackup.WallpaperCaptureResult.Success -> onBackgroundChanged(result.uri)
                    WallpaperBackup.WallpaperCaptureResult.NeedReadStoragePermission ->
                        Toast.makeText(appContext, I18n.t("settings_wallpaper_read_permission_denied"), Toast.LENGTH_LONG).show()
                    WallpaperBackup.WallpaperCaptureResult.NeedAllFilesAccess -> showAllFilesAccessDialog = true
                    WallpaperBackup.WallpaperCaptureResult.Failed -> Unit
                }
            }
            openLiveWallpaperPicker(context)
        }
    }
    val readPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginWallpaperSetup()
        else {
            Toast.makeText(appContext, I18n.t("settings_wallpaper_read_permission_denied"), Toast.LENGTH_LONG).show()
            openLiveWallpaperPicker(context)
        }
    }

    SettingsSectionCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(I18n.t("settings_wallpaper_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    I18n.t("settings_wallpaper_desc"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (showMaster) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(I18n.t("settings_wallpaper_enable"), fontWeight = FontWeight.SemiBold)
                    Text(
                        if (enabled) I18n.t("settings_wallpaper_enable_on") else I18n.t("settings_wallpaper_enable_off"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { newEnabled ->
                        onEnabledChanged(newEnabled)
                        if (newEnabled) {
                            if (loadWallpaperBackgroundUri(appContext).isNullOrBlank() &&
                                WallpaperUtils.needsLegacyReadPermission(appContext)
                            ) {
                                readPermissionLauncher.launch(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                            } else beginWallpaperSetup()
                        }
                        else {
                            // 关闭：恢复系统原壁纸，清除桌面模型显示（解码+写壁纸很重，必须离开主线程）
                            scope.launch {
                                val restored = withContext(Dispatchers.IO) {
                                    WallpaperBackup.restoreSystemWallpaper(appContext)
                                }
                                if (!restored) {
                                    Toast.makeText(
                                        appContext,
                                        I18n.t("settings_wallpaper_restore_failed"),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        }
                    },
                )
            }            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(I18n.t("settings_wallpaper_mode"), fontWeight = FontWeight.SemiBold)
                    Text(
                        if (mode == com.bangdream.pet.WallpaperMode.MULTI) I18n.t("settings_wallpaper_mode_multi_desc") else I18n.t("settings_wallpaper_mode_single_desc"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                SingleChoiceSegmentedButtonRow {
                    com.bangdream.pet.WallpaperMode.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = mode == option,
                            onClick = { onModeChanged(option) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = com.bangdream.pet.WallpaperMode.entries.size),
                        ) { Text(wallpaperModeLabel(option)) }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(I18n.t("settings_wallpaper_status"), fontWeight = FontWeight.SemiBold)
                    Text(
                        wallpaperStatus,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        if (mode == com.bangdream.pet.WallpaperMode.MULTI) I18n.t("settings_wallpaper_manage_title") else I18n.t("settings_wallpaper_adjust"),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (mode == com.bangdream.pet.WallpaperMode.MULTI) I18n.t("settings_wallpaper_manage_desc") else I18n.t("settings_wallpaper_adjust_desc"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                FilledTonalButton(onClick = onAdjustPosition) {
                    Text(if (mode == com.bangdream.pet.WallpaperMode.MULTI) I18n.t("settings_wallpaper_manage_btn") else I18n.t("settings_wallpaper_adjust_btn"))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(I18n.t("settings_wallpaper_bg_label"), fontWeight = FontWeight.SemiBold)
                        Text(
                            if (backgroundUri == null) I18n.t("settings_wallpaper_bg_default") else I18n.t("settings_wallpaper_bg_selected"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            backgroundPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    ) {
                        Text(if (backgroundUri == null) I18n.t("settings_select") else I18n.t("settings_change"))
                    }
                }
                if (backgroundUri != null) {
                    TextButton(onClick = { onBackgroundChanged(null) }) {
                        Text(I18n.t("settings_clear_bg"))
                    }
                }
            }
        }
        if (showAllFilesAccessDialog) {
            AllFilesAccessPermissionDialog(
                onDismiss = { showAllFilesAccessDialog = false },
                onGrant = {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                        .setData(Uri.parse("package:${appContext.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { allFilesAccessLauncher.launch(intent) }
                        .onFailure {
                            showAllFilesAccessDialog = false
                            Toast.makeText(
                                appContext,
                                I18n.t("settings_allfiles_goto_failed"),
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                },
            )
        }
    }
}

@Composable
private fun AboutSettingsCard(updates: AppUpdateViewModel) {
    SettingsSectionCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(I18n.t("settings_about"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(I18n.t("settings_about_text"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(I18n.t("update_installed_version", updates.installedVersion), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = updates::checkManually, enabled = !updates.checking) {
                Text(I18n.t(if (updates.checking) "update_checking" else "update_check"))
            }
        }
        SettingsSwitchRow(
            title = I18n.t("update_auto_check"),
            checked = updates.autoCheckEnabled,
            onCheckedChange = updates::setAutomaticCheck,
            divider = false,
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 2.dp),
    )
}

@Composable
internal fun SettingsSectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth().appEntrance(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        content = content,
    )
}

private fun darkModeLabel(mode: DarkModeSetting): String = when (mode) {
    DarkModeSetting.On -> I18n.t("settings_dark_mode_on")
    DarkModeSetting.Off -> I18n.t("settings_dark_mode_off")
    DarkModeSetting.System -> I18n.t("settings_dark_mode_system")
    DarkModeSetting.Amoled -> I18n.t("settings_dark_mode_amoled")
}

private fun darkModeDescription(mode: DarkModeSetting): String = when (mode) {
    DarkModeSetting.On -> I18n.t("settings_dark_mode_on_desc")
    DarkModeSetting.Off -> I18n.t("settings_dark_mode_off_desc")
    DarkModeSetting.System -> I18n.t("settings_dark_mode_system_desc")
    DarkModeSetting.Amoled -> I18n.t("settings_dark_mode_amoled_desc")
}


private fun wallpaperModeLabel(mode: com.bangdream.pet.WallpaperMode): String = when (mode) {
    com.bangdream.pet.WallpaperMode.SINGLE -> I18n.t("settings_wallpaper_mode_single")
    com.bangdream.pet.WallpaperMode.MULTI -> I18n.t("settings_wallpaper_mode_multi")
}

private fun renderResolutionLabel(resolution: RenderResolution): String = when (resolution) {
    RenderResolution.SuperSampling -> I18n.t("settings_render_resolution_x2")
    RenderResolution.PointToPoint -> I18n.t("settings_render_resolution_point_to_point")
    RenderResolution.TwoThirds -> I18n.t("settings_render_resolution_two_thirds")
    RenderResolution.Half -> I18n.t("settings_render_resolution_half")
}

private fun openLiveWallpaperPicker(context: android.content.Context) {
    val component = ComponentName(context, Live2DWallpaperService::class.java)
    val intents = buildList {
        add(
            Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        add(
            Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        add(
            Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
    for (intent in intents) {
        runCatching { context.startActivity(intent) }
            .onSuccess { return }
    }
    Toast.makeText(
        context,
        I18n.t("settings_wallpaper_picker_not_found"),
        Toast.LENGTH_LONG,
    ).show()
}


@Composable
private fun OriginalWallpaperCard(onCaptured: (String?) -> Unit) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    var showAllFilesAccessDialog by remember { mutableStateOf(false) }
    val allFilesAccessLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        showAllFilesAccessDialog = false
    }
    val captureOriginalWallpaper: () -> Unit = {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                WallpaperBackup.captureAndUseAsBackgroundResult(appContext)
            }
            when (result) {
                is WallpaperBackup.WallpaperCaptureResult.Success -> {
                    onCaptured(result.uri)
                    Toast.makeText(
                        appContext,
                        if (result.fromBackup) {
                            I18n.t("settings_original_wallpaper_reused_backup")
                        } else {
                            I18n.t("settings_original_wallpaper_captured")
                        },
                        Toast.LENGTH_LONG,
                    ).show()
                }
                WallpaperBackup.WallpaperCaptureResult.NeedReadStoragePermission ->
                    Toast.makeText(appContext, I18n.t("settings_wallpaper_read_permission_denied"), Toast.LENGTH_LONG).show()
                WallpaperBackup.WallpaperCaptureResult.NeedAllFilesAccess ->
                    showAllFilesAccessDialog = true
                WallpaperBackup.WallpaperCaptureResult.Failed -> {
                    val info = WallpaperManager.getInstance(appContext).wallpaperInfo
                    Toast.makeText(
                        appContext,
                        if (info != null) {
                            I18n.t("settings_wallpaper_live_detected", info.component.flattenToShortString())
                        } else {
                            I18n.t("settings_original_wallpaper_unreadable")
                        },
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }
    val readPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) captureOriginalWallpaper()
        else Toast.makeText(appContext, I18n.t("settings_wallpaper_read_permission_denied"), Toast.LENGTH_LONG).show()
    }
    SettingsSectionCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(I18n.t("settings_original_wallpaper_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                I18n.t("settings_original_wallpaper_desc"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (WallpaperUtils.needsLegacyReadPermission(appContext)) {
                Text(
                    I18n.t("settings_wallpaper_read_permission_explain"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = {
                        if (WallpaperUtils.needsLegacyReadPermission(appContext)) {
                            readPermissionLauncher.launch(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                        } else captureOriginalWallpaper()
                    },
                ) {
                    Text(I18n.t("settings_original_wallpaper_capture_btn"))
                }
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                WallpaperBackup.restoreSystemWallpaper(appContext)
                            }
                            Toast.makeText(appContext, if (ok) I18n.t("settings_original_wallpaper_restored") else I18n.t("settings_original_wallpaper_no_backup"), Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text(I18n.t("settings_original_wallpaper_restore_btn"))
                }
            }
            if (showAllFilesAccessDialog) {
                AllFilesAccessPermissionDialog(
                    onDismiss = { showAllFilesAccessDialog = false },
                    onGrant = {
                        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                            .setData(Uri.parse("package:${appContext.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { allFilesAccessLauncher.launch(intent) }
                            .onFailure {
                                showAllFilesAccessDialog = false
                                Toast.makeText(
                                    appContext,
                                    I18n.t("settings_allfiles_goto_failed"),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                    },
                )
            }
        }
    }
}

@Composable
private fun AllFilesAccessPermissionDialog(onDismiss: () -> Unit, onGrant: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t("settings_allfiles_title")) },
        text = {
            Text(
                I18n.t("settings_allfiles_dialog_text"),
            )
        },
        confirmButton = {
            TextButton(onClick = onGrant) { Text(I18n.t("settings_allfiles_grant_btn")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(I18n.t("cancel")) }
        },
    )
}

@Composable
private fun InteractionSettingsCard() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    var touchEnabled by remember { mutableStateOf(loadTouchAnimationEnabled(appContext)) }
    var touchChoices by remember { mutableStateOf(loadTouchAnimations(appContext)) }
    var swipeEnabled by remember { mutableStateOf(loadSwipeAnimationEnabled(appContext)) }
    var idleEnabled by remember { mutableStateOf(loadIdleAnimationEnabled(appContext)) }
    var idleChoices by remember { mutableStateOf(loadIdleAnimations(appContext)) }
    var idleInterval by remember { mutableStateOf(loadIdleIntervalMs(appContext).toFloat()) }
    var bubbleDurationSeconds by remember { mutableStateOf(loadBubbleDurationSeconds(appContext)) }

    SettingsSectionCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(I18n.t("settings_interaction_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("settings_touch_animation"), fontWeight = FontWeight.SemiBold)
                    Text(I18n.t("settings_touch_animation_desc"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = touchEnabled, onCheckedChange = { touchEnabled = it; saveTouchAnimationEnabled(appContext, it) })
            }
            AnimationMultiSelect(
                choices = touchChoices,
                enabled = touchEnabled,
                onToggle = { name ->
                    touchChoices = if (name in touchChoices) touchChoices - name else touchChoices + name
                    saveTouchAnimations(appContext, touchChoices)
                },
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("settings_swipe_animation"), fontWeight = FontWeight.SemiBold)
                    Text(I18n.t("settings_swipe_animation_desc"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = swipeEnabled, onCheckedChange = { swipeEnabled = it; saveSwipeAnimationEnabled(appContext, it) })
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("settings_idle_animation"), fontWeight = FontWeight.SemiBold)
                    Text(I18n.t("settings_idle_animation_desc"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = idleEnabled, onCheckedChange = { idleEnabled = it; saveIdleAnimationEnabled(appContext, it) })
            }
            AnimationMultiSelect(
                choices = idleChoices,
                enabled = idleEnabled,
                onToggle = { name ->
                    idleChoices = if (name in idleChoices) idleChoices - name else idleChoices + name
                    saveIdleAnimations(appContext, idleChoices)
                },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(I18n.t("settings_idle_interval_sec", (idleInterval / 1000).toInt()), modifier = Modifier.width(110.dp), style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = idleInterval,
                    onValueChange = { idleInterval = it },
                    onValueChangeFinished = { saveIdleIntervalMs(appContext, idleInterval.toLong()) },
                    valueRange = 3000f..60000f,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("settings_action_voice"), fontWeight = FontWeight.SemiBold)
                    Text(I18n.t("settings_action_voice_desc"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                var actionVoiceEnabled by remember { mutableStateOf(loadDesktopVoiceEnabled(appContext)) }
                Switch(checked = actionVoiceEnabled, onCheckedChange = { actionVoiceEnabled = it; saveDesktopVoiceEnabled(appContext, it) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("settings_lip_sync"), fontWeight = FontWeight.SemiBold)
                    Text(I18n.t("settings_lip_sync_desc"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                var lipSyncEnabled by remember { mutableStateOf(loadDesktopLipSyncEnabled(appContext)) }
                Switch(checked = lipSyncEnabled, onCheckedChange = { lipSyncEnabled = it; saveDesktopLipSyncEnabled(appContext, it) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("settings_bubble"), fontWeight = FontWeight.SemiBold)
                    Text(I18n.t("settings_bubble_desc"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                var bubbleEnabled by remember { mutableStateOf(loadBubbleEnabled(appContext)) }
                Switch(checked = bubbleEnabled, onCheckedChange = { bubbleEnabled = it; saveBubbleEnabled(appContext, it) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(I18n.t("settings_bubble_duration_sec", bubbleDurationSeconds), modifier = Modifier.width(130.dp), style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = bubbleDurationSeconds.toFloat(),
                    onValueChange = { bubbleDurationSeconds = it.toInt() },
                    onValueChangeFinished = { saveBubbleDurationSeconds(appContext, bubbleDurationSeconds) },
                    valueRange = 1f..30f,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                I18n.t("settings_interaction_hint"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun AnimationMultiSelect(
    choices: Set<String>,
    enabled: Boolean,
    onToggle: (String) -> Unit,
) {
    val labels = mapOf(
        "smile" to I18n.t("settings_anim_smile"), "kandou" to I18n.t("settings_anim_kandou"), "kime" to I18n.t("settings_anim_kime"), "sad" to I18n.t("settings_anim_sad"),
        "cry" to I18n.t("settings_anim_cry"), "serious" to I18n.t("settings_anim_serious"), "thinking" to I18n.t("settings_anim_thinking"), "surprised" to I18n.t("settings_anim_surprised"),
        "angry" to I18n.t("settings_anim_angry"), "shame" to I18n.t("settings_anim_shame"), "sing" to I18n.t("settings_anim_sing"), "nf" to "NF",
        "nnf" to "NNF", "bye" to I18n.t("settings_anim_bye"),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ANIMATION_CHOICES.chunked(7).forEach { chunk ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                chunk.forEach { name ->
                    val selected = name in choices
                    androidx.compose.material3.FilterChip(
                        selected = selected,
                        onClick = { onToggle(name) },
                        enabled = enabled,
                        label = { Text(labels[name] ?: name, style = MaterialTheme.typography.bodySmall) },
                    )
                }
            }
        }
    }
}


@Composable
private fun VoiceSettingsCard() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    var settings by remember { mutableStateOf(VoiceSettings.load(appContext)) }
    var apiKeyVisible by remember { mutableStateOf(false) }
    var providerMenuExpanded by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var replyVoiceEnabled by remember { mutableStateOf(loadReplyVoiceEnabled(appContext)) }

    SettingsSectionCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(I18n.t("settings_voice_tts_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("settings_voice_provider"), fontWeight = FontWeight.SemiBold)
                    Text(if (settings.provider == VOICE_PROVIDER_MIMO) I18n.t("settings_voice_provider_mimo_preset") else I18n.t("settings_voice_provider_custom"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    TextButton(onClick = { providerMenuExpanded = true }) {
                        Text(if (settings.provider == VOICE_PROVIDER_MIMO) "mimo" else I18n.t("settings_voice_custom_label"))
                    }
                    DropdownMenu(expanded = providerMenuExpanded, onDismissRequest = { providerMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text(I18n.t("settings_voice_provider_mimo_preset")) }, onClick = {
                            settings = settings.copy(
                                provider = VOICE_PROVIDER_MIMO,
                                baseUrl = "https://api.xiaomimimo.com/v1",
                                model = "mimo-v2.5-tts-voiceclone",
                            )
                            saved = false
                            providerMenuExpanded = false
                        })
                        DropdownMenuItem(text = { Text(I18n.t("settings_voice_provider_custom")) }, onClick = {
                            settings = settings.copy(provider = VOICE_PROVIDER_CUSTOM)
                            saved = false
                            providerMenuExpanded = false
                        })
                    }
                }
            }
            OutlinedTextField(
                value = settings.model,
                onValueChange = { settings = settings.copy(model = it); saved = false },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (settings.provider == VOICE_PROVIDER_MIMO) I18n.t("settings_voice_mimo_model") else I18n.t("settings_voice_model")) },
                supportingText = { Text(if (settings.provider == VOICE_PROVIDER_MIMO) I18n.t("settings_voice_mimo_model_hint") else I18n.t("settings_voice_model_hint")) },
                singleLine = true,
            )
            OutlinedTextField(
                value = settings.apiKey,
                onValueChange = { settings = settings.copy(apiKey = it); saved = false },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(I18n.t("settings_voice_api_key")) },
                visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { apiKeyVisible = !apiKeyVisible }) {
                        Icon(if (apiKeyVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = null)
                    }
                },
                singleLine = true,
            )
            if (settings.provider == VOICE_PROVIDER_CUSTOM) {
                OutlinedTextField(
                    value = settings.baseUrl,
                    onValueChange = { settings = settings.copy(baseUrl = it); saved = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(I18n.t("settings_voice_base_url")) },
                    singleLine = true,
                )
            }
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = settings.apiKey.isNotBlank() && settings.model.isNotBlank() && settings.baseUrl.isNotBlank(),
                onClick = {
                    settings.normalized().save(appContext)
                    saved = true
                    Toast.makeText(appContext, I18n.t("settings_voice_saved"), Toast.LENGTH_SHORT).show()
                },
            ) { Text(if (saved) I18n.t("settings_saved") else I18n.t("settings_action_save")) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(I18n.t("settings_reply_voice"), fontWeight = FontWeight.SemiBold)
                    Text(I18n.t("settings_reply_voice_desc"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Switch(
                    checked = replyVoiceEnabled,
                    onCheckedChange = { enabled ->
                        replyVoiceEnabled = enabled
                        saveReplyVoiceEnabled(appContext, enabled)
                    },
                )
            }
            Text(
                I18n.t("settings_voice_docs_hint"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun VoiceSamplesCard(selectedModel: ModelChoice?) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    var samples by remember { mutableStateOf(emptyList<com.bangdream.pet.voice.VoiceSampleInfo>()) }
    var refreshTick by remember { mutableStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null && selectedModel != null) {
            val ok = VoiceSamples.importSample(appContext, selectedModel.characterId, uri)
            Toast.makeText(appContext, if (ok) I18n.t("settings_voice_sample_imported") else I18n.t("settings_voice_sample_import_failed"), Toast.LENGTH_SHORT).show()
            refreshTick++
        }
    }
    LaunchedEffect(selectedModel?.characterId, refreshTick) {
        if (selectedModel != null) {
            samples = withContext(Dispatchers.IO) {
                VoiceSamples.listSamples(appContext, selectedModel.characterId)
            }
        }
    }

    SettingsSectionCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                selectedModel?.let { I18n.t("settings_voice_samples_title_char", it.characterName) } ?: I18n.t("settings_voice_samples_title"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (selectedModel == null) {
                Text(I18n.t("settings_voice_select_model_first"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (samples.isEmpty()) {
                Text(I18n.t("settings_voice_samples_empty"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                samples.forEach { sample ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(sample.name, fontWeight = if (sample.active) FontWeight.Bold else FontWeight.Normal)
                            Text(
                                if (sample.active) I18n.t("settings_voice_current_voice") else I18n.t("settings_voice_sample_inactive"),
                                color = if (sample.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (!sample.active) {
                            TextButton(onClick = {
                                VoiceSamples.setActiveSample(appContext, selectedModel.characterId, sample.file.name)
                                refreshTick++
                            }) { Text(I18n.t("settings_select")) }
                        }
                        TextButton(onClick = {
                            VoiceSamples.deleteSample(appContext, selectedModel.characterId, sample.file.name)
                            refreshTick++
                        }) { Text(I18n.t("settings_action_delete")) }
                    }
                }
            }
            FilledTonalButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedModel != null,
                onClick = { launcher.launch("audio/*") },
            ) { Text(I18n.t("settings_voice_import_sample")) }
            Text(
                I18n.t("settings_voice_samples_hint"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuiltinVoiceCard(selectedModel: ModelChoice?) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    var language by remember { mutableStateOf(loadBuiltinVoiceLanguage(appContext)) }

    SettingsSectionCard {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(I18n.t("settings_builtin_voice_title"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                BuiltinVoiceLanguage.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = language == option,
                        onClick = {
                            language = option
                            saveBuiltinVoiceLanguage(appContext, option)
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = BuiltinVoiceLanguage.entries.size),
                    ) { Text(option.label) }
                }
            }
            Text(
                selectedModel?.let {
                    I18n.t(
                        "settings_builtin_voice_summary",
                        it.characterName,
                        I18n.t(if (language == BuiltinVoiceLanguage.JA) "settings_lang_ja" else "settings_lang_zh"),
                        BuiltinVoiceManager.loadLines(appContext, it.characterId, language).size,
                    )
                } ?: I18n.t("settings_select_character"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                I18n.t("settings_builtin_voice_hint"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}


// ==================== 设置页重排：路由 / 行组件 / 详情子页 ====================

private enum class SettingsDetail { WALLPAPER, INTERACTION, RENDER, VOICE, LLM, PERSONALIZATION, ARCHIVE }

@Composable
private fun SettingsHomeList(
    themeSettings: ThemeSettings,
    onThemeSettingsChanged: (ThemeSettings) -> Unit,
    onOpenDetail: (SettingsDetail) -> Unit,
    topInset: Dp,
    listState: LazyListState,
    updates: AppUpdateViewModel,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, top = topInset + 4.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "section_appearance") { SettingsSectionHeader(I18n.t("settings_section_appearance")) }
        item(key = "theme") { ThemeSettingsCard(settings = themeSettings, onSettingsChanged = onThemeSettingsChanged) }
        item(key = "language") { AppLanguageCard() }
        item(key = "section_chat_ai") { SettingsSectionHeader(I18n.t("settings_section_chat_ai")) }
        item(key = "llm") { LlmSettingsEntryCard(onOpen = { onOpenDetail(SettingsDetail.LLM) }) }
        item(key = "archive") {
            SettingsSectionCard {
                SettingsRowBase(
                    title = I18n.t("chat_archive_title"),
                    subtitle = I18n.t("chat_archive_desc"),
                    onClick = { onOpenDetail(SettingsDetail.ARCHIVE) },
                    divider = false,
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                )
            }
        }
        item(key = "personalization") {
            SettingsSectionCard {
                SettingsRowBase(
                    title = I18n.t("settings_personalization_title"),
                    subtitle = I18n.t("settings_personalization_desc"),
                    onClick = { onOpenDetail(SettingsDetail.PERSONALIZATION) },
                    divider = false,
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null) },
                )
            }
        }
        item(key = "section_desktop") { SettingsSectionHeader(I18n.t("settings_section_desktop")) }
        item(key = "desktop") {
            DesktopHomeCard(
                onOpenWallpaper = { onOpenDetail(SettingsDetail.WALLPAPER) },
                onOpenInteraction = { onOpenDetail(SettingsDetail.INTERACTION) },
                onOpenRender = { onOpenDetail(SettingsDetail.RENDER) },
            )
        }
        item(key = "section_voice") { SettingsSectionHeader(I18n.t("settings_section_voice")) }
        item(key = "voice") { VoiceHomeCard(onOpenVoice = { onOpenDetail(SettingsDetail.VOICE) }) }
        item(key = "info") { AboutSettingsCard(updates) }
    }
}

@Composable
private fun AppLanguageCard() {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(I18n.currentLanguage(context)) }
    val options = listOf("zh" to "简体中文", "ja" to "日本語", "en" to "English")
    SettingsSectionCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(I18n.t("settings_app_language"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, (language, label) ->
                    SegmentedButton(
                        selected = selected == language,
                        onClick = {
                            if (selected != language) {
                                selected = language
                                I18n.setLanguage(context.applicationContext, language)
                                recreateHostActivity(context)
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                        label = { Text(label, maxLines = 1) },
                    )
                }
            }
        }
    }
}

private fun recreateHostActivity(context: Context) {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is Activity) {
            current.recreate()
            return
        }
        current = current.baseContext
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
}

@Composable
private fun SettingsRowBase(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    divider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
        if (divider) SettingsDivider()
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    divider: Boolean = true,
    enabled: Boolean = true,
) {
    SettingsRowBase(
        title = title,
        subtitle = subtitle,
        onClick = null,
        divider = divider,
        trailing = { Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled) },
    )
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    divider: Boolean = true,
) {
    SettingsRowBase(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        divider = divider,
        trailing = {
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

@Composable
private fun <T> SettingsDropdownRow(
    title: String,
    subtitle: String? = null,
    selected: T,
    options: List<Pair<T, String>>,
    onSelected: (T) -> Unit,
    divider: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selected }?.second
    Column {
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (selectedLabel != null) {
                    Spacer(Modifier.width(12.dp))
                    Text(selectedLabel, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                }
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                options.forEach { (value, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onSelected(value)
                            expanded = false
                        },
                    )
                }
            }
        }
        if (divider) SettingsDivider()
    }
}

@Composable
private fun DesktopHomeCard(
    onOpenWallpaper: () -> Unit,
    onOpenInteraction: () -> Unit,
    onOpenRender: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    var wallpaperEnabled by remember { mutableStateOf(isWallpaperEnabled(appContext)) }
    var overlayAllowed by remember { mutableStateOf(Settings.canDrawOverlays(appContext)) }
    var showAllFilesAccessDialog by remember { mutableStateOf(false) }
    val allFilesAccessLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        showAllFilesAccessDialog = false
    }
    val beginWallpaperSetup: () -> Unit = {
        scope.launch {
            if (loadWallpaperBackgroundUri(appContext).isNullOrBlank()) {
                when (val result = withContext(Dispatchers.IO) {
                    WallpaperBackup.captureAndUseAsBackgroundResult(appContext)
                }) {
                    is WallpaperBackup.WallpaperCaptureResult.Success ->
                        saveWallpaperBackgroundUri(appContext, result.uri)
                    WallpaperBackup.WallpaperCaptureResult.NeedReadStoragePermission ->
                        Toast.makeText(appContext, I18n.t("settings_wallpaper_read_permission_denied"), Toast.LENGTH_LONG).show()
                    WallpaperBackup.WallpaperCaptureResult.NeedAllFilesAccess -> showAllFilesAccessDialog = true
                    WallpaperBackup.WallpaperCaptureResult.Failed -> Unit
                }
            }
            openLiveWallpaperPicker(context)
        }
    }
    val readPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginWallpaperSetup()
        else {
            Toast.makeText(appContext, I18n.t("settings_wallpaper_read_permission_denied"), Toast.LENGTH_LONG).show()
            openLiveWallpaperPicker(context)
        }
    }
    val overlayPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        overlayAllowed = Settings.canDrawOverlays(appContext)
    }
    SettingsSectionCard {
        Column(Modifier.padding(vertical = 4.dp)) {
            SettingsSwitchRow(
                title = I18n.t("settings_wallpaper_enable"),
                subtitle = if (wallpaperEnabled) I18n.t("settings_wallpaper_enable_on") else I18n.t("settings_wallpaper_enable_off"),
                checked = wallpaperEnabled,
                onCheckedChange = { newEnabled ->
                    wallpaperEnabled = newEnabled
                    setWallpaperEnabled(appContext, newEnabled)
                    if (newEnabled) {
                        if (loadWallpaperBackgroundUri(appContext).isNullOrBlank() &&
                            WallpaperUtils.needsLegacyReadPermission(appContext)
                        ) {
                            readPermissionLauncher.launch(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                        } else beginWallpaperSetup()
                    } else {
                        scope.launch {
                            val restored = withContext(Dispatchers.IO) {
                                WallpaperBackup.restoreSystemWallpaper(appContext)
                            }
                            if (!restored) {
                                Toast.makeText(
                                    appContext,
                                    I18n.t("settings_wallpaper_restore_failed"),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                },
            )
            SettingsNavRow(
                title = I18n.t("settings_desktop_wallpaper_entry"),
                subtitle = I18n.t("settings_desktop_wallpaper_entry_desc"),
                onClick = onOpenWallpaper,
            )
            SettingsNavRow(
                title = I18n.t("settings_desktop_interaction_entry"),
                subtitle = I18n.t("settings_desktop_interaction_entry_desc"),
                onClick = onOpenInteraction,
            )
            SettingsNavRow(
                title = I18n.t("settings_desktop_render_entry"),
                subtitle = I18n.t("settings_desktop_render_entry_desc"),
                onClick = onOpenRender,
            )
            SettingsNavRow(
                title = I18n.t("settings_overlay_permission_title"),
                subtitle = I18n.t(
                    if (overlayAllowed) "settings_overlay_permission_granted" else "settings_overlay_permission_not_granted",
                ),
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${appContext.packageName}"),
                    )
                    runCatching { overlayPermissionLauncher.launch(intent) }
                        .recoverCatching {
                            overlayPermissionLauncher.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                        }
                        .onFailure {
                            Toast.makeText(appContext, I18n.t("settings_overlay_permission_open_failed"), Toast.LENGTH_LONG).show()
                        }
                },
                divider = false,
            )
        }
    }
    if (showAllFilesAccessDialog) {
        AllFilesAccessPermissionDialog(
            onDismiss = { showAllFilesAccessDialog = false },
            onGrant = {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    .setData(Uri.parse("package:${appContext.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { allFilesAccessLauncher.launch(intent) }
                    .onFailure {
                        showAllFilesAccessDialog = false
                        Toast.makeText(
                            appContext,
                            I18n.t("settings_allfiles_goto_failed"),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
            },
        )
    }
}

@Composable
private fun VoiceHomeCard(onOpenVoice: () -> Unit) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val voice = remember { VoiceSettings.load(appContext) }
    SettingsSectionCard {
        Column(Modifier.padding(vertical = 4.dp)) {
            SettingsNavRow(
                title = I18n.t("settings_voice_entry"),
                subtitle = if (voice.provider == VOICE_PROVIDER_MIMO) {
                    I18n.t("settings_voice_provider_mimo_preset")
                } else {
                    I18n.t("settings_voice_provider_custom")
                },
                onClick = onOpenVoice,
                divider = false,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsDetailPage(
    title: String,
    topInset: Dp,
    onBack: () -> Unit,
    subtitle: String? = null,
    content: LazyListScope.() -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val hazeState = rememberLiquidGlassState()
    val glassEnabled = remember(appContext) {
        ThemeSettings.load(appContext).liquidGlassEnabled && VisualGuard.supportsLiquidGlass(appContext)
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().appHazeSource(hazeState),
            contentPadding = PaddingValues(start = 16.dp, top = topInset + 72.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        CenterAlignedTopAppBar(
            modifier = Modifier.align(Alignment.TopCenter).appLiquidGlass(hazeState, enabled = glassEnabled),
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = I18n.t("back"))
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun ArchivePage(topInset: Dp, onBack: () -> Unit) {
    val context = LocalContext.current
    val history = remember { ChatHistoryRepository(context) }
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<ChatConversationSummary>?>(null) }
    var names by remember { mutableStateOf(emptyMap<String, String>()) }
    var restoring by remember { mutableStateOf(false) }
    LaunchedEffect(history) {
        names = withContext(Dispatchers.IO) {
            runCatching { DataRepository(context).load().characters.mapValues { it.value.display } }.getOrDefault(emptyMap())
        }
        entries = withContext(Dispatchers.IO) { history.archivedConversations() }
    }
    SettingsDetailPage(title = I18n.t("chat_archive_title"), topInset = topInset, onBack = onBack) {
        if (entries == null) item { CircularProgressIndicator() }
        else if (entries.isNullOrEmpty()) item { Text(I18n.t("chat_archive_empty")) }
        items(entries.orEmpty(), key = { it.characterId + "/" + it.id }) { item ->
            SettingsSectionCard {
                SettingsRowBase(
                    title = item.title.ifBlank { I18n.t("chat_untitled_conversation") },
                    subtitle = (names[item.characterId] ?: item.characterId) + " · " +
                        I18n.t("chat_stats_messages", item.messageCount),
                    divider = false,
                    trailing = {
                        TextButton(enabled = !restoring, onClick = {
                            restoring = true
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching { history.setArchived(item.characterId, item.id, false) }.isSuccess
                                }
                                if (ok) entries = entries.orEmpty() - item
                                restoring = false
                                Toast.makeText(context, I18n.t(if (ok) "chat_restored" else "chat_restore_failed"),
                                    Toast.LENGTH_SHORT).show()
                            }
                        }) { Text(I18n.t("chat_restore")) }
                    },
                )
            }
        }
    }
}

@Composable
private fun PersonalizationPage(topInset: Dp, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    var display by remember { mutableStateOf(ChatDisplayPreferences.load(context)) }
    fun update(value: ChatDisplayPreferences) {
        display = value
        value.save(context)
    }
    SettingsDetailPage(title = I18n.t("settings_personalization_title"), subtitle = I18n.t("settings_personalization_desc"), topInset = topInset, onBack = onBack) {
        item(key = "line_ui") { LineUiSettingsCard() }
        item(key = "line_appearance") { LineAppearanceSettingsCard(display, ::update) }
        item(key = "multi_part_replies") {
            SettingsSectionCard {
                Column {
                    SettingsSwitchRow(
                        title = I18n.t("settings_multi_part_replies"),
                        subtitle = I18n.t("settings_multi_part_replies_desc"),
                        checked = display.multiPartReplies,
                        onCheckedChange = { update(display.copy(multiPartReplies = it)) },
                        divider = display.multiPartReplies,
                    )
                    if (display.multiPartReplies) {
                        var intervalDraft by remember(display.multiPartIntervalMs) { mutableStateOf(display.multiPartIntervalMs.toString()) }
                        val parsedInterval = intervalDraft.toIntOrNull()
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(I18n.t("settings_multi_part_interval_desc"), style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = display.multiPartIntervalMs.toFloat(),
                                onValueChange = { update(display.copy(multiPartIntervalMs = it.roundToInt())) },
                                valueRange = 0f..10000f,
                            )
                            OutlinedTextField(
                                value = intervalDraft,
                                onValueChange = { value ->
                                    if (value.length <= 5 && value.all(Char::isDigit)) {
                                        intervalDraft = value
                                        value.toIntOrNull()?.takeIf { it in 0..10000 }?.let { update(display.copy(multiPartIntervalMs = it)) }
                                    }
                                },
                                label = { Text(I18n.t("settings_multi_part_interval")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                isError = parsedInterval == null || parsedInterval !in 0..10000,
                                supportingText = { Text(I18n.t("settings_multi_part_interval_range")) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
        item(key = "chat_display") {
            SettingsSectionCard {
                Column(Modifier.padding(vertical = 4.dp)) {
                    Text(
                        I18n.t("settings_chat_display"),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    SettingsSwitchRow(
                        title = I18n.t("settings_show_message_time"),
                        checked = display.showMessageTime,
                        onCheckedChange = { update(display.copy(showMessageTime = it)) },
                    )
                    SettingsSwitchRow(
                        title = I18n.t("settings_show_month_day"),
                        subtitle = I18n.t(if (display.showMessageTime) "settings_show_month_day_desc" else "settings_show_month_day_disabled"),
                        checked = display.showMonthDay,
                        onCheckedChange = { update(display.copy(showMonthDay = it)) },
                        enabled = display.showMessageTime,
                    )
                    SettingsSwitchRow(
                        title = I18n.t("settings_show_read_aloud"),
                        checked = display.showReadAloud,
                        onCheckedChange = { update(display.copy(showReadAloud = it)) },
                    )
                    SettingsSwitchRow(
                        title = I18n.t("settings_show_retry_icon"),
                        subtitle = I18n.t("settings_show_retry_desc"),
                        checked = display.showRetryIcon,
                        onCheckedChange = { update(display.copy(showRetryIcon = it)) },
                    )
                    SettingsSwitchRow(
                        title = I18n.t("settings_continue_generation"),
                        subtitle = I18n.t("settings_continue_generation_desc"),
                        checked = display.showContinueGeneration,
                        onCheckedChange = { update(display.copy(showContinueGeneration = it)) },
                        enabled = !display.multiPartReplies,
                    )
                    SettingsSwitchRow(
                        title = I18n.t("settings_sse_block_output"),
                        subtitle = I18n.t("settings_sse_block_output_desc"),
                        checked = display.sseBlockOutput,
                        onCheckedChange = { update(display.copy(sseBlockOutput = it)) },
                    )
                    SettingsSwitchRow(
                        title = I18n.t("settings_show_context_usage"),
                        subtitle = I18n.t("settings_show_context_usage_desc"),
                        checked = display.showContextUsage,
                        onCheckedChange = { update(display.copy(showContextUsage = it)) },
                    )
                    SettingsSwitchRow(
                        title = I18n.t("settings_show_model_time_control"),
                        subtitle = I18n.t("settings_show_model_time_control_desc"),
                        checked = display.showModelTimeControl,
                        onCheckedChange = { update(display.copy(showModelTimeControl = it)) },
                        divider = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun LineAppearanceSettingsCard(
    display: ChatDisplayPreferences,
    onChange: (ChatDisplayPreferences) -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            runCatching { LineBackgroundImageStore.import(context, uri) }
                .onSuccess { path ->
                    val oldPath = display.lineBackgroundImagePath
                    onChange(display.copy(lineBackgroundImagePath = path))
                    LineBackgroundImageStore.deleteOwned(context, oldPath)
                }
                .onFailure {
                    Toast.makeText(context, I18n.t("settings_line_image_error"), Toast.LENGTH_LONG).show()
                }
        }
    }
    SettingsSectionCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(I18n.t("settings_line_appearance"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(I18n.t("settings_line_appearance_desc"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            LineColorSetting(I18n.t("settings_line_own_bubble_color"), display.lineOwnBubbleColor) {
                onChange(display.copy(lineOwnBubbleColor = it))
            }
            LineColorSetting(I18n.t("settings_line_other_bubble_color"), display.lineOtherBubbleColor) {
                onChange(display.copy(lineOtherBubbleColor = it))
            }
            LineColorSetting(I18n.t("settings_line_background_color"), display.lineBackgroundColor) {
                onChange(display.copy(lineBackgroundColor = it))
            }
            Text(I18n.t("settings_line_color_format"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Text(I18n.t("settings_line_background_image"), fontWeight = FontWeight.SemiBold)
            Text(I18n.t("settings_line_background_image_desc"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (!display.lineBackgroundImagePath.isNullOrBlank()) {
                Box(
                    Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp))
                        .background(Color(display.lineBackgroundColor)),
                ) {
                    LineChatBackground(display.lineBackgroundImagePath, Modifier.fillMaxSize())
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text(I18n.t("settings_line_choose_image")) }
                if (!display.lineBackgroundImagePath.isNullOrBlank()) {
                    TextButton(onClick = {
                        val oldPath = display.lineBackgroundImagePath
                        onChange(display.copy(lineBackgroundImagePath = null))
                        LineBackgroundImageStore.deleteOwned(context, oldPath)
                    }) { Text(I18n.t("settings_line_use_color")) }
                }
            }
            TextButton(onClick = {
                val oldPath = display.lineBackgroundImagePath
                onChange(display.copy(
                    lineOwnBubbleColor = ChatDisplayPreferences.DEFAULT_LINE_OWN_BUBBLE_COLOR,
                    lineOtherBubbleColor = ChatDisplayPreferences.DEFAULT_LINE_OTHER_BUBBLE_COLOR,
                    lineBackgroundColor = ChatDisplayPreferences.DEFAULT_LINE_BACKGROUND_COLOR,
                    lineBackgroundImagePath = null,
                ))
                LineBackgroundImageStore.deleteOwned(context, oldPath)
            }) { Text(I18n.t("settings_line_reset_colors")) }
        }
    }
}

@Composable
private fun LineColorSetting(label: String, value: Int, onChange: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf("#%06X".format(value and 0xFFFFFF)) }
    val valid = Regex("^#?[0-9a-fA-F]{6}$").matches(text)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.material3.Surface(
            modifier = Modifier.size(30.dp),
            shape = CircleShape,
            color = Color(value),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {}
        OutlinedTextField(
            value = text,
            onValueChange = { input ->
                if (input.length <= 7) {
                    text = input
                    if (Regex("^#?[0-9a-fA-F]{6}$").matches(input)) {
                        onChange((0xFF000000L or input.removePrefix("#").toLong(16)).toInt())
                    }
                }
            },
            label = { Text(label) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            isError = text.isNotBlank() && !valid,
        )
    }
}

@Composable
private fun DesktopWallpaperPage(topInset: Dp, onBack: () -> Unit) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    var wallpaperEnabled by remember { mutableStateOf(isWallpaperEnabled(appContext)) }
    var wallpaperBackgroundUri by remember { mutableStateOf(loadWallpaperBackgroundUri(appContext)) }
    var wallpaperMode by remember { mutableStateOf(loadWallpaperMode(appContext)) }
    SettingsDetailPage(
        title = I18n.t("settings_desktop_wallpaper_entry"),
        subtitle = I18n.t("settings_desktop_wallpaper_entry_desc"),
        topInset = topInset,
        onBack = onBack,
    ) {
        item(key = "wallpaper") {
            WallpaperSettingsCard(
                enabled = wallpaperEnabled,
                backgroundUri = wallpaperBackgroundUri,
                mode = wallpaperMode,
                onModeChanged = { mode ->
                    wallpaperMode = mode
                    saveWallpaperMode(appContext, mode)
                },
                onEnabledChanged = { wallpaperEnabled = it },
                onBackgroundChanged = { uri ->
                    wallpaperBackgroundUri = uri
                    saveWallpaperBackgroundUri(appContext, uri)
                },
                onAdjustPosition = {
                    if (wallpaperMode == com.bangdream.pet.WallpaperMode.MULTI) {
                        context.startActivity(Intent(context, com.bangdream.pet.MultiWallpaperManageActivity::class.java))
                    } else {
                        context.startActivity(Intent(context, com.bangdream.pet.WallpaperAdjustActivity::class.java))
                    }
                },
                showMaster = false,
            )
        }
        item(key = "original_wallpaper") {
            OriginalWallpaperCard(
                onCaptured = { uri ->
                    wallpaperBackgroundUri = uri
                    saveWallpaperBackgroundUri(appContext, uri)
                },
            )
        }
    }
}

@Composable
private fun DesktopInteractionPage(topInset: Dp, onBack: () -> Unit) {
    SettingsDetailPage(
        title = I18n.t("settings_desktop_interaction_entry"),
        subtitle = I18n.t("settings_desktop_interaction_entry_desc"),
        topInset = topInset,
        onBack = onBack,
    ) {
        item(key = "interaction") { InteractionSettingsCard() }
    }
}

@Composable
private fun RenderPerformancePage(
    settings: RenderSettings,
    onSettingsChanged: (RenderSettings) -> Unit,
    topInset: Dp,
    onBack: () -> Unit,
) {
    SettingsDetailPage(
        title = I18n.t("settings_desktop_render_entry"),
        subtitle = I18n.t("settings_live2d_desc"),
        topInset = topInset,
        onBack = onBack,
    ) {
        item(key = "render") {
            RenderSettingsCard(settings = settings, onSettingsChanged = onSettingsChanged)
        }
    }
}

@Composable
private fun VoicePage(selectedModel: ModelChoice?, topInset: Dp, onBack: () -> Unit) {
    SettingsDetailPage(
        title = I18n.t("settings_voice_entry"),
        subtitle = I18n.t("settings_voice_entry_desc"),
        topInset = topInset,
        onBack = onBack,
    ) {
        item(key = "voice_settings") { VoiceSettingsCard() }
        item(key = "voice_samples") { VoiceSamplesCard(selectedModel = selectedModel) }
        item(key = "builtin_voice") { BuiltinVoiceCard(selectedModel = selectedModel) }
    }
}
