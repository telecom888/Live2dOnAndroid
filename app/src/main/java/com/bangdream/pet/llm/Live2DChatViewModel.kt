package com.bangdream.pet.llm

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bangdream.pet.VoiceSettings
import com.bangdream.pet.ChatDisplayPreferences
import com.bangdream.pet.data.ModelChoice
import com.bangdream.pet.loadCharacterCustomPrompt
import com.bangdream.pet.loadCharacterMemory
import com.bangdream.pet.appendCharacterMemory
import com.bangdream.pet.loadReplyVoiceEnabled
import com.bangdream.pet.voice.VoiceCloneClient
import com.bangdream.pet.voice.VoicePlayer
import com.bangdream.pet.voice.VoiceSamples
import java.util.UUID
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class ChatUiState(
    val characterId: String? = null,
    val conversationId: String? = null,
    val conversationTitle: String = "",
    val conversations: List<ChatConversationSummary> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val activeConversation: ChatConversation? = null,
    val versionPositions: Map<String, MessageVersionPosition> = emptyMap(),
    val restoreReplyId: String? = null,
    val timeContextOverride: TimeContextOverride = TimeContextOverride.INHERIT,
    val continuingReplyId: String? = null,
    val continuationFallback: ContinuationFallback? = null,
    val isGenerating: Boolean = false,
    val isCompressing: Boolean = false,
    val showRecollection: Boolean = false,
    val compressionError: String? = null,
    val isHistoryLoading: Boolean = false,
    val error: String? = null,
    val revealingReplyId: String? = null,
    val revealedSegmentCount: Int = Int.MAX_VALUE,
)

@Immutable
data class ContinuationFallback(val replyId: String, val route: LlmReplyRoute, val label: String)

@Immutable
data class ChatStreamUiState(val text: String = "", val reasoning: String = "")

class Live2DChatViewModel(application: Application) : AndroidViewModel(application) {
    private val localBackend = LocalChatBackend(application)
    private val history = localBackend.history
    private val prompts = localBackend.prompts
    private val client = localBackend.client
    private val mutableState = MutableStateFlow(ChatUiState())
    private val mutableStream = MutableStateFlow(ChatStreamUiState())
    private val mutableActions = Channel<String>(Channel.BUFFERED)
    private var requestJob: Job? = null
    private var revealJob: Job? = null
    private var voiceJob: Job? = null
    private var transitionJob: Job? = null
    private var lastFailedRequest: FailedRequest? = null

    val state: StateFlow<ChatUiState> = mutableState.asStateFlow()
    val streaming: StateFlow<ChatStreamUiState> = mutableStream.asStateFlow()
    val actions: Flow<String> = mutableActions.receiveAsFlow()

    fun selectCharacter(model: ModelChoice, force: Boolean = false) {
        val current = mutableState.value
        if (
            current.characterId == model.characterId &&
            (!force || current.isGenerating || current.isHistoryLoading)
        ) return
        mutableState.value = if (current.characterId == model.characterId) {
            current.copy(isHistoryLoading = true, error = null)
        } else {
            ChatUiState(characterId = model.characterId, isHistoryLoading = true)
        }
        launchTransition {
            stopRequestAndJoin()
            val snapshot = runIoCatching { history.loadSnapshot(model.characterId) }.getOrElse {
                mutableState.value = ChatUiState(characterId = model.characterId, error = ERROR_HISTORY_LOAD)
                return@launchTransition
            }
            applySnapshot(model.characterId, snapshot)
        }
    }

    fun startNewConversation(characterId: String) {
        if (mutableState.value.characterId != characterId) return
        mutableState.value = mutableState.value.copy(isHistoryLoading = true, error = null)
        launchTransition {
            stopRequestAndJoin()
            val conversations = runIoCatching { history.listConversations(characterId) }.getOrElse {
                mutableState.value = mutableState.value.copy(isHistoryLoading = false, error = ERROR_HISTORY_LOAD)
                return@launchTransition
            }
            lastFailedRequest = null
            mutableState.value = ChatStateTransitions.newDraft(characterId, conversations)
        }
    }

    fun selectConversation(characterId: String, conversationId: String) {
        if (mutableState.value.characterId != characterId || mutableState.value.conversationId == conversationId) return
        mutableState.value = mutableState.value.copy(isHistoryLoading = true, error = null)
        launchTransition {
            stopRequestAndJoin()
            val result = runIoCatching {
                val conversation = history.loadConversation(characterId, conversationId)
                    ?: error("Conversation not found")
                history.setActiveConversation(characterId, conversationId)
                conversation to history.listConversations(characterId)
            }.getOrElse {
                mutableState.value = mutableState.value.copy(isHistoryLoading = false, error = ERROR_HISTORY_LOAD)
                return@launchTransition
            }
            lastFailedRequest = null
            val (conversation, conversations) = result
            mutableState.value = ChatStateTransitions.fromConversation(conversation, conversations)
        }
    }

