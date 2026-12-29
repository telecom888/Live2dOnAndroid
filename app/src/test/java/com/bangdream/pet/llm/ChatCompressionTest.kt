package com.bangdream.pet.llm

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ChatCompressionTest {
    @get:Rule val temp = TemporaryFolder()
    private val friday = Instant.parse("2026-12-24T17:30:00Z").toEpochMilli()
    private val question = ChatMessage("q", "user", "立希告诉我，前天爱音给素世送了花。", friday,
        reasoning = "private reasoning", timeZoneId = "Asia/Shanghai")
    private val answer = ChatMessage("a", "assistant", "素世笑了吗？", friday, timeZoneId = "Asia/Shanghai")
    private val diary = "星期五我听说，周三爱音给素世送了花。"
    private val entry = Recollection(diary, listOf(1), friday, 42)
    private val base = ChatBranchGraph.normalized(ChatConversation("session", "tomori", "花", friday, friday,
        listOf(question, answer.copy(recollection = entry))))

    @Test fun compressTwiceUsesOriginalSpeakerAndCalendarButDoesNotResendEvidenceDuringChat() = runBlocking {
        val first = ChatCompression.summarize(listOf(question, answer), "灯", "人设", LlmSettings()) { turns ->
            assertTrue(turns.first().second.startsWith("人设"))
            val input = turns.last().second
            assertTrue(input.contains("2026-12-25 星期五"))
            assertTrue(input.contains("前天=2026-12-23 星期三"))
            assertTrue(input.contains("对方 \"立希告诉我"))
            assertTrue(input.contains("我（灯）"))
            assertFalse(input.contains("private reasoning"))
            """{"diary":"$diary","sources":[1,1,0,404]}"""
        }
        assertEquals(listOf(1), first.sources)
        val saturday = friday + 86400000L
        val next = listOf(question, answer.copy(recollection = first),
            question.copy(id = "q2", timestamp = saturday, content = "素世很喜欢那束花"),
            answer.copy(id = "a2", timestamp = saturday, content = "真好。"))
        val second = ChatCompression.summarize(next, "灯", "人设", LlmSettings()) { turns ->
            val input = turns.last().second
            assertTrue(input.contains(diary))
            assertTrue(input.contains(question.content))
            assertFalse(input.contains(answer.content))
            assertTrue(input.contains("2026-12-26 星期六"))
            assertTrue(input.contains("素世很喜欢那束花"))
            """{"diary":"我周六听说素世很喜欢周三爱音送的花。","sources":[1,3]}"""
        }
        val path = next.dropLast(1) + next.last().copy(recollection = second) + question.copy(id = "q3", content = "晚安")
        val chat = ChatCompression.requestMessages(path)
        val wire = LlmChatClient().messagesToJsonArray("人设和长期记忆", chat)
        assertEquals("人设和长期记忆", wire.getJSONObject(0).getString("content"))
        assertEquals(second.diary, wire.getJSONObject(2).getString("content"))
        assertEquals("晚安", wire.getJSONObject(3).getString("content"))
        assertFalse(wire.toString().contains(question.content))
        assertFalse(wire.toString().contains(diary))
        assertEquals(5, path.size)
        assertEquals(-1, ChatCompression.boundary(path))
    }

    @Test fun editingOrRegeneratingBeforeCheckpointCannotLeakAnotherBranch() {
        val alternative = ChatBranchGraph.append(base, answer.copy(id = "alternate", content = "另一个回答"), "q")
        assertEquals(alternative.messages, ChatCompression.requestMessages(alternative.messages))
        val original = ChatBranchGraph.select(alternative, "a")
        assertEquals(diary, ChatCompression.requestMessages(original.messages).last().content)
        val retry = ChatBranchGraph.truncateAt(original, "q")
        assertEquals(listOf("q"), ChatCompression.requestMessages(retry.messages).map { it.id })
        val edit = ChatBranchGraph.append(original, question.copy(id = "edit"), null)
        assertEquals(edit.messages, ChatCompression.requestMessages(edit.messages))
    }

    @Test fun incompleteTurnStaysOutsideDiaryAndMalformedResultIsRejected() = runBlocking {
        val partial = listOf(question, answer, question.copy(id = "q2"), answer.copy(id = "a2", incomplete = true))
        assertEquals(1, ChatCompression.boundary(partial))
        val result = runCatching {
            ChatCompression.summarize(partial, "灯", "人设", LlmSettings()) { """{"diary":" """ }
        }
        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals(partial, ChatCompression.requestMessages(partial))
    }

    @Test fun importCreatesIndependentCopiesWithBranchesAndDiaryInSelectedCharacter() {
        val repo = ChatHistoryRepository(temp.root)
        val alternative = ChatBranchGraph.append(base, answer.copy(id = "alternate"), "q")
        val original = repo.saveConversation(ChatBranchGraph.select(alternative, "a"))
        repo.setActiveConversation("tomori", "session")
        val bytes = ByteArrayOutputStream().also { repo.exportConversation("tomori", "session", it) }.toByteArray()
        val copy = repo.importConversation("tomori", bytes.inputStream())
        val other = repo.importConversation("ran", bytes.inputStream())
        val reopened = ChatHistoryRepository(temp.root)
        assertNotEquals(original.id, copy.id)
        assertEquals(2, reopened.listConversations("tomori").size)
        assertEquals(original, reopened.loadSnapshot("tomori").activeConversation)
        assertEquals(original.copy(id = other.id, characterId = "ran", updatedAt = other.updatedAt),
            reopened.loadConversation("ran", other.id))
    }

    @Test fun archiveAndRestoreKeepAllBranchesAndExportIdenticalJsonAcrossRestart() {
        val repo = ChatHistoryRepository(temp.root)
        val alternative = ChatBranchGraph.append(base, answer.copy(id = "alternate"), "q")
        val original = repo.saveConversation(ChatBranchGraph.select(alternative, "a"))
        repo.setActiveConversation("tomori", "session")
        fun bytes(history: ChatHistoryRepository) = ByteArrayOutputStream().also {
            history.exportConversation("tomori", "session", it)
        }.toByteArray()
        val export = bytes(repo)
        val json = JSONObject(export.toString(Charsets.UTF_8))
        assertEquals(3, json.getJSONArray("nodes").length())
        assertEquals("a", json.getString("activeLeafId"))
        repo.setArchived("tomori", "session", true)
        val reopened = ChatHistoryRepository(temp.root)
        assertTrue(reopened.listConversations("tomori").isEmpty())
        assertNull(reopened.loadSnapshot("tomori").activeConversation)
        assertTrue(runCatching { repo.saveConversation(original) }.isFailure)
        assertEquals("session", reopened.archivedConversations().single().id)
        reopened.setArchived("tomori", "session", false)
        assertTrue(reopened.archivedConversations().isEmpty())
        assertEquals(original, reopened.loadSnapshot("tomori").activeConversation)
        assertArrayEquals(export, bytes(reopened))
    }

    @Test fun longHistoryBatchesCarryForwardTheDiaryAndNeverGuessUnknownDates() = runBlocking {
        var calls = 0
        val messages = listOf(question.copy(timestamp = 0, content = "长".repeat(6000)), answer)
        val entry = ChatCompression.summarize(messages, "灯", "人设", LlmSettings(contextTokens = 8192)) { turns ->
            val input = turns.last().second
            if (calls++ == 0) {
                assertTrue(input.contains("发送时间未知"))
                assertFalse(input.contains(answer.content))
                """{"diary":"我记得那天的事。","sources":[1]}"""
            } else {
                assertTrue(input.contains("我记得那天的事。"))
                assertTrue(input.contains(answer.content))
                assertFalse(input.contains("长".repeat(6000)))
                """{"diary":"我还想知道她有没有笑。","sources":[1,2]}"""
            }
        }
        assertEquals(2, calls)
        assertEquals(listOf(2), entry.sources)
        assertEquals("我还想知道她有没有笑。", entry.diary)
    }

    @Test fun archivingActiveChatSelectsAnotherAndDoesNotAffectOtherCharacters() {
        val repo = ChatHistoryRepository(temp.root)
        repo.saveConversation(base)
        repo.saveConversation(base.copy(id = "other"))
        repo.saveConversation(base.copy(characterId = "anon"))
        repo.setActiveConversation("tomori", "session")
        repo.setArchived("tomori", "session", true)
        assertEquals("other", repo.loadSnapshot("tomori").activeConversation?.id)
        assertEquals("session", repo.loadSnapshot("anon").activeConversation?.id)
        repo.setArchived("tomori", "session", false)
        assertEquals("other", repo.loadSnapshot("tomori").activeConversation?.id)
    }
}
