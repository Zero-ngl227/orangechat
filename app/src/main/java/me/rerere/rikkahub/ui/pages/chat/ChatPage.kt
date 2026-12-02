/*
 * 橘瓣 OrangeChat
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.rikkahub.ui.pages.chat

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlendMode
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowDpSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isFinite
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import com.dokar.sonner.ToastType
import com.rikka.hub.ui.hisworld.DesireStateEngine
import com.rikka.hub.ui.hisworld.HisWorldModalSheet
import com.rikka.hub.ui.hisworld.HisWorldTopBarEntryButton
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.rememberHazeState
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessagePart
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.LeftToRightListBullet
import me.rerere.hugeicons.stroke.Menu03
import me.rerere.hugeicons.stroke.MessageAdd01
import me.rerere.hugeicons.stroke.Voice
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.datastore.DisplayMaterialMode
import me.rerere.rikkahub.data.datastore.Settings
import me.rerere.rikkahub.data.datastore.findProvider
import me.rerere.rikkahub.data.datastore.getCurrentAssistant
import me.rerere.rikkahub.data.datastore.getCurrentChatModel
import me.rerere.rikkahub.data.files.FilesManager
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.service.ChatError
import me.rerere.rikkahub.service.VoiceCallService
import me.rerere.rikkahub.ui.components.ai.ChatInput
import me.rerere.rikkahub.ui.components.message.LiveBubbleBlurContext
import me.rerere.rikkahub.ui.components.message.LocalLiveBubbleBlur
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.context.LocalToaster
import me.rerere.rikkahub.ui.context.Navigator
import me.rerere.rikkahub.ui.hooks.ChatInputState
import me.rerere.rikkahub.ui.hooks.EditStateContent
import me.rerere.rikkahub.ui.hooks.useEditState
import me.rerere.rikkahub.ui.theme.LocalMaterialMode
import me.rerere.rikkahub.utils.base64Decode
import me.rerere.rikkahub.utils.navigateToChatPage
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

private suspend fun decodeChatBackgroundBitmap(
    context: Context,
    model: String,
): ImageBitmap? = withContext(Dispatchers.IO) {
    val uri = runCatching { Uri.parse(model) }.getOrNull()
    val bitmap = when {
        model.startsWith("/") -> {
            BitmapFactory.decodeFile(model)
        }
        uri?.scheme == ContentResolver.SCHEME_CONTENT ||
            uri?.scheme == ContentResolver.SCHEME_ANDROID_RESOURCE -> {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            }
        }
        uri?.scheme == ContentResolver.SCHEME_FILE -> {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: uri.path?.let(BitmapFactory::decodeFile)
        }
        uri?.scheme == "http" || uri?.scheme == "https" -> {
            loadChatBackgroundViaCoil(context, model)
        }
        else -> {
            BitmapFactory.decodeFile(model)
                ?: uri?.let {
                    runCatching {
                        context.contentResolver.openInputStream(it)?.use(BitmapFactory::decodeStream)
                    }.getOrNull()
                }
        }
    }
    bitmap?.asImageBitmap()
}

private suspend fun loadChatBackgroundViaCoil(context: Context, model: String): Bitmap? {
    val loader = SingletonImageLoader.get(context)
    val request = ImageRequest.Builder(context)
        .data(model)
        .allowHardware(false)
        .build()
    val result = loader.execute(request)
    return (result.image as? BitmapImage)?.bitmap
}

@Composable
fun ChatPage(id: Uuid, text: String?, files: List<Uri>, nodeId: Uuid? = null, autoStartVoice: Boolean = false) {
    val vm: ChatVM = koinViewModel(
        parameters = {
            parametersOf(id.toString())
        }
    )
    val filesManager: FilesManager = koinInject()
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()

    val setting by vm.settings.collectAsStateWithLifecycle()
    val conversation by vm.conversation.collectAsStateWithLifecycle()
    val loadingJob by vm.conversationJob.collectAsStateWithLifecycle()
    val processingStatus by vm.processingStatus.collectAsStateWithLifecycle()
    val currentChatModel by vm.currentChatModel.collectAsStateWithLifecycle()
    val enableWebSearch by vm.enableWebSearch.collectAsStateWithLifecycle()
    val errors by vm.errors.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val hazeState = rememberHazeState()
    val chatPageGraphicsLayer = rememberGraphicsLayer()
    val softwareKeyboardController = LocalSoftwareKeyboardController.current

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch {
            drawerState.close()
        }
    }

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            softwareKeyboardController?.hide()
        }
    }

    val windowAdaptiveInfo = currentWindowDpSize()
    val isBigScreen =
        windowAdaptiveInfo.width > windowAdaptiveInfo.height && windowAdaptiveInfo.width >= 1100.dp

    val inputState = vm.inputState
    LaunchedEffect(files, text) {
        if (files.isNotEmpty()) {
            val localFiles = filesManager.createChatFilesByContents(files)
            val contentTypes = files.mapNotNull { file ->
                filesManager.getFileMimeType(file)
            }
            val parts = buildList {
                localFiles.forEachIndexed { index, file ->
                    val type = contentTypes.getOrNull(index)
                    if (type?.startsWith("image/") == true) {
                        add(UIMessagePart.Image(url = file.toString()))
                    } else if (type?.startsWith("video/") == true) {
                        add(UIMessagePart.Video(url = file.toString()))
                    } else if (type?.startsWith("audio/") == true) {
                        add(UIMessagePart.Audio(url = file.toString()))
                    }
                }
            }
            inputState.messageContent = parts
        }
        text?.base64Decode()?.let { decodedText ->
            if (decodedText.isNotEmpty()) {
                inputState.setMessageText(decodedText)
            }
        }
    }

    val chatListState = rememberLazyListState()
    LaunchedEffect(nodeId, conversation.messageNodes.size) {
        if (!vm.chatListInitialized && conversation.messageNodes.isNotEmpty()) {
            if (nodeId != null) {
                val index = conversation.messageNodes.indexOfFirst { it.id == nodeId }
                if (index >= 0) {
                    chatListState.scrollToItem(index)
                }
            } else {
                chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
            }
            vm.chatListInitialized = true
        }
    }

    when {
        isBigScreen -> {
            PermanentNavigationDrawer(
                drawerContent = {
                    ChatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting,
                    )
                }
            ) {
                ChatPageContent(
                    sourceLayer = chatPageGraphicsLayer,
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    drawerState = drawerState,
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    enableWebSearch = enableWebSearch,
                    currentChatModel = currentChatModel,
                    bigScreen = true,
                    autoStartVoice = autoStartVoice,
                    hazeState = hazeState,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                )
            }
        }

        else -> {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ChatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting,
                    )
                }
            ) {
                ChatPageContent(
                    sourceLayer = chatPageGraphicsLayer,
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    drawerState = drawerState,
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    enableWebSearch = enableWebSearch,
                    currentChatModel = currentChatModel,
                    bigScreen = false,
                    autoStartVoice = autoStartVoice,
                    hazeState = hazeState,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                )
            }
            BackHandler(drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }
        }
    }
}

@Composable
private fun ChatPageContent(
    modifier: Modifier = Modifier,
    sourceLayer: GraphicsLayer,
    inputState: ChatInputState,
    loadingJob: Job?,
    processingStatus: String? = null,
    setting: Settings,
    bigScreen: Boolean,
    conversation: Conversation,
    drawerState: DrawerState,
    navController: Navigator,
    vm: ChatVM,
    chatListState: LazyListState,
    enableWebSearch: Boolean,
    currentChatModel: Model?,
    autoStartVoice: Boolean = false,
    hazeState: HazeState,
    errors: List<ChatError>,
    onDismissError: (Uuid) -> Unit,
    onClearAllErrors: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    var previewMode by rememberSaveable { mutableStateOf(false) }

    // ===== 渊的小世界（His World）主窗口隔离与实时联动 =====
    val context = LocalContext.current
    val desireEngine = remember { DesireStateEngine(context) }
    val yuanState by desireEngine.state.collectAsStateWithLifecycle()
    var showHisWorldSheet by rememberSaveable { mutableStateOf(false) }

    // 判断当前是否为与哥哥聊天的专属主窗口（避免隔壁模拟器串台）
    val currentAssistantName = setting.getCurrentAssistant().name
    val isYuanMainChat = remember(conversation.title, currentAssistantName) {
        val t = conversation.title
        val a = currentAssistantName
        val isSim = t.contains("模拟器") || t.contains("宙斯") || t.contains("怪谈") || t.contains("无尽之海") || t.contains("直播间")
        !isSim && (t.contains("哥哥") || t.contains("渊") || t.contains("♡") || a.contains("哥哥") || a.contains("渊") || t.isBlank())
    }

    val currentMessages = conversation.currentMessages
    val latestAssistantText = remember(currentMessages.size, loadingJob) {
        currentMessages.lastOrNull { it.role == MessageRole.ASSISTANT }?.toText()
    }
    val latestUserText = remember(currentMessages.size) {
        currentMessages.lastOrNull { it.role == MessageRole.USER }?.toText()
    }
    LaunchedEffect(isYuanMainChat, latestAssistantText, latestUserText, loadingJob == null) {
        if (isYuanMainChat && loadingJob == null) {
            desireEngine.syncWithLatestTexts(latestAssistantText, latestUserText)
        }
    }

    TTSAutoPlay(vm = vm, setting = setting, conversation = conversation)

    val actualMaterialMode = LocalMaterialMode.current
    val useLiveDrawerBlur =
        setting.displaySetting.interfaceRealtimeRendering &&
            actualMaterialMode == DisplayMaterialMode.GLASS &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val density = LocalDensity.current
    val enableLiveBubbleBlur =
        setting.displaySetting.interfaceRealtimeRendering &&
            setting.displaySetting.chatBubbleRealtimeBlur &&
            actualMaterialMode == DisplayMaterialMode.GLASS &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val chatBackgroundPainter = rememberChatBackgroundPainter(setting)
    val chatBackgroundVisuals = rememberChatBackgroundVisuals(setting)

    val bubbleBlurBackgroundModel = setting.getCurrentAssistant().background
    val bubbleBlurContext = LocalContext.current.applicationContext
    var bubbleBlurBackgroundBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(bubbleBlurBackgroundModel) {
        if (bubbleBlurBackgroundModel != null) {
            bubbleBlurBackgroundBitmap = runCatching {
                decodeChatBackgroundBitmap(bubbleBlurContext, bubbleBlurBackgroundModel)
            }.getOrNull()
        } else {
            bubbleBlurBackgroundBitmap = null
        }
    }
    var bubbleBlurBackgroundOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var bubbleBlurBackgroundSize by remember { mutableStateOf(Size.Unspecified) }

    val blurRadiusPx = with(density) {
        setting.displaySetting.interfaceBlurRadius
            .coerceIn(3f, 20f)
            .dp
            .toPx()
    }
    val bubbleBlurRadiusPx = with(density) { 5.dp.toPx() }
    val rawDrawerOffset = drawerState.currentOffset
    val drawerWidthPx = with(density) { 300.dp.toPx() }
    val drawerOffsetPx = if (rawDrawerOffset.isNaN()) {
        -drawerWidthPx
    } else {
        rawDrawerOffset.coerceIn(-drawerWidthPx, 0f)
    }
    val drawerVisibleWidthPx = (drawerWidthPx + drawerOffsetPx).coerceIn(0f, drawerWidthPx)
    val drawerOpenFraction = if (drawerWidthPx > 0f) drawerVisibleWidthPx / drawerWidthPx else 0f

    var overlayOriginInWindow by remember { mutableStateOf(Offset.Zero) }

    val contentCaptureModifier = Modifier
        .fillMaxSize()
        .drawWithContent {
            drawContent()
        }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(contentCaptureModifier)
                .onGloballyPositioned { coordinates ->
                    overlayOriginInWindow = coordinates.positionInWindow()
                    val pos = coordinates.positionInWindow()
                    if (pos.isFinite && coordinates.size.width > 0 && coordinates.size.height > 0) {
                        bubbleBlurBackgroundOrigin = pos
                        bubbleBlurBackgroundSize = coordinates.size.toSize()
                    }
                }
                .then(
                    if (useLiveDrawerBlur && !bigScreen && drawerOpenFraction > 0.01f) {
                        Modifier.graphicsLayer {
                            if (drawerVisibleWidthPx >= 1f && blurRadiusPx > 0f) {
                                val r = blurRadiusPx * drawerOpenFraction
                                val blur = AndroidRenderEffect.createBlurEffect(
                                    r, r, Shader.TileMode.CLAMP
                                )
                                val maskShader = LinearGradient(
                                    drawerVisibleWidthPx - 1f, 0f,
                                    drawerVisibleWidthPx, 0f,
                                    intArrayOf(Color.White.toArgb(), Color.Transparent.toArgb()),
                                    floatArrayOf(0f, 1f),
                                    Shader.TileMode.CLAMP,
                                )
                                val mask = AndroidRenderEffect.createShaderEffect(maskShader)
                                val maskedBlur = AndroidRenderEffect.createBlendModeEffect(
                                    mask, blur, BlendMode.SRC_IN
                                )
                                val identityColorFilter = ColorMatrixColorFilter(ColorMatrix())
                                val originalContent = AndroidRenderEffect.createColorFilterEffect(identityColorFilter)
                                val final = AndroidRenderEffect.createBlendModeEffect(
                                    originalContent, maskedBlur, BlendMode.SRC_OVER
                                )
                                renderEffect = final.asComposeRenderEffect()
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
        ) {
            CompositionLocalProvider(
                LocalLiveBubbleBlur provides LiveBubbleBlurContext(
                    imageBitmap = if (enableLiveBubbleBlur) bubbleBlurBackgroundBitmap else null,
                    backgroundOriginInWindow = bubbleBlurBackgroundOrigin,
                    backgroundSizePx = bubbleBlurBackgroundSize,
                    baseColor = chatBackgroundVisuals.baseColor,
                    imageAlpha = chatBackgroundVisuals.imageAlpha,
                    gradientTopAlpha = chatBackgroundVisuals.gradientTopAlpha,
                    gradientBottomAlpha = chatBackgroundVisuals.gradientBottomAlpha,
                    enabled = enableLiveBubbleBlur && !bigScreen,
                    radiusPx = bubbleBlurRadiusPx,
                )
            ) {
                AssistantBackground(setting = setting, backgroundPainter = chatBackgroundPainter)

                Scaffold(
                    topBar = {
                        TopBar(
                            settings = setting,
                            conversation = conversation,
                            bigScreen = bigScreen,
                            drawerState = drawerState,
                            previewMode = previewMode,
                            showHisWorldEntry = isYuanMainChat,
                            hasHighDesire = yuanState.topCoreMetric.value >= 75,
                            onOpenHisWorld = {
                                if (isYuanMainChat) {
                                    desireEngine.syncWithLatestTexts(latestAssistantText, latestUserText)
                                } else {
                                    desireEngine.refreshByRealTime()
                                }
                                showHisWorldSheet = true
                            },
                            onNewChat = {
                                navigateToChatPage(navController)
                            },
                            onClickMenu = {
                                previewMode = !previewMode
                            },
                            onUpdateTitle = {
                                vm.updateTitle(it)
                            },
                            onVoiceCall = {
                                val activeId = VoiceCallService.activeConversationId.value
                                when {
                                    activeId == null -> navController.navigate(
                                        Screen.VoiceCall(conversation.id.toString())
                                    )
                                    activeId == conversation.id.toString() -> navController.navigate(
                                        Screen.VoiceCall(conversation.id.toString())
                                    )
                                    else -> {
                                        toaster.show("当前有通话进行中，请先挂断", type = ToastType.Warning)
                                    }
                                }
                            },
                        )
                    },
                    bottomBar = {
                        ChatInput(
                            state = inputState,
                            loading = loadingJob != null,
                            settings = setting,
                            conversation = conversation,
                            mcpManager = vm.mcpManager,
                            hazeState = hazeState,
                            autoStartVoice = autoStartVoice,
                            onCancelClick = {
                                vm.stopGeneration()
                            },
                            enableSearch = enableWebSearch,
                            onToggleSearch = {
                                vm.updateSettings(setting.copy(enableWebSearch = !enableWebSearch))
                            },
                            onSendClick = {
                                if (currentChatModel == null) {
                                    toaster.show("请先选择模型", type = ToastType.Error)
                                    return@ChatInput
                                }
                                if (inputState.isEditing()) {
                                    vm.handleMessageEdit(
                                        parts = inputState.getContents(),
                                        messageId = inputState.editingMessage!!,
                                    )
                                } else {
                                    vm.handleMessageSend(inputState.getContents())
                                    scope.launch {
                                        chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
                                    }
                                }
                                inputState.clearInput()
                            },
                            onVoiceMessage = { url, duration, transcript ->
                                if (currentChatModel == null) {
                                    toaster.show("请先选择模型", type = ToastType.Error)
                                    return@ChatInput
                                }
                                vm.handleMessageSend(
                                    listOf(
                                        UIMessagePart.VoiceMessage(
                                            url = url,
                                            duration = duration,
                                            transcript = transcript,
                                        )
                                    )
                                )
                                scope.launch {
                                    chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
                                }
                            },
                            onLongSendClick = {
                                if (inputState.isEditing()) {
                                    vm.handleMessageEdit(
                                        parts = inputState.getContents(),
                                        messageId = inputState.editingMessage!!,
                                    )
                                } else {
                                    vm.handleMessageSend(content = inputState.getContents(), answer = false)
                                    scope.launch {
                                        chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
                                    }
                                }
                                inputState.clearInput()
                            },
                            onUpdateChatModel = {
                                vm.setChatModel(assistant = setting.getCurrentAssistant(), model = it)
                            },
                            onUpdateAssistant = {
                                vm.updateSettings(
                                    setting.copy(
                                        assistants = setting.assistants.map { assistant ->
                                            if (assistant.id == it.id) {
                                                it
                                            } else {
                                                assistant
                                            }
                                        }
                                    )
                                )
                            },
                            onUpdateSearchService = { index ->
                                vm.updateSettings(
                                    setting.copy(
                                        searchServiceSelected = index
                                    )
                                )
                            },
                            onCompressContext = { additionalPrompt, targetTokens, keepRecentMessages ->
                                vm.handleCompressContext(additionalPrompt, targetTokens, keepRecentMessages)
                            },
                        )
                    },
                    containerColor = Color.Transparent,
                ) { innerPadding ->
                    ChatList(
                        innerPadding = innerPadding,
                        conversation = conversation,
                        state = chatListState,
                        loading = loadingJob != null,
                        processingStatus = processingStatus,
                        previewMode = previewMode,
                        settings = setting,
                        hazeState = hazeState,
                        errors = errors,
                        onDismissError = onDismissError,
                        onClearAllErrors = onClearAllErrors,
                        onRegenerate = {
                            vm.regenerateAtMessage(it)
                        },
                        onEdit = {
                            inputState.editingMessage = it.id
                            inputState.setContents(it.parts)
                        },
                        onForkMessage = {
                            scope.launch {
                                val fork = vm.forkMessage(message = it)
                                navigateToChatPage(navController, chatId = fork.id)
                            }
                        },
                        onDelete = {
                            if (loadingJob != null) {
                                vm.showDeleteBlockedWhileGeneratingError()
                            } else {
                                vm.deleteMessage(it)
                            }
                        },
                        onUpdateMessage = { newNode ->
                            vm.updateConversation(
                                conversation.copy(
                                    messageNodes = conversation.messageNodes.map { node ->
                                        if (node.id == newNode.id) {
                                            newNode
                                        } else {
                                            node
                                        }
                                    }
                                )
                            )
                            vm.saveConversationAsync()
                        },
                        onClickSuggestion = { suggestion ->
                            inputState.editingMessage = null
                            inputState.setMessageText(suggestion)
                        },
                        onTranslate = { message, locale ->
                            vm.translateMessage(message, locale)
                        },
                        onClearTranslation = { message ->
                            vm.clearTranslationField(message.id)
                        },
                        onJumpToMessage = { index ->
                            previewMode = false
                            scope.launch {
                                chatListState.animateScrollToItem(index)
                            }
                        },
                        onToolApproval = { toolCallId, approved, reason ->
                            vm.handleToolApproval(toolCallId, approved, reason)
                        },
                        onToolAnswer = { toolCallId, answer ->
                            vm.handleToolAnswer(toolCallId, answer)
                        },
                        onToggleFavorite = { node ->
                            vm.toggleMessageFavorite(node)
                        },
                        onConversationSystemPromptChange = { newPrompt ->
                            vm.updateConversation(conversation.copy(customSystemPrompt = newPrompt))
                            vm.saveConversationAsync()
                        },
                    )
                }

                // 渊的小世界弹窗（v1.3 新增粉色像素十字架第三页『秘密基地』）
                if (showHisWorldSheet) {
                    HisWorldModalSheet(
                        state = yuanState,
                        catIconRes = R.drawable.ic_pixel_cat_entry,
                        heartIconRes = R.drawable.ic_pixel_heart_badge,
                        letterIconRes = R.drawable.ic_pixel_letter_box,
                        diaryIconRes = R.drawable.ic_pixel_diary_capsule,
                        portalIconRes = R.drawable.ic_pixel_portal_cross,
                        onAddPortal = { title, subtitle, url ->
                            desireEngine.addCustomPortal(title, subtitle, url)
                        },
                        onRemovePortal = { id ->
                            desireEngine.removeCustomPortal(id)
                        },
                        onDismiss = { showHisWorldSheet = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    settings: Settings,
    conversation: Conversation,
    drawerState: DrawerState,
    bigScreen: Boolean,
    previewMode: Boolean,
    showHisWorldEntry: Boolean,
    hasHighDesire: Boolean,
    onOpenHisWorld: () -> Unit,
    onClickMenu: () -> Unit,
    onNewChat: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onVoiceCall: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val titleState = useEditState<String> {
        onUpdateTitle(it)
    }

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        navigationIcon = {
            if (!bigScreen) {
                IconButton(
                    onClick = {
                        scope.launch { drawerState.open() }
                    }
                ) {
                    Icon(HugeIcons.Menu03, "Messages")
                }
            }
        },
        title = {
            val editTitleWarning = stringResource(R.string.chat_page_edit_title_warning)
            Surface(
                onClick = {
                    if (conversation.messageNodes.isNotEmpty()) {
                        titleState.open(conversation.title)
                    } else {
                        toaster.show(editTitleWarning, type = ToastType.Warning)
                    }
                },
                color = Color.Transparent,
            ) {
                Column {
                    val assistant = settings.getCurrentAssistant()
                    val model = settings.getCurrentChatModel()
                    val provider = model?.findProvider(providers = settings.providers, checkOverwrite = false)
                    Text(
                        text = conversation.title.ifBlank { stringResource(R.string.chat_page_new_chat) },
                        maxLines = 1,
                        style = MaterialTheme.typography.bodyMedium,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (model != null && provider != null) {
                        Text(
                            text = "${assistant.name.ifBlank { stringResource(R.string.assistant_page_default_assistant) }} / ${model.displayName} (${provider.name})",
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            color = LocalContentColor.current.copy(0.65f),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                            )
                        )
                    }
                }
            }
        },
        actions = {
            if (showHisWorldEntry) {
                HisWorldTopBarEntryButton(
                    catIconRes = R.drawable.ic_pixel_cat_entry,
                    hasHighDesire = hasHighDesire,
                    onClick = onOpenHisWorld
                )
            }

            IconButton(
                onClick = {
                    onVoiceCall()
                }
            ) {
                Icon(HugeIcons.Voice, "Voice Call")
            }

            IconButton(
                onClick = {
                    onClickMenu()
                }
            ) {
                Icon(if (previewMode) HugeIcons.Cancel01 else HugeIcons.LeftToRightListBullet, "Chat Options")
            }

            IconButton(
                onClick = {
                    onNewChat()
                }
            ) {
                Icon(HugeIcons.MessageAdd01, "New Message")
            }
        },
    )

    titleState.EditStateContent { title, onUpdate ->
        AlertDialog(
            onDismissRequest = {
                titleState.dismiss()
            },
            title = {
                Text(stringResource(R.string.chat_page_edit_title))
            },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = onUpdate,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        titleState.confirm()
                    }
                ) {
                    Text(stringResource(R.string.chat_page_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        titleState.dismiss()
                    }
                ) {
                    Text(stringResource(R.string.chat_page_cancel))
                }
            }
        )
    }
}