    suspend fun importConversation(characterId: String, uri: android.net.Uri): Boolean {
        val conversations = runIoCatching {
            requireNotNull(getApplication<Application>().contentResolver.openInputStream(uri)).use {
                history.importConversation(characterId, it)
            }
            history.listConversations(characterId)
        }.getOrNull() ?: return false
        val current = mutableState.value
        if (current.characterId == characterId) {
            mutableState.value = current.copy(conversations = conversations)
        }
        return true
    }

    suspend fun exportConversation(characterId: String, conversationId: String, uri: android.net.Uri): Boolean =
        runIoCatching {
            requireNotNull(getApplication<Application>().contentResolver.openOutputStream(uri, "wt")).use {
                history.exportConversation(characterId, conversationId, it)
            }
        }.isSuccess

    fun archiveConversation(characterId: String, conversationId: String) =
        removeFromList(characterId, conversationId, archive = true)

    fun deleteConversation(characterId: String, conversationId: String) =
        removeFromList(characterId, conversationId, archive = false)

    private fun removeFromList(characterId: String, conversationId: String, archive: Boolean) {
        if (mutableState.value.characterId != characterId) return
        mutableState.value = mutableState.value.copy(isHistoryLoading = true, error = null)
        launchTransition {
            stopRequestAndJoin()
            val wasActive = mutableState.value.conversationId == conversationId
            val result = runIoCatching {
                if (archive) history.setArchived(characterId, conversationId, true)
                else check(history.deleteConversation(characterId, conversationId))
                val conversations = history.listConversations(characterId)
                val replacement = if (wasActive) {
                    conversations.firstOrNull()?.let { history.loadConversation(characterId, it.id) }
                } else {
                    null
                }
                if (wasActive) history.setActiveConversation(characterId, replacement?.id)
                conversations to replacement
            }.getOrElse {
                mutableState.value = mutableState.value.copy(isHistoryLoading = false,
                    error = if (archive) ERROR_HISTORY_SAVE else ERROR_HISTORY_DELETE)
                return@launchTransition
            }
            val (conversations, replacement) = result
            lastFailedRequest = null
            mutableState.value = if (wasActive) {
                ChatStateTransitions.afterActiveDelete(characterId, conversations, replacement)
            } else {
                mutableState.value.copy(conversations = conversations, isHistoryLoading = false)
            }
        }
    }

    fun dismissCompression() {
        mutableState.value = mutableState.value.copy(showRecollection = false, compressionError = null)
    }

