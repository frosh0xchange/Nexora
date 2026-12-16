package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AiMessage
import com.example.data.model.AiMode
import com.example.data.model.AiTone
import com.example.data.model.StudyFlashcard
import com.example.data.model.StudyGuideResult
import com.example.data.model.StudyQuizQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "NexoraAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_GEN_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class NexoraAiService {

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemInstructionText) }
    )

    private val studySchema = Schema.obj(
        properties = mapOf(
            "topicTitle" to Schema.string(description = "Concise title for the study guide"),
            "executiveSummary" to Schema.string(description = "Clear 2-4 sentence executive summary"),
            "keyTakeaways" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 bullet takeaways"
            ),
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Study flashcard question"),
                        "answer" to Schema.string(description = "Concise, accurate answer")
                    )
                ),
                description = "4 active-recall flashcards"
            ),
            "quizQuestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Multiple choice question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "4 concise answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0 to 3) of the correct option"),
                        "explanation" to Schema.string(description = "1-2 sentence explanation of why the answer is right")
                    )
                ),
                description = "4 multiple-choice quiz questions"
            )
        )
    )

    private fun studyConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studySchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStudyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = studyConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStudyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = studyConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val creativeImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_GEN_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChat(
        history: List<AiMessage>,
        userPrompt: String,
        mode: AiMode,
        tone: AiTone,
        onChunk: (String) -> Unit
    ): String {
        val sysPrompt = "${mode.systemHint} Adopt a ${tone.label} tone. Keep responses structured and easy to scan on mobile."
        val primary = createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysPrompt)
        val fallback = createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysPrompt)

        val chatHistory: List<Content> = history.takeLast(12).map { msg ->
            content(if (msg.role == "model") "model" else "user") { text(msg.text) }
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamWorkspacePrompt(
        systemPrompt: String,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        val primary = createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        return runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamMultimodalDocumentPrompt(
        systemPrompt: String,
        fileBytes: ByteArray,
        mimeType: String,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        val primary = createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)
        val promptContent = content {
            inlineData(bytes = fileBytes, mimeType = mimeType)
            text(userPrompt)
        }

        return runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateStudyGuide(topicOrNotes: String): StudyGuideResult {
        val prompt = """
            Create a focused study guide, 4 active-recall flashcards, and 4 multiple-choice quiz questions for the following topic or study notes:
            $topicOrNotes
        """.trimIndent()

        val jsonString = runWithFallback(primaryStudyModel, fallbackStudyModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty study guide.")
        }

        return parseStudyGuideJson(jsonString)
    }

    suspend fun generateCreativeImage(promptText: String): Bitmap {
        val clean = promptText.trim()
        require(clean.isNotEmpty()) { "Image prompt cannot be empty." }
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = creativeImageModel.generateContent(clean)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: throw IllegalStateException("Gemini did not return an image for this prompt.")
        }
    }

    companion object {
        fun parseStudyGuideJson(jsonString: String): StudyGuideResult {
            val cleaned = jsonString
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val root = SimpleJsonParser(cleaned).parseObject()
            val topicTitle = root.stringOrDefault("topicTitle", "Study Guide")
            val summary = root.stringOrDefault("executiveSummary", "")
            val takeaways = root.arrayOf("keyTakeaways")
                .mapNotNull { (it as? JsonNode.Str)?.value }
                .filter { it.isNotBlank() }

            val flashcards = root.arrayOf("flashcards").mapNotNull { node ->
                val obj = node as? JsonNode.Obj ?: return@mapNotNull null
                val q = obj.stringOrDefault("question", "")
                val a = obj.stringOrDefault("answer", "")
                if (q.isNotBlank() && a.isNotBlank()) StudyFlashcard(question = q, answer = a) else null
            }

            val quizQuestions = root.arrayOf("quizQuestions").mapNotNull { node ->
                val obj = node as? JsonNode.Obj ?: return@mapNotNull null
                val q = obj.stringOrDefault("question", "")
                val options = obj.arrayOf("options")
                    .mapNotNull { (it as? JsonNode.Str)?.value }
                    .filter { it.isNotBlank() }
                val rawIdx = obj.intOrDefault("correctIndex", 0)
                val safeIdx = if (options.isNotEmpty()) rawIdx.coerceIn(0, options.lastIndex) else 0
                val explanation = obj.stringOrDefault("explanation", "")
                if (q.isNotBlank() && options.size >= 2) {
                    StudyQuizQuestion(
                        question = q,
                        options = options,
                        correctIndex = safeIdx,
                        explanation = explanation
                    )
                } else {
                    null
                }
            }

            return StudyGuideResult(
                topicTitle = topicTitle,
                executiveSummary = summary,
                keyTakeaways = takeaways,
                flashcards = flashcards,
                quizQuestions = quizQuestions
            )
        }

        fun describeError(error: Throwable): String {
            if (error is TimeoutCancellationException || error is RequestTimeoutException) {
                return "Gemini took too long to respond. Check your connection and tap Retry."
            }
            if (error is QuotaExceededException) {
                return "Gemini rate limit reached right now. Wait a moment and tap Retry."
            }
            val chain = generateSequence(error) { it.cause }.toList()
            val combined = chain.joinToString(" | ") { it.message.orEmpty() }.lowercase()
            val hasNetworkFailure = chain.any {
                it is java.net.UnknownHostException ||
                    it is java.net.ConnectException ||
                    it is java.net.SocketTimeoutException
            } || "network" in combined || "unable to resolve host" in combined || "failed to connect" in combined

            return when {
                "app check" in combined || "403" in combined ->
                    "Firebase App Check verification failed (HTTP 403). Ensure the app was launched with valid App Check attestation or debug token."
                "billing" in combined || "blaze" in combined ->
                    "AI Image Generation requires the Firebase Blaze pay-as-you-go billing plan on project gen-lang-client-0344925692."
                hasNetworkFailure ->
                    "Network connection unavailable. Check internet access and tap Retry."
                "429" in combined || "quota" in combined || "rate limit" in combined ->
                    "Gemini API quota limit reached temporarily. Please retry in a few seconds."
                "503" in combined || "unavailable" in combined || "overloaded" in combined ->
                    "Gemini service is temporarily busy. Please tap Retry."
                else ->
                    error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Unable to reach Gemini AI right now."
            }
        }
    }
}

