package com.bangdream.pet.chat

import android.content.Context
import com.bangdream.pet.data.ModelChoice
import com.bangdream.pet.llm.AssistantReplyDecoder
import com.bangdream.pet.llm.ChatBranchGraph
import com.bangdream.pet.ChatDisplayPreferences
import com.bangdream.pet.I18n
import com.bangdream.pet.loadBubbleEnabled
import com.bangdream.pet.llm.ChatConversation
import com.bangdream.pet.llm.ChatHistoryRepository
import com.bangdream.pet.llm.ChatCompression
import com.bangdream.pet.llm.ChatMessage
import com.bangdream.pet.llm.CharacterPromptRepository
import com.bangdream.pet.llm.LlmChatClient
import com.bangdream.pet.llm.LlmSettings
import com.bangdream.pet.llm.LlmStreamEvent
import com.bangdream.pet.llm.StreamDisplayPublisher
import com.bangdream.pet.llm.llmFailureMessage
import com.bangdream.pet.VoiceSettings
import com.bangdream.pet.loadCharacterCustomPrompt
import com.bangdream.pet.loadCharacterMemory
import com.bangdream.pet.voice.VoicePlayer
import com.bangdream.pet.voice.VoiceCloneClient
import com.bangdream.pet.voice.VoiceSamples
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

data class WallpaperChatResult(
    val text: String,
    val actionTag: String?,
    val error: String? = null,
    val ttsSpoken: Boolean = false,
    val segments: List<String> = emptyList(),
)

/**
 * 壁纸聊天引擎使用全局默认模型，
 * 支持 thinking 开关、每角色多会话历史、动作标签 [动作]。
 */
class WallpaperChatEngine(private val context: Context) {
    private val history = ChatHistoryRepository(context)
    private val prompts = CharacterPromptRepository(context)
    private val client = LlmChatClient()

    suspend fun send(
        model: ModelChoice,
        userText: String,
        onStreaming: (String) -> Unit,
    ): WallpaperChatResult {
        val settings = LlmSettings.load(context)
        val display = ChatDisplayPreferences.load(context)
        if (!settings.isConfigured) {
            return WallpaperChatResult("", null, I18n.t("chat_not_configured"))
        }
        val characterId = model.characterId
        val prompt = prompts.buildSystemPrompt(model)
        val customPrompt = loadCharacterCustomPrompt(context, model.characterId)
        val memory = loadCharacterMemory(context, model.characterId)
        val baseText = customPrompt?.takeIf(String::isNotBlank) ?: prompt.text
        val systemText = AssistantReplyDecoder.systemPrompt(if (memory.isBlank()) {
            baseText
        } else {
            "$baseText\n\n【长期记忆】以下是你已经记住的内容，请在交流中自然地运用，不要向用户解释或提及记忆本身：\n$memory"
        }, display.multiPartReplies)
        val snapshot = history.loadSnapshot(characterId)
        val active = snapshot.activeConversation
        val now = System.currentTimeMillis()
        val userMessage = ChatMessage(UUID.randomUUID().toString(), "user", userText, now,
            timeZoneId = java.time.ZoneId.systemDefault().id)
        val baseMessages = ChatCompression.requestMessages(active?.messages.orEmpty())

        val parser = AssistantReplyDecoder(prompt.allowedActionTags, display.multiPartReplies)
        val publisher = StreamDisplayPublisher(CoroutineScope(coroutineContext), display.sseBlockOutput, publish = onStreaming)
        var error: String? = null
        try {
            client.streamCompletion(settings, systemText, baseMessages + userMessage).collect { event ->
                coroutineContext.ensureActive()
                when (event) {
                    is LlmStreamEvent.Reasoning -> Unit
                    is LlmStreamEvent.Content -> {
                        // 只把增量 delta 交给 parser（parser 内部会累积），
                        // 传全量文本会导致 A/AB/ABC/ABCD 式重复累积。
                        val visible = parser.consume(event.text)
                        if (!display.multiPartReplies) publisher.submit(visible)
                    }
                    LlmStreamEvent.ReasoningStarted -> Unit
                }
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (throwable: Throwable) {
            error = llmFailureMessage(throwable, settings)
        } finally {
            publisher.flush()
        }

        val parsed = if (error == null) runCatching { parser.finish() }.getOrElse {
            error = I18n.t("chat_reply_format_invalid")
            AssistantReplyDecoder.Result("", emptyList(), null)
        } else AssistantReplyDecoder.Result("", emptyList(), null)
        if (parsed.text.isBlank() && error == null) error = "模型返回为空"

        if (error == null) {
            val assistantMessage = ChatMessage(
                UUID.randomUUID().toString(),
                "assistant",
                parsed.text,
                System.currentTimeMillis(),
                segments = parsed.segments,
                timeZoneId = java.time.ZoneId.systemDefault().id,
            )
            val base = active ?: ChatConversation(
                id = UUID.randomUUID().toString(),
                characterId = characterId,
                title = userText.take(24),
                createdAt = now,
                updatedAt = System.currentTimeMillis(),
                messages = emptyList(),
            )
            fun appendReply(latest: ChatConversation) =
                ChatBranchGraph.append(ChatBranchGraph.append(latest, userMessage, base.activeLeafId), assistantMessage)
                    .copy(updatedAt = System.currentTimeMillis())
            withContext(Dispatchers.IO) {
                if (active == null) {
                    history.saveConversation(appendReply(base))
                    history.setActiveConversation(characterId, base.id)
                } else {
                    history.updateConversation(characterId, active.id, ::appendReply)
                }
            }
            if (parsed.segments.isNotEmpty()) {
                if (loadBubbleEnabled(context)) WallpaperBubbleService.show(context, parsed.segments, display.multiPartIntervalMs)
                try {
                    parsed.segments.forEachIndexed { index, _ ->
                        if (index > 0) delay(display.multiPartIntervalMs.toLong())
                        onStreaming(parsed.segments.take(index + 1).joinToString("\n"))
                    }
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    WallpaperBubbleService.hide(context)
                    throw cancelled
                }
            }
        }

        var ttsSpoken = false
        if (error == null && parsed.text.isNotBlank()) {
            ttsSpoken = speak(characterId, parsed.text)
        }
        return WallpaperChatResult(parsed.text, parsed.action, error, ttsSpoken, parsed.segments)
    }

    private suspend fun speak(characterId: String, text: String): Boolean {
        val settings = VoiceSettings.load(context)
        if (!settings.isConfigured) return false
        val sample = VoiceSamples.activeSampleFile(context, characterId) ?: return false
        val wav = withContext(Dispatchers.IO) {
            VoiceCloneClient(settings.baseUrl, settings.model, settings.apiKey).synthesize(text, sample)
        } ?: return false
        return VoicePlayer.play(context.applicationContext, wav)
    }
}