    fun compress(model: ModelChoice) {
        val current = mutableState.value
        val conversation = current.activeConversation ?: return
        val end = ChatCompression.boundary(conversation.messages)
        if (current.characterId != model.characterId || end < 0 || current.isHistoryLoading ||
            current.isGenerating || requestJob?.isActive == true || !checkConfigured(current)) return
        val targetId = conversation.messages[end].id
        val settings = LlmSettings.load(getApplication())
        cancelReplyPresentation()
        mutableState.value = mutableState.value.copy(isCompressing = true, compressionError = null)
        requestJob = viewModelScope.launch {
            try {
                val entry = withContext(Dispatchers.IO) {
                    val persona = loadCharacterCustomPrompt(getApplication(), model.characterId)
                        ?.takeIf(String::isNotBlank) ?: prompts.buildSystemPrompt(model).text
                    ChatCompression.summarize(conversation.messages, model.characterName, persona, settings) {
                        client.complete(settings, it)
                    }
                }
                // Never write intermediate batches or apply a result to a different branch.
                withContext(NonCancellable) {
                    val saved = withContext(Dispatchers.IO) {
                        history.updateConversation(model.characterId, conversation.id) { latest ->
                            check(latest.activeLeafId == conversation.activeLeafId &&
                                latest.messages.getOrNull(end)?.id == targetId)
                            ChatBranchGraph.updateMessage(latest, targetId) { it.copy(recollection = entry) }
                        } ?: error(ERROR_HISTORY_SAVE)
                    }
                    if (mutableState.value.conversationId == conversation.id) {
                        mutableState.value = mutableState.value.copy(activeConversation = saved,
                            messages = saved.messages, showRecollection = true)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                if (mutableState.value.conversationId == conversation.id) {
                    mutableState.value = mutableState.value.copy(compressionError = llmFailureMessage(e, settings))
                }
            } finally {
                mutableState.value = mutableState.value.copy(isCompressing = false)
            }
        }
    }

    fun renameConversation(characterId: String, conversationId: String, title: String) {
        if (mutableState.value.characterId != characterId) return
        launchTransition {
            stopRequestAndJoin()
            val conversations = runIoCatching {
                check(history.renameConversation(characterId, conversationId, title))
                history.listConversations(characterId)
            }.getOrElse {
                mutableState.value = mutableState.value.copy(error = ERROR_HISTORY_SAVE)
                return@launchTransition
            }
            mutableState.value = mutableState.value.copy(
                conversations = conversations,
                activeConversation = mutableState.value.activeConversation?.let {
                    if (it.id == conversationId && title.isNotBlank()) it.copy(title = title.trim(), titleManual = true) else it
                },
                conversationTitle = if (mutableState.value.conversationId == conversationId) {
                    title.trim().takeIf(String::isNotBlank) ?: mutableState.value.conversationTitle
                } else {
                    mutableState.value.conversationTitle
                },
            )
        }
    }

    data class ConversationStats(
        val messageCount: Int = 0,
        val totalChars: Int = 0,
        val systemPromptChars: Int = 0,
    )

    /** 某对话的统计信息：消息条数、消息总字数、角色设定字数。 */
    suspend fun conversationStats(model: ModelChoice, conversationId: String): ConversationStats =
        withContext(Dispatchers.IO) {
            val system = prompts.buildSystemPrompt(model).text
            val conversation = history.loadConversation(model.characterId, conversationId)
            val messages = conversation?.messages.orEmpty()
            ConversationStats(
                messageCount = messages.size,
                totalChars = messages.sumOf { it.content.length },
                systemPromptChars = system.length,
            )
        }

    fun send(model: ModelChoice, input: String, images: List<String> = emptyList()): Boolean {
        val text = input.trim()
        val current = mutableState.value
        if (
            (text.isEmpty() && images.isEmpty()) ||
            requestJob?.isActive == true ||
            current.isGenerating ||
            current.isHistoryLoading ||
            current.characterId != model.characterId
        ) return false
        if (!checkConfigured(current)) return false
        startRequest(model, text, appendUser = true, images = images)
        return true
    }

    fun retry(model: ModelChoice) {
        val failed = lastFailedRequest ?: return
        val current = mutableState.value
        if (
            requestJob?.isActive == true ||
            current.isGenerating ||
            current.isHistoryLoading ||
            failed.characterId != model.characterId ||
            current.characterId != failed.characterId ||
            current.conversationId != failed.conversationId
        ) return
        startRequest(model, failed.input, appendUser = false)
    }

    fun continueReply(model: ModelChoice, confirmed: ContinuationFallback? = null): Boolean {
        val current = mutableState.value
        val reply = current.messages.lastOrNull()
        if (requestJob?.isActive == true || current.isGenerating || current.isHistoryLoading || current.characterId != model.characterId ||
            !ChatDisplayPreferences.load(getApplication()).let { it.showContinueGeneration && !it.multiPartReplies } ||
            !ChatContinuation.canContinue(reply)) return false
        val partial = requireNotNull(reply)
        val providers = LlmProviderStore.get(getApplication()).state.value
        val original = partial.continuationRoute
        val default = providers.route(providers.defaultModel)
        val route = when {
            original != null && providers.route(original.model) == original -> original
            default == null -> {
                mutableState.value = current.copy(continuationFallback = null, error = ERROR_LLM_NOT_CONFIGURED)
                return false
            }
            confirmed != null && confirmed.replyId == partial.id && confirmed.route == default -> default
            else -> {
                val provider = providers.provider(default.model.providerId)
                val label = listOfNotNull(provider?.name, providers.model(default.model)?.label).joinToString(" · ")
                mutableState.value = current.copy(continuationFallback = ContinuationFallback(partial.id, default, label))
                return false
            }
        }
        val settings = providers.settings(route.model) ?: return false
        dismissContinuationFallback()
        startRequest(model, "", appendUser = false, continuationId = partial.id, continuedWith = settings to route)
        return true
    }

    fun dismissContinuationFallback() {
        mutableState.value = mutableState.value.copy(continuationFallback = null)
    }

    fun setTimeContextOverride(value: TimeContextOverride) {
        val current = mutableState.value
        if (current.isGenerating || current.isHistoryLoading) return
        val conversationId = current.conversationId
        if (conversationId == null) {
            mutableState.value = current.copy(timeContextOverride = value)
            return
        }
        val characterId = current.characterId ?: return
        mutableState.value = current.copy(isHistoryLoading = true)
        launchTransition {
            val saved = runIoCatching {
                history.updateConversation(characterId, conversationId) { it.copy(timeContextOverride = value) }
                    ?: error("Conversation not found")
            }.getOrElse {
                mutableState.value = current.copy(error = ERROR_HISTORY_SAVE)
                return@launchTransition
            }
            mutableState.value = current.copy(
                timeContextOverride = value,
                activeConversation = saved,
                isHistoryLoading = false,
            )
        }
    }

    fun switchMessageVersion(messageId: String) {
        cancelReplyPresentation()
        val current = mutableState.value
        val conversation = current.activeConversation ?: return
        if (current.isGenerating || current.isHistoryLoading || conversation.nodes.none { it.id == messageId }) return
        mutableState.value = current.copy(isHistoryLoading = true)
        launchTransition {
            val result = runIoCatching {
                val saved = history.updateConversation(conversation.characterId, conversation.id) {
                    ChatBranchGraph.select(it, messageId).copy(updatedAt = System.currentTimeMillis())
                } ?: error("Conversation not found")
                saved to history.listConversations(saved.characterId)
            }.getOrElse {
                mutableState.value = current.copy(error = ERROR_HISTORY_SAVE)
                return@launchTransition
            }
            lastFailedRequest = null
            mutableState.value = ChatStateTransitions.fromConversation(result.first, result.second)
        }
    }

    fun editAndResend(model: ModelChoice, messageId: String, text: String, keepImages: Boolean = true): Boolean {
        cancelReplyPresentation()
        val current = mutableState.value
        val conversation = current.activeConversation ?: return false
        val original = conversation.nodes.firstOrNull { it.id == messageId && it.role == "user" } ?: return false
        val content = text.trim()
        val images = if (keepImages) original.images else emptyList()
        if (content.isEmpty() && images.isEmpty()) return false
        if (current.isGenerating || current.isHistoryLoading || current.characterId != model.characterId) return false
        if (!checkConfigured(current)) return false
        mutableState.value = current.copy(isHistoryLoading = true)
        launchTransition {
            val settings = LlmSettings.load(getApplication())
            val includeTime = when (current.timeContextOverride) {
                TimeContextOverride.ENABLED -> true
                TimeContextOverride.DISABLED -> false
                TimeContextOverride.INHERIT -> settings.sendMessageTime
            }
            val result = runIoCatching {
                val replacement = newMessage("user", content).copy(
                    images = images,
                    timeContextEnabled = includeTime,
                )
                val edited = history.updateConversation(conversation.characterId, conversation.id) {
                    ChatBranchGraph.append(it, replacement, original.parentId).copy(updatedAt = System.currentTimeMillis())
                } ?: error("Conversation not found")
                edited to history.listConversations(edited.characterId)
            }.getOrElse {
                mutableState.value = current.copy(error = ERROR_HISTORY_SAVE)
                return@launchTransition
            }
            lastFailedRequest = null
            mutableState.value = ChatStateTransitions.fromConversation(result.first, result.second)
            scheduleReadReceipt(result.first.characterId, result.first.id, result.first.activeLeafId)
            startRequest(model, content, appendUser = false)
        }
        return true
    }

    fun regenerate(model: ModelChoice, assistantMessageId: String): Boolean {
        cancelReplyPresentation()
        val current = mutableState.value
        val conversation = current.activeConversation ?: return false
        val response = conversation.nodes.firstOrNull { it.id == assistantMessageId && it.role == "assistant" } ?: return false
        if (current.isGenerating || current.isHistoryLoading || current.characterId != model.characterId) return false
        if (!checkConfigured(current)) return false
        mutableState.value = current.copy(isHistoryLoading = true)
        launchTransition {
            val result = runIoCatching {
                val truncated = history.updateConversation(conversation.characterId, conversation.id) {
                    ChatBranchGraph.truncateAt(it, response.parentId).copy(updatedAt = System.currentTimeMillis())
                } ?: error("Conversation not found")
                truncated to history.listConversations(truncated.characterId)
            }.getOrElse {
                mutableState.value = current.copy(error = ERROR_HISTORY_SAVE)
                return@launchTransition
            }
            lastFailedRequest = null
            mutableState.value = ChatStateTransitions.fromConversation(result.first, result.second)
            startRequest(model, result.first.messages.lastOrNull { it.role == "user" }?.content.orEmpty(), appendUser = false)
        }
        return true
    }

    private fun scheduleReadReceipt(characterId: String, conversationId: String, messageId: String?) {
        viewModelScope.launch {
            delay(Random.nextLong(800L, 4_000L))
            markUserMessageRead(characterId, conversationId, messageId)
        }
    }

    fun stop() {
        cancelReplyPresentation()
        requestJob?.cancel()
    }

    fun clearAll() {
        mutableState.value = mutableState.value.copy(isHistoryLoading = true, error = null)
        launchTransition {
            stopRequestAndJoin()
            val cleared = runIoCatching { history.clearAll() }.isSuccess
            val characterId = mutableState.value.characterId
            lastFailedRequest = null
            mutableState.value = ChatUiState(
                characterId = characterId,
                error = if (cleared) null else ERROR_HISTORY_DELETE,
            )
        }
    }

    private fun checkConfigured(current: ChatUiState): Boolean {
        if (LlmSettings.load(getApplication()).isConfigured) return true
        mutableState.value = current.copy(error = ERROR_LLM_NOT_CONFIGURED)
        return false
    }

    private fun startRequest(
        model: ModelChoice,
        input: String,
        appendUser: Boolean,
        images: List<String> = emptyList(),
        continuationId: String? = null,
        continuedWith: Pair<LlmSettings, LlmReplyRoute>? = null,
    ) {
        cancelReplyPresentation()
        requestJob = viewModelScope.launch {
            val current = mutableState.value
            if (current.characterId != model.characterId) return@launch

            val now = System.currentTimeMillis()
            val providers = LlmProviderStore.get(getApplication()).state.value
            val settings = continuedWith?.first ?: providers.activeSettings()
            val route = continuedWith?.second ?: providers.route(providers.defaultModel)
            if (!settings.isConfigured) {
                mutableState.value = current.copy(error = ERROR_LLM_NOT_CONFIGURED)
                return@launch
            }
            val display = ChatDisplayPreferences.load(getApplication())
            val includeTime = when (current.timeContextOverride) {
                TimeContextOverride.ENABLED -> true
                TimeContextOverride.DISABLED -> false
                TimeContextOverride.INHERIT -> settings.sendMessageTime
            }
            val conversationId = current.conversationId ?: UUID.randomUUID().toString()
            val existingSummary = current.conversations.firstOrNull { it.id == conversationId }
            val createdAt = existingSummary?.createdAt ?: now
            val title = current.conversationTitle.ifBlank {
                if (appendUser) ChatHistoryRepository.titleFromFirstMessage(input) else existingSummary?.title.orEmpty()
            }
            val baseConversation = current.activeConversation ?: ChatConversation(
                id = conversationId,
                characterId = model.characterId,
                title = title,
                createdAt = createdAt,
                updatedAt = now,
                messages = current.messages,
                titleManual = false,
            )
            val requestConversation = if (appendUser) {
                ChatBranchGraph.append(baseConversation.copy(timeContextOverride = current.timeContextOverride), newMessage("user", input).copy(
                    images = images,
                    timeContextEnabled = includeTime,
                ))
            } else {
                ChatBranchGraph.normalized(baseConversation.copy(timeContextOverride = current.timeContextOverride))
            }
            val continuation = requestConversation.messages.lastOrNull()?.takeIf { it.id == continuationId }
            if (continuationId != null && (display.multiPartReplies || !ChatContinuation.canContinue(continuation))) return@launch
            val messages = ChatCompression.requestMessages(requestConversation.messages).map {
                if (it.id == continuationId) ChatContinuation.requestMessage(it) else it
            }
            val requestContext = RequestContext(
                characterId = model.characterId,
                conversationId = conversationId,
                title = title,
                updatedAt = now,
                conversation = requestConversation,
                continuation = continuation,
                singlePart = !display.multiPartReplies,
                route = route,
            )

            // LINE 已读：模拟「对方（角色）看过了」，在模型开始回复前随机时间把这条用户消息标记为已读
            if (appendUser) {
                val userMessageId = messages.lastOrNull { it.role == "user" }?.id
                scheduleReadReceipt(model.characterId, conversationId, userMessageId)
            }

            val saved = runIoCatching {
                val conversation = history.saveConversation(requestConversation)
                history.setActiveConversation(model.characterId, conversationId)
                conversation to history.listConversations(model.characterId)
            }.getOrElse {
                mutableState.value = current.copy(
                    conversationId = conversationId,
                    conversationTitle = title,
                    messages = requestConversation.messages,
                    activeConversation = requestConversation,
                    versionPositions = ChatBranchGraph.versions(requestConversation),
                    restoreReplyId = ChatStateTransitions.restoreReplyId(requestConversation),
                    error = ERROR_HISTORY_SAVE,
                )
                return@launch
            }

            mutableState.value = current.copy(
                conversationId = conversationId,
                conversationTitle = title,
                conversations = saved.second,
                messages = saved.first.messages,
                activeConversation = saved.first,
                versionPositions = ChatBranchGraph.versions(saved.first),
                restoreReplyId = ChatStateTransitions.restoreReplyId(saved.first),
                continuingReplyId = continuationId,
                continuationFallback = null,
                error = null,
            )

            val characterPrompt = withContext(Dispatchers.IO) { prompts.buildSystemPrompt(model) }
            val customPrompt = withContext(Dispatchers.IO) {
                loadCharacterCustomPrompt(getApplication(), model.characterId)
            }
            val memory = withContext(Dispatchers.IO) {
                loadCharacterMemory(getApplication(), model.characterId)
            }
            val basePrompt = customPrompt?.takeIf(String::isNotBlank) ?: characterPrompt.text
            val systemPrompt = AssistantReplyDecoder.systemPrompt(if (memory.isBlank()) {
                basePrompt
            } else {
                "$basePrompt\n\n【长期记忆】以下是你已经记住的内容，请在交流中自然地运用，不要向用户解释或提及记忆本身：\n$memory"
            }, display.multiPartReplies)
            val parser = AssistantReplyDecoder(characterPrompt.allowedActionTags, display.multiPartReplies)
            mutableState.value = mutableState.value.copy(isGenerating = true)
            lastFailedRequest = null
            var live = ChatStreamUiState()
            val publisher = StreamDisplayPublisher<ChatStreamUiState>(this, display.sseBlockOutput) {
                if (isActive(requestContext)) {
                    mutableStream.value = if (settings.showReasoning) it else it.copy(reasoning = "")
                }
            }

            try {
                client.streamCompletion(settings, systemPrompt, messages).collect { event ->
                    if (!isActive(requestContext)) return@collect
                    when (event) {
                        is LlmStreamEvent.Content -> {
                            live = live.copy(text = parser.consume(event.text))
                            publisher.submit(live)
                        }
                        is LlmStreamEvent.Reasoning -> {
                            live = live.copy(reasoning = live.reasoning + event.text)
                            if (settings.showReasoning) publisher.submit(live)
                        }
                        LlmStreamEvent.ReasoningStarted -> Unit
                    }
                }
                publisher.flush()
                finalizeAssistant(requestContext, parser, live.reasoning, display.multiPartIntervalMs)
            } catch (cancelled: CancellationException) {
                publisher.flush()
                withContext(NonCancellable) {
                    finalizeAssistant(requestContext, parser, live.reasoning, completed = false)
                }
                throw cancelled
            } catch (error: Throwable) {
                publisher.flush()
                if (!currentCoroutineContext().isActive) {
                    withContext(NonCancellable) {
                        finalizeAssistant(requestContext, parser, live.reasoning, completed = false)
                    }
                    return@launch
                }
                if (requestContext.singlePart) {
                    finalizeAssistant(requestContext, parser, live.reasoning, completed = false)
                    if (isActive(requestContext)) {
                        val partial = mutableState.value.messages.lastOrNull()
                        if (!ChatContinuation.canContinue(partial)) {
                            lastFailedRequest = FailedRequest(requestContext.characterId, requestContext.conversationId, input)
                        }
                        if (mutableState.value.error != ERROR_HISTORY_SAVE && !(error is IncompleteLlmStream && error.outputLimit)) {
                            mutableState.value = mutableState.value.copy(error = llmFailureMessage(error, settings))
                        }
                    }
                    return@launch
                }
                lastFailedRequest = FailedRequest(
                    characterId = requestContext.characterId,
                    conversationId = requestContext.conversationId,
                    input = input,
                )
                if (isActive(requestContext)) {
                    mutableState.value = mutableState.value.copy(
                        isGenerating = false,
                        error = llmFailureMessage(error, settings),
                    )
                }
            } finally {
                mutableStream.value = ChatStreamUiState()
            }
        }
    }

    private suspend fun finalizeAssistant(
        request: RequestContext,
        parser: AssistantReplyDecoder,
        reasoning: String,
        intervalMs: Int = 0,
        completed: Boolean = true,
    ) {
        val result = parser.finish(completed, preserveWhitespace = request.singlePart)
        if (completed && result.text.isBlank()) throw java.io.IOException("LLM_EMPTY_RESPONSE")
        val reply = request.continuation?.let {
            ChatContinuation.merge(it, result.text, reasoning, completed)
        } ?: result.text.takeIf(String::isNotBlank)?.let {
            newMessage("assistant", it).copy(reasoning = reasoning.takeIf(String::isNotBlank), read = true,
                segments = result.segments, incomplete = request.singlePart && !completed)
        }
        val response = reply?.copy(continuationRoute = when {
            !reply.incomplete -> null
            result.text.isEmpty() -> request.continuation?.continuationRoute
            else -> request.route
        })
        val saved = runIoCatching {
            val persisted = history.updateConversation(request.characterId, request.conversationId) { latest ->
                val base = if (latest.nodes.any { it.id == request.conversation.activeLeafId }) {
                    ChatBranchGraph.truncateAt(latest, request.conversation.activeLeafId)
                } else {
                    request.conversation
                }
                val finalConversation = if (response != null) {
                    if (request.continuation != null) ChatBranchGraph.updateMessage(base, response.id) { response }
                    else ChatBranchGraph.append(base, response)
                } else {
                    base
                }
                finalConversation.copy(updatedAt = if (result.text.isNotBlank()) System.currentTimeMillis() else request.updatedAt)
            } ?: error("Conversation not found")
            persisted to history.listConversations(request.characterId)
        }.getOrElse {
            if (isActive(request)) {
                mutableState.value = mutableState.value.copy(
                    continuingReplyId = null,
                    isGenerating = false,
                    error = ERROR_HISTORY_SAVE,
                )
            }
            return
        }
        if (!isActive(request)) return
        result.action?.let { mutableActions.send(it) }
        if (lastFailedRequest?.conversationId == request.conversationId) lastFailedRequest = null
        mutableState.value = mutableState.value.copy(
            conversationId = request.conversationId,
            conversationTitle = request.title,
            conversations = saved.second,
            messages = saved.first.messages,
            activeConversation = saved.first,
            versionPositions = ChatBranchGraph.versions(saved.first),
            restoreReplyId = ChatStateTransitions.restoreReplyId(saved.first),
            continuingReplyId = null,
            isGenerating = false,
            error = null,
            revealingReplyId = response?.id?.takeIf { result.segments.size > 1 && intervalMs > 0 },
            revealedSegmentCount = if (result.segments.size > 1 && intervalMs > 0) 1 else Int.MAX_VALUE,
        )
        if (response != null && completed) {
            revealJob = viewModelScope.launch {
                if (result.segments.size > 1 && intervalMs > 0) {
                    for (count in 2..result.segments.size) {
                        delay(intervalMs.toLong())
                        if (!isActive(request) || mutableState.value.revealingReplyId != response.id) return@launch
                        mutableState.value = mutableState.value.copy(revealedSegmentCount = count)
                    }
                    mutableState.value = mutableState.value.copy(revealingReplyId = null, revealedSegmentCount = Int.MAX_VALUE)
                }
                if (isActive(request) && mutableState.value.messages.any { it.id == response.id }) {
                    playReplyVoiceIfEnabled(request.characterId, result.text)
                }
            }
        }
    }

    /** 对话列表「载入记忆」：把整条对话按「用户/角色」格式追加为该角色的长期记忆。 */
    fun loadConversationAsMemory(characterId: String, characterName: String, conversationId: String) {
        viewModelScope.launch {
            val entry = withContext(Dispatchers.IO) {
                val conversation = history.loadConversation(characterId, conversationId) ?: return@withContext ""
                conversation.messages.joinToString("\n") { message ->
                    val who = if (message.role == "user") "用户" else characterName
                    "$who：${message.content}"
                }.trim()
            }
            if (entry.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    appendCharacterMemory(getApplication(), characterId, entry)
                }
            }
        }
    }

    /** 对话页「朗读」：用该角色当前音色合成并播放指定文本。 */
    fun replayMessage(characterId: String, text: String) {
        cancelReplyPresentation()
        val textValue = text.trim()
        if (textValue.isEmpty()) return
        val app = getApplication<Application>()
        val voice = VoiceSettings.load(app)
        if (!voice.isConfigured) return
        val sample = VoiceSamples.activeSampleFile(app, characterId) ?: return
        voiceJob = viewModelScope.launch {
            val wav = withContext(Dispatchers.IO) {
                runCatching {
                    VoiceCloneClient(voice.baseUrl, voice.model, voice.apiKey).synthesize(textValue, sample)
                }.getOrNull()
            }
            val audio = wav?.takeIf { it.isNotEmpty() }
            if (audio != null) VoicePlayer.play(app, audio)
        }
    }

    /** 回复完成后若开启「回复后播放语音」且 TTS/音色已配置，合成并播放（等待合成完成后播放）。 */
    private fun playReplyVoiceIfEnabled(characterId: String, text: String) {
        val app = getApplication<Application>()
        if (!loadReplyVoiceEnabled(app)) return
        val voice = VoiceSettings.load(app)
        if (!voice.isConfigured) return
        val sample = VoiceSamples.activeSampleFile(app, characterId) ?: return
        voiceJob?.cancel()
        voiceJob = viewModelScope.launch {
            val wav = withContext(Dispatchers.IO) {
                runCatching {
                    VoiceCloneClient(voice.baseUrl, voice.model, voice.apiKey).synthesize(text, sample)
                }.getOrNull()
            }
            val audio = wav?.takeIf { it.isNotEmpty() }
            if (audio != null) VoicePlayer.play(app, audio)
        }
    }

    private fun applySnapshot(characterId: String, snapshot: ChatHistorySnapshot) {
        lastFailedRequest = null
        mutableState.value = ChatStateTransitions.fromSnapshot(characterId, snapshot)
    }

    private fun launchTransition(block: suspend () -> Unit) {
        transitionJob?.cancel()
        transitionJob = viewModelScope.launch { block() }
    }

    private suspend fun <T> runIoCatching(block: () -> T): Result<T> = try {
        Result.success(withContext(Dispatchers.IO) { block() })
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Throwable) {
        Result.failure(error)
    }

    private suspend fun stopRequestAndJoin() {
        cancelReplyPresentation()
        requestJob?.cancelAndJoin()
    }

    private fun cancelReplyPresentation() {
        revealJob?.cancel()
        voiceJob?.cancel()
        VoicePlayer.stop()
        mutableState.value = mutableState.value.copy(revealingReplyId = null, revealedSegmentCount = Int.MAX_VALUE)
    }

    override fun onCleared() {
        cancelReplyPresentation()
        super.onCleared()
    }

    private fun isActive(request: RequestContext): Boolean = ChatStateTransitions.matchesConversation(
        mutableState.value,
        request.characterId,
        request.conversationId,
    )

    private suspend fun markUserMessageRead(characterId: String, conversationId: String, messageId: String?) {
        if (messageId == null) return
        val current = mutableState.value
        if (current.conversationId != conversationId) return
        val active = current.activeConversation ?: return
        if (active.nodes.none { it.id == messageId && !it.read }) return
        val updated = ChatBranchGraph.updateMessage(active, messageId) { it.copy(read = true) }
        mutableState.value = current.copy(messages = updated.messages, activeConversation = updated)
        withContext(Dispatchers.IO) {
            history.updateConversation(characterId, conversationId) {
                ChatBranchGraph.updateMessage(it, messageId) { message -> message.copy(read = true) }
            }
        }
    }

    private fun newMessage(role: String, content: String): ChatMessage = ChatMessage(
        id = UUID.randomUUID().toString(),
        role = role,
        content = content,
        timestamp = System.currentTimeMillis(),
        timeZoneId = ZoneId.systemDefault().id,
    )

    private data class FailedRequest(
        val characterId: String,
        val conversationId: String,
        val input: String,
    )

    private data class RequestContext(
        val characterId: String,
        val conversationId: String,
        val title: String,
        val updatedAt: Long,
        val conversation: ChatConversation,
        val continuation: ChatMessage? = null,
        val singlePart: Boolean = true,
        val route: LlmReplyRoute? = null,
    )

    companion object {
        const val ERROR_LLM_NOT_CONFIGURED = "LLM_NOT_CONFIGURED"
        const val ERROR_HISTORY_LOAD = "CHAT_HISTORY_LOAD_FAILED"
        const val ERROR_HISTORY_SAVE = "CHAT_HISTORY_SAVE_FAILED"
        const val ERROR_HISTORY_DELETE = "CHAT_HISTORY_DELETE_FAILED"
    }
}

internal object ChatStateTransitions {
    fun restoreReplyId(conversation: ChatConversation): String? {
        val leaf = conversation.messages.lastOrNull()?.takeIf { it.role == "user" } ?: return null
        val replies = conversation.nodes.filter { it.parentId == leaf.id && it.role == "assistant" }
        if (replies.isEmpty()) return null
        return conversation.preferredChildIds[leaf.id]?.takeIf { id -> replies.any { it.id == id } }
            ?: replies.maxByOrNull { it.timestamp }?.id
    }

