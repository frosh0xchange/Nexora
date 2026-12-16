package com.example

import com.example.data.ai.NexoraAiService
import com.example.ui.components.MarkdownBlock
import com.example.ui.components.buildInlineMarkdownString
import com.example.ui.components.parseMarkdownBlocks
import com.example.ui.voice.splitSentencesForSpeech
import com.example.ui.voice.stripMarkdownForSpeech
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

class NexoraMarkdownAndAiErrorTest {

    @Test
    fun `parseMarkdownBlocks parses headings lists blockquotes and fenced code blocks`() {
        val sample = """
            # Architecture Overview
            Here is **Nexora Core** using `Firebase.ai`.

            - Secure App Check attestation
            1. Stream tokens cleanly

            > Keep keys off client bundles.

            ```kotlin
            fun greet() = "NEXORA"
            ```
        """.trimIndent()

        val blocks = parseMarkdownBlocks(sample)
        assertEquals(MarkdownBlock.Heading(1, "Architecture Overview"), blocks[0])
        assertEquals(MarkdownBlock.Paragraph("Here is **Nexora Core** using `Firebase.ai`."), blocks[1])
        assertEquals(MarkdownBlock.BulletItem("Secure App Check attestation"), blocks[2])
        assertEquals(MarkdownBlock.NumberedItem("1", "Stream tokens cleanly"), blocks[3])
        assertEquals(MarkdownBlock.Blockquote("Keep keys off client bundles."), blocks[4])
        assertEquals(MarkdownBlock.CodeBlock("kotlin", "fun greet() = \"NEXORA\""), blocks[5])
    }

    @Test
    fun `parseMarkdownBlocks handles partial unclosed code blocks during streaming`() {
        val partial = "```python\ndef hello():\n    return 42"
        val blocks = parseMarkdownBlocks(partial)
        assertEquals(1, blocks.size)
        assertEquals(MarkdownBlock.CodeBlock("python", "def hello():\n    return 42"), blocks[0])
    }

    @Test
    fun `buildInlineMarkdownString strips markers while keeping text`() {
        val annotated = buildInlineMarkdownString("Use **Gemini** with `Kotlin` and [Docs](https://example.com)")
        assertEquals("Use Gemini with  Kotlin  and Docs", annotated.text)
    }

    @Test
    fun `describeError translates network app check and quota errors clearly`() {
        val netMsg = NexoraAiService.describeError(UnknownHostException("Unable to resolve host"))
        assertTrue(netMsg.contains("Network connection unavailable"))

        val appCheckMsg = NexoraAiService.describeError(RuntimeException("HTTP 403 App Check token invalid"))
        assertTrue(appCheckMsg.contains("App Check verification failed"))

        val quotaMsg = NexoraAiService.describeError(RuntimeException("HTTP 429 resource exhausted quota"))
        assertTrue(quotaMsg.contains("quota limit reached"))

        val billingMsg = NexoraAiService.describeError(RuntimeException("This feature requires Firebase Blaze pay-as-you-go billing"))
        assertTrue(billingMsg.contains("Blaze"))
    }

    @Test
    fun `parseStudyGuideJson extracts flashcards and quiz questions accurately`() {
        val json = """
            {
              "topicTitle": "Raft Consensus",
              "executiveSummary": "Distributed consensus via leader election.",
              "keyTakeaways": ["Majority quorum", "Heartbeat timeouts"],
              "flashcards": [
                {"question": "What is a term?", "answer": "Logical clock epoch"}
              ],
              "quizQuestions": [
                {
                  "question": "Which role handles client writes in Raft?",
                  "options": ["Leader", "Follower", "Candidate", "Observer"],
                  "correctIndex": 0,
                  "explanation": "Raft channels writes through the elected leader."
                }
              ]
            }
        """.trimIndent()

        val result = NexoraAiService.parseStudyGuideJson(json)
        assertEquals("Raft Consensus", result.topicTitle)
        assertEquals(2, result.keyTakeaways.size)
        assertEquals(1, result.flashcards.size)
        assertEquals(1, result.quizQuestions.size)
        assertEquals(0, result.quizQuestions[0].correctIndex)
        assertEquals("Leader", result.quizQuestions[0].options[0])
    }

    @Test
    fun `voice markdown utilities strip code blocks and split sentences`() {
        val raw = "## Summary\nUse **Kotlin** `Flow`! ```kotlin\nval x = 1\n``` Check [Docs](https://nexora.one)."
        val clean = stripMarkdownForSpeech(raw)
        assertTrue(!clean.contains("```"))
        assertTrue(!clean.contains("##"))
        assertTrue(clean.contains("Code block omitted"))
        val sentences = splitSentencesForSpeech(raw)
        assertTrue(sentences.size >= 2)
    }
}