private sealed interface JsonNode {
    data class Obj(val entries: Map<String, JsonNode>) : JsonNode {
        fun stringOrDefault(key: String, default: String): String =
            (entries[key] as? Str)?.value ?: default

        fun intOrDefault(key: String, default: Int): Int =
            (entries[key] as? Num)?.value?.toIntOrNull() ?: default

        fun arrayOf(key: String): List<JsonNode> =
            (entries[key] as? Arr)?.items.orEmpty()
    }
    data class Arr(val items: List<JsonNode>) : JsonNode
    data class Str(val value: String) : JsonNode
    data class Num(val value: String) : JsonNode
    data class Bool(val value: Boolean) : JsonNode
    data object Null : JsonNode
}

private class SimpleJsonParser(private val input: String) {
    private var pos = 0

    fun parseObject(): JsonNode.Obj {
        skipWhitespace()
        val node = parseValue()
        return node as? JsonNode.Obj ?: JsonNode.Obj(emptyMap())
    }

    private fun parseValue(): JsonNode {
        skipWhitespace()
        if (pos >= input.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (input[pos]) {
            '{' -> parseObj()
            '[' -> parseArr()
            '"' -> JsonNode.Str(parseStr())
            't', 'f' -> parseBool()
            'n' -> parseNull()
            else -> parseNum()
        }
    }

    private fun parseObj(): JsonNode.Obj {
        pos++ // '{'
        val map = linkedMapOf<String, JsonNode>()
        skipWhitespace()
        if (pos < input.length && input[pos] == '}') {
            pos++
            return JsonNode.Obj(map)
        }
        while (pos < input.length) {
            skipWhitespace()
            val key = parseStr()
            skipWhitespace()
            if (pos < input.length && input[pos] == ':') pos++
            map[key] = parseValue()
            skipWhitespace()
            if (pos < input.length && input[pos] == ',') {
                pos++
            } else if (pos < input.length && input[pos] == '}') {
                pos++
                break
            } else {
                break
            }
        }
        return JsonNode.Obj(map)
    }

    private fun parseArr(): JsonNode.Arr {
        pos++ // '['
        val list = mutableListOf<JsonNode>()
        skipWhitespace()
        if (pos < input.length && input[pos] == ']') {
            pos++
            return JsonNode.Arr(list)
        }
        while (pos < input.length) {
            list += parseValue()
            skipWhitespace()
            if (pos < input.length && input[pos] == ',') {
                pos++
            } else if (pos < input.length && input[pos] == ']') {
                pos++
                break
            } else {
                break
            }
        }
        return JsonNode.Arr(list)
    }

    private fun parseStr(): String {
        if (input[pos] != '"') throw IllegalArgumentException("Expected '\"' at $pos")
        pos++
        val sb = StringBuilder()
        while (pos < input.length) {
            val c = input[pos++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= input.length) break
                    when (val esc = input[pos++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= input.length) {
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                }
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun parseBool(): JsonNode.Bool {
        return if (input.startsWith("true", pos)) {
            pos += 4
            JsonNode.Bool(true)
        } else {
            pos += 5
            JsonNode.Bool(false)
        }
    }

    private fun parseNull(): JsonNode.Null {
        pos += 4
        return JsonNode.Null
    }

    private fun parseNum(): JsonNode.Num {
        val start = pos
        while (pos < input.length && input[pos] in "0123456789.-+eE") {
            pos++
        }
        return JsonNode.Num(input.substring(start, pos))
    }

    private fun skipWhitespace() {
        while (pos < input.length && input[pos].isWhitespace()) {
            pos++
        }
    }
}