    fun fromSnapshot(characterId: String, snapshot: ChatHistorySnapshot): ChatUiState =
        snapshot.activeConversation?.let { fromConversation(it, snapshot.conversations) }
            ?: newDraft(characterId, snapshot.conversations)

    fun fromConversation(
        conversation: ChatConversation,
        conversations: List<ChatConversationSummary>,
    ): ChatUiState = ChatUiState(
        characterId = conversation.characterId,
        conversationId = conversation.id,
        conversationTitle = conversation.title,
        conversations = conversations,
        messages = conversation.messages,
        activeConversation = conversation,
        versionPositions = ChatBranchGraph.versions(conversation),
        restoreReplyId = restoreReplyId(conversation),
        timeContextOverride = conversation.timeContextOverride,
    )

    fun newDraft(
        characterId: String,
        conversations: List<ChatConversationSummary>,
    ): ChatUiState = ChatUiState(
        characterId = characterId,
        conversations = conversations,
    )

    fun afterActiveDelete(
        characterId: String,
        conversations: List<ChatConversationSummary>,
        replacement: ChatConversation?,
    ): ChatUiState = replacement?.let { fromConversation(it, conversations) }
        ?: newDraft(characterId, conversations)

    fun matchesConversation(state: ChatUiState, characterId: String, conversationId: String): Boolean =
        state.characterId == characterId && state.conversationId == conversationId
}
