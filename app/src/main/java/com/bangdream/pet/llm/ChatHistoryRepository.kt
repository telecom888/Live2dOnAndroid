package com.bangdream.pet.llm

import android.content.Context
import java.io.File
import java.io.InputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

class ChatHistoryRepository internal constructor(
    private val root: File,
) {
    constructor(context: Context) : this(File(context.filesDir, "chat_history"))

    /**
     * 会话摘要缓存：key 为文件绝对路径，命中条件为「文件未被修改」（mtime + 大小一致）。
     * 之前每次发消息都会重新解析该角色目录下的全部会话 JSON（含 base64 图片），
     * 会话越多越卡；这里只在文件真正变化时才重新解析。
     */
    private val summaryCache = object : LinkedHashMap<String, CachedSummary>(0, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedSummary>): Boolean =
            size > MAX_CACHED_SUMMARIES
    }

    private class CachedSummary(
        val lastModified: Long,
        val length: Long,
        val summary: ChatConversationSummary,
    )

    @Synchronized
    fun loadSnapshot(characterId: String): ChatHistorySnapshot {
        val conversations = listConversations(characterId)
        val requestedId = readActiveIds()[characterId]
        val selectedSummary = conversations.firstOrNull { it.id == requestedId } ?: conversations.firstOrNull()
        val selected = selectedSummary?.let { loadConversation(characterId, it.id) }
        if (selected?.id != requestedId) {
            runCatching { setActiveConversation(characterId, selected?.id) }
        }
        return ChatHistorySnapshot(conversations = conversations, activeConversation = selected)
    }

    @Synchronized
    fun listConversations(characterId: String): List<ChatConversationSummary> {
        ensureLegacyMigrated(characterId)
        val directory = characterDirectory(characterId)
        return directory.listFiles()
            ?.asSequence()
            ?.filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
            ?.mapNotNull { file -> cachedSummary(file, characterId) }
            ?.sortedWith(
                compareByDescending<ChatConversationSummary> { it.updatedAt }
                    .thenByDescending { it.createdAt }
                    .thenBy { it.id },
            )
            ?.toList()
            .orEmpty()
    }

    @Synchronized
    fun loadConversation(characterId: String, conversationId: String): ChatConversation? {
        ensureLegacyMigrated(characterId)
        val file = conversationFile(characterId, conversationId) ?: return null
        return readConversation(file, characterId)
    }

    @Synchronized
    fun saveConversation(conversation: ChatConversation): ChatConversation {
        val normalized = ChatBranchGraph.normalized(conversation.copy(
            title = conversation.title.ifBlank { titleFromMessages(conversation.messages) },
        ))
        val file = conversationFile(normalized.characterId, normalized.id)
            ?: throw IllegalArgumentException("Invalid conversation id")
        check(!archiveFile(file).exists()) { "Conversation is archived" }
        val payload = JSONObject()
            .put("schemaVersion", SCHEMA_VERSION)
            .put("id", normalized.id)
            .put("characterId", normalized.characterId)
            .put("title", normalized.title)
            .put("titleManual", normalized.titleManual)
            .put("createdAt", normalized.createdAt)
            .put("updatedAt", normalized.updatedAt)
            .put("timeContextOverride", normalized.timeContextOverride.name)
            .put("nodes", messagesToJson(normalized.nodes))
            .put("activeLeafId", normalized.activeLeafId)
            .put("preferredChildIds", JSONObject().apply {
                normalized.preferredChildIds.forEach { (parent, child) -> put(parent, child) }
            })
        writeAtomically(file, payload.toString())
        putSummary(file, normalized.toSummary())
        return normalized
    }

    @Synchronized
    fun updateConversation(characterId: String, conversationId: String, transform: (ChatConversation) -> ChatConversation): ChatConversation? {
        val current = loadConversation(characterId, conversationId) ?: return null
        return saveConversation(transform(current))
    }

    @Synchronized
    fun setActiveConversation(characterId: String, conversationId: String?) {
        val activeIds = readActiveIds().toMutableMap()
        if (conversationId == null) activeIds.remove(characterId) else activeIds[characterId] = conversationId
        val payload = JSONObject()
        activeIds.forEach { (id, activeConversationId) -> payload.put(id, activeConversationId) }
        writeAtomically(activeStateFile(), payload.toString())
    }

    @Synchronized
    fun renameConversation(characterId: String, conversationId: String, title: String): Boolean {
        val file = conversationFile(characterId, conversationId) ?: return false
        val conversation = readConversation(file, characterId) ?: return false
        saveConversation(
            conversation.copy(
                title = title.trim().takeIf(String::isNotBlank) ?: conversation.title,
                titleManual = title.isNotBlank(),
                updatedAt = System.currentTimeMillis(),
            )
        )
        return true
    }

    private fun archiveFile(file: File) = File(File(file.parentFile, "archive"), file.name)

    // Move the original file unchanged. Old readers only enumerate top-level JSON files.
    @Synchronized
    fun setArchived(characterId: String, conversationId: String, archived: Boolean) {
        val file = requireNotNull(conversationFile(characterId, conversationId))
        val archive = archiveFile(file)
        val source = if (archived) file else archive
        val target = if (archived) archive else file
        check(source.isFile && !target.exists())
        target.parentFile?.mkdirs()
        Files.move(source.toPath(), target.toPath())
        summaryCache.remove(source.absolutePath)
        summaryCache.remove(target.absolutePath)
        if (archived && readActiveIds()[characterId] == conversationId) {
            setActiveConversation(characterId, null)
        }
    }

    @Synchronized
    fun archivedConversations(): List<ChatConversationSummary> =
        File(root, "v2").listFiles().orEmpty().filter { it.isDirectory }.flatMap { dir ->
            File(dir, "archive").listFiles().orEmpty().filter { it.isFile && it.extension == "json" }
                .mapNotNull { file ->
                    val payload = runCatching { JSONObject(file.readText()) }.getOrNull() ?: return@mapNotNull null
                    val id = payload.optString("characterId")
                    if (safeCharacterId(id) != dir.name) return@mapNotNull null
                    readConversation(file, id, payload)?.toSummary()
                }
        }.sortedByDescending { it.updatedAt }

    @Synchronized
    fun exportConversation(characterId: String, conversationId: String, output: java.io.OutputStream) {
        val file = requireNotNull(conversationFile(characterId, conversationId))
        check(file.isFile)
        file.inputStream().use { it.copyTo(output) }
    }

    fun importConversation(characterId: String, input: InputStream): ChatConversation {
        // Document providers may not report a size. Bound the read before building the JSON tree.
        val text = input.bufferedReader().use { reader ->
            val buffer = CharArray(8192)
            buildString {
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    require(length + count <= MAX_IMPORT_CHARS)
                    append(buffer, 0, count)
                }
            }
        }
        val tokens = org.json.JSONTokener(text.removePrefix("\uFEFF"))
        val payload = tokens.nextValue() as JSONObject
        require(tokens.nextClean() == '\u0000')
        require(payload.optInt("schemaVersion", 2) in 2..SCHEMA_VERSION)
        val nodes = payload.optJSONArray("nodes")
        val items = nodes ?: payload.getJSONArray("messages")
        require(items.length() > 0)
        val ids = mutableSetOf<String>()
        for (index in 0 until items.length()) {
            val item = items.getJSONObject(index)
            require(item.get("content") is String)
            if (nodes != null) {
                // Exported branches are stored in insertion order, parents before children.
                require(!item.has("parentId") || item.getString("parentId") in ids)
            }
            val id = item.getString("id")
            require(id.isNotBlank() && id != "__root__" && ids.add(id))
        }
        if (nodes != null) require(payload.getString("activeLeafId") in ids)
        val now = System.currentTimeMillis()
        val conversation = decodeConversation(payload, characterId, UUID.randomUUID().toString(), now)
        require(conversation.nodes.all { message ->
            message.role in CHAT_ROLES && message.requestHistory.all { it.role in CHAT_ROLES }
        })
        return saveConversation(conversation.copy(updatedAt = now))
    }

    @Synchronized
    fun deleteConversation(characterId: String, conversationId: String): Boolean {
        val file = conversationFile(characterId, conversationId) ?: return false
        val deleted = !file.exists() || file.delete()
        if (deleted) summaryCache.remove(file.absolutePath)
        if (deleted && readActiveIds()[characterId] == conversationId) {
            setActiveConversation(characterId, null)
        }
        return deleted
    }

    @Synchronized
    fun clearCharacter(characterId: String) {
        val legacy = legacyFile(characterId)
        check(!legacy.exists() || legacy.delete()) { "Cannot delete legacy chat history" }
        val directory = characterDirectory(characterId)
        check(!directory.exists() || directory.deleteRecursively()) { "Cannot delete character chat history" }
        summaryCache.keys.removeAll { it.startsWith(directory.absolutePath) }
        setActiveConversation(characterId, null)
    }

    @Synchronized
    fun clearAll() {
        check(!root.exists() || root.deleteRecursively()) { "Cannot delete chat history" }
        summaryCache.clear()
    }

    /** 命中缓存则直接返回摘要，否则解析文件并写入缓存。 */
    private fun cachedSummary(file: File, characterId: String): ChatConversationSummary? {
        val path = file.absolutePath
        val lastModified = file.lastModified()
        val length = file.length()
        summaryCache[path]?.let { cached ->
            if (cached.lastModified == lastModified && cached.length == length) return cached.summary
        }
        val summary = readConversation(file, characterId)?.toSummary()
        if (summary == null) {
            summaryCache.remove(path)
            return null
        }
        summaryCache[path] = CachedSummary(lastModified, length, summary)
        return summary
    }

    private fun putSummary(file: File, summary: ChatConversationSummary) {
        summaryCache[file.absolutePath] = CachedSummary(file.lastModified(), file.length(), summary)
    }

    private fun ensureLegacyMigrated(characterId: String) {
        val legacy = legacyFile(characterId)
        if (!legacy.isFile) return
        val messages = readLegacyMessages(legacy, characterId) ?: return
        if (messages.isEmpty()) {
            legacy.delete()
            return
        }

        val migratedFile = conversationFile(characterId, LEGACY_CONVERSATION_ID) ?: return
        if (readConversation(migratedFile, characterId) == null) {
            val validTimestamps = messages.map(ChatMessage::timestamp).filter { it > 0L }
            val fallbackTimestamp = legacy.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
            val conversation = ChatConversation(
                id = LEGACY_CONVERSATION_ID,
                characterId = characterId,
                title = titleFromMessages(messages),
                createdAt = validTimestamps.firstOrNull() ?: fallbackTimestamp,
                updatedAt = validTimestamps.lastOrNull() ?: fallbackTimestamp,
                messages = messages,
                titleManual = false,
            )
            saveConversation(conversation)
        }
        if (readActiveIds()[characterId] == null) {
            runCatching { setActiveConversation(characterId, LEGACY_CONVERSATION_ID) }
        }
        if (migratedFile.isFile && readConversation(migratedFile, characterId) != null) legacy.delete()
    }

    private fun readLegacyMessages(file: File, characterId: String): List<ChatMessage>? = runCatching {
        val array = JSONArray(file.readText())
        parseMessages(array, characterId)
    }.getOrNull()

    private fun readConversation(file: File, expectedCharacterId: String, parsed: JSONObject? = null): ChatConversation? = runCatching {
        if (!file.isFile) return@runCatching null
        val payload = parsed ?: JSONObject(file.readText())
        if (payload.optInt("schemaVersion", 2) > SCHEMA_VERSION) return@runCatching null
        val characterId = payload.optString("characterId", expectedCharacterId)
        if (characterId != expectedCharacterId) return@runCatching null
        val id = payload.optString("id", file.nameWithoutExtension)
        if (!VALID_CONVERSATION_ID.matches(id) || id != file.nameWithoutExtension) return@runCatching null
        decodeConversation(payload, characterId, id, file.lastModified().coerceAtLeast(0L))
    }.getOrNull()

    private fun decodeConversation(payload: JSONObject, characterId: String, id: String, fallbackTimestamp: Long): ChatConversation {
        val messages = parseMessages(payload.optJSONArray("messages") ?: JSONArray(), id)
        val nodes = payload.optJSONArray("nodes")?.let { parseMessages(it, id) }.orEmpty()
        val preferred = buildMap {
            val json = payload.optJSONObject("preferredChildIds") ?: JSONObject()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                json.optString(key).takeIf(String::isNotBlank)?.let { put(key, it) }
            }
        }
        val createdAt = payload.optLong("createdAt", fallbackTimestamp)
        val updatedAt = payload.optLong("updatedAt", createdAt)
        return ChatBranchGraph.normalized(ChatConversation(
            id = id,
            characterId = characterId,
            title = payload.optString("title").ifBlank { titleFromMessages(messages) },
            createdAt = createdAt,
            updatedAt = updatedAt,
            messages = messages,
            timeContextOverride = runCatching {
                TimeContextOverride.valueOf(payload.optString("timeContextOverride", "INHERIT"))
            }.getOrDefault(TimeContextOverride.INHERIT),
            nodes = nodes,
            activeLeafId = payload.optString("activeLeafId").takeIf(String::isNotBlank),
            preferredChildIds = preferred,
            titleManual = payload.optBoolean("titleManual", payload.optString("title") != titleFromMessages(messages)),
        ))
    }

    private fun parseMessages(array: JSONArray, fallbackPrefix: String): List<ChatMessage> = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            add(
                ChatMessage(
                    id = item.optString("id", "$fallbackPrefix-$index"),
                    role = item.optString("role", "user"),
                    content = item.optString("content"),
                    reasoning = item.optString("reasoning").takeIf(String::isNotEmpty),
                    timestamp = item.optLong("timestamp", 0L),
                    images = item.optJSONArray("images")
                        ?.let { array -> buildList { for (i in 0 until array.length()) add(array.optString(i)) } }
                        .orEmpty(),
                    read = item.optBoolean("read", false),
                    timeContextEnabled = item.optBoolean("timeContextEnabled", false),
                    timeZoneId = item.optString("timeZoneId").takeIf(String::isNotBlank),
                    parentId = item.optString("parentId").takeIf(String::isNotBlank),
                    segments = item.optJSONArray("segments")?.let { parts ->
                        buildList { for (i in 0 until parts.length()) parts.optString(i).takeIf(String::isNotBlank)?.let { add(it) } }
                    }.orEmpty(),
                    incomplete = item.optBoolean("incomplete", false),
                    continuationRoute = LlmReplyRoute.fromJson(item.optJSONObject("continuationRoute")),
                    recollection = Recollection.fromJson(item.optJSONObject("recollection")),
                    requestHistory = item.optJSONArray("requestHistory")?.let { turns ->
                        buildList {
                            for (i in 0 until turns.length()) {
                                val turn = turns.getJSONObject(i)
                                add(ChatRequestTurn(turn.getString("role"), turn.getString("content")))
                            }
                        }
                    }.orEmpty(),
                ),
            )
        }
    }

    private fun messagesToJson(messages: List<ChatMessage>): JSONArray = JSONArray().apply {
        messages.forEach { message ->
            put(
                JSONObject()
                    .put("id", message.id)
                    .put("role", message.role)
                    .put("content", message.content)
                    .put("reasoning", message.reasoning)
                    .put("timestamp", message.timestamp)
                    .put("images", JSONArray().apply { message.images.forEach { put(it) } })
                    .put("read", message.read)
                    .put("timeContextEnabled", message.timeContextEnabled)
                    .put("timeZoneId", message.timeZoneId)
                    .put("parentId", message.parentId)
                    .put("segments", JSONArray(message.segments))
                    .put("incomplete", message.incomplete)
                    .put("continuationRoute", message.continuationRoute?.toJson())
                    .put("recollection", message.recollection?.toJson())
                    .put("requestHistory", JSONArray().apply {
                        message.requestHistory.forEach { turn ->
                            put(JSONObject().put("role", turn.role).put("content", turn.content))
                        }
                    }),
            )
        }
    }

    private fun ChatConversation.toSummary(): ChatConversationSummary = ChatConversationSummary(
        id = id,
        characterId = characterId,
        title = title.ifBlank { titleFromMessages(messages) },
        preview = messages.lastOrNull { it.content.isNotBlank() }
            ?.content
            ?.let { compactAndTruncate(it, PREVIEW_MAX_CODE_POINTS) }
            .orEmpty(),
        searchableContent = messages.joinToString("\n") { it.content }.trim(),
        createdAt = createdAt,
        updatedAt = updatedAt,
        messageCount = messages.size,
    )

    private fun readActiveIds(): Map<String, String> = runCatching {
        val file = activeStateFile()
        if (!file.isFile) return@runCatching emptyMap()
        val payload = JSONObject(file.readText())
        buildMap {
            val keys = payload.keys()
            while (keys.hasNext()) {
                val characterId = keys.next()
                payload.optString(characterId).takeIf(String::isNotBlank)?.let { put(characterId, it) }
            }
        }
    }.getOrDefault(emptyMap())

    private fun writeAtomically(file: File, text: String) {
        val directory = file.parentFile ?: throw IllegalStateException("History file has no parent")
        check(directory.exists() || directory.mkdirs()) { "Cannot create chat history directory" }
        val temp = File(directory, "${file.name}.${UUID.randomUUID()}.tmp")
        try {
            temp.writeText(text)
            try {
                Files.move(
                    temp.toPath(),
                    file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            temp.delete()
        }
    }

    private fun legacyFile(characterId: String): File = File(root, "${safeCharacterId(characterId)}.json")

    private fun characterDirectory(characterId: String): File = File(File(root, "v2"), safeCharacterId(characterId))

    private fun activeStateFile(): File = File(File(root, "v2"), "_active.json")

    private fun conversationFile(characterId: String, conversationId: String): File? {
        if (!VALID_CONVERSATION_ID.matches(conversationId)) return null
        return File(characterDirectory(characterId), "$conversationId.json")
    }

    private fun safeCharacterId(characterId: String): String =
        characterId.replace(Regex("[^A-Za-z0-9_.-]"), "_")

    companion object {
        private const val SCHEMA_VERSION = 5
        private const val MAX_IMPORT_CHARS = 16_000_000
        private val CHAT_ROLES = setOf("user", "assistant")
        private const val MAX_CACHED_SUMMARIES = 256
        private const val LEGACY_CONVERSATION_ID = "legacy"
        private const val TITLE_MAX_CODE_POINTS = 32
        private const val PREVIEW_MAX_CODE_POINTS = 64
        private val VALID_CONVERSATION_ID = Regex("[A-Za-z0-9_.-]+")
        private val WHITESPACE = Regex("\\s+")

        fun titleFromMessages(messages: List<ChatMessage>): String {
            val source = messages.firstOrNull { it.role == "user" && it.content.isNotBlank() }
                ?: messages.firstOrNull { it.content.isNotBlank() }
            return source?.content?.let { compactAndTruncate(it, TITLE_MAX_CODE_POINTS) }.orEmpty()
        }

        fun titleFromFirstMessage(content: String): String = compactAndTruncate(content, TITLE_MAX_CODE_POINTS)

        private fun compactAndTruncate(content: String, maxCodePoints: Int): String {
            val compact = WHITESPACE.replace(content.trim(), " ")
            var end = 0
            var codePoints = 0
            while (end < compact.length && codePoints < maxCodePoints) {
                val current = compact[end]
                end += if (
                    current.isHighSurrogate() &&
                    end + 1 < compact.length &&
                    compact[end + 1].isLowSurrogate()
                ) {
                    2
                } else {
                    1
                }
                codePoints += 1
            }
            if (end == compact.length) return compact
            return compact.substring(0, end).trimEnd() + "…"
        }
    }
}
