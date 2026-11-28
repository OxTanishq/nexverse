package com.example.data.firebase

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import com.example.data.model.SafetyValidator
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private const val TAG = "AiStudioService"
private const val AI_TIMEOUT_MS = 60_000L

data class VideoStoryboardResult(
    val title: String,
    val logline: String,
    val aspectRatio: String,
    val durationSeconds: Int,
    val scenes: List<String>,
    val cameraDirections: String
)

data class Model3DBlueprintResult(
    val objectName: String,
    val geometryStyle: String,
    val primaryColorHex: String,
    val accentColorHex: String,
    val vertexComplexity: String,
    val materialNotes: String,
    val animationHint: String
)

interface AiService {
    fun streamWriting(
        writingType: String,
        topic: String,
        tone: String
    ): Flow<String>

    suspend fun enhanceContent(
        mode: String,
        sourceText: String,
        targetLanguage: String = "English"
    ): Result<String>

    suspend fun generateImage(
        prompt: String,
        style: String,
        aspectRatioLabel: String
    ): Result<Bitmap>

    suspend fun generateAvatar(
        description: String,
        clothingStyle: String,
        backgroundStyle: String
    ): Result<Bitmap>

    suspend fun generateVideoStoryboard(
        prompt: String,
        aspectRatioLabel: String,
        sourceBitmap: Bitmap? = null
    ): Result<VideoStoryboardResult>

    suspend fun generate3DBlueprint(
        prompt: String
    ): Result<Model3DBlueprintResult>

    suspend fun generateCharacterPost(
        characterName: String,
        personality: String,
        category: String,
        language: String,
        topicHint: String
    ): Result<Pair<String, List<String>>>

    suspend fun replyAsAiCharacter(
        characterName: String,
        personality: String,
        category: String,
        userMessage: String,
        minorUser: Boolean
    ): Result<String>
}

class FirebaseAiLogicService : AiService {

    private val flashModel by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    private val videoStoryboardModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Short cinematic title"),
                "logline" to Schema.string("One-sentence summary"),
                "durationSeconds" to Schema.integer("Estimated duration between 4 and 15 seconds"),
                "scenes" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 5 sequential shot descriptions"
                ),
                "cameraDirections" to Schema.string("Camera movement and lighting guidance")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val model3DBlueprintModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "objectName" to Schema.string("Name of the 3D asset"),
                "geometryStyle" to Schema.string("Orbital, Polyhedral, Toroidal, Architectural, or Mech"),
                "primaryColorHex" to Schema.string("Hex color such as #8B5CF6"),
                "accentColorHex" to Schema.string("Hex color such as #06B6D4"),
                "vertexComplexity" to Schema.string("Low-poly, Mid-poly, or High-subdivision"),
                "materialNotes" to Schema.string("Shader, roughness, and glassmorphism surface notes"),
                "animationHint" to Schema.string("Suggested orbital or rotation animation")
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val characterPostModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "caption" to Schema.string("Original social post caption under 400 characters"),
                "hashtags" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 5 short hashtags without # symbol"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val defaultImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val landscape16x9ImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .build()
            }
        )
    }

    override fun streamWriting(
        writingType: String,
        topic: String,
        tone: String
    ): Flow<String> = flow {
        require(topic.isNotBlank()) { "Please enter a topic or brief." }
        if (SafetyValidator.containsProhibitedAiCompanionship(topic)) {
            throw IllegalArgumentException("Content violates NexVerse AI safety guidelines.")
        }
        val prompt = """
            You are NEXVERSE AI Writing Assistant.
            Task: Create a $writingType.
            Tone: $tone.
            Topic / Brief: $topic
            Requirements: Keep it polished, authentic, engaging, and ready to publish on a modern creative social platform. Include 3-5 relevant hashtags at the end if appropriate. Do not include meta commentary.
        """.trimIndent()

        val accumulated = StringBuilder()
        withTimeout(AI_TIMEOUT_MS) {
            flashModel.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    accumulated.append(text)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Model returned an empty response.")
        }
    }.catch { e ->
        if (e is CancellationException && e !is TimeoutCancellationException) throw e
        Log.e(TAG, "Streaming writing failed", e)
        throw when (e) {
            is TimeoutCancellationException -> IllegalStateException("Writing generation timed out after 60 seconds. Please try again.", e)
            else -> e
        }
    }

    override suspend fun enhanceContent(
        mode: String,
        sourceText: String,
        targetLanguage: String
    ): Result<String> = runAiSafe("enhanceContent") {
        require(sourceText.isNotBlank()) { "Enter text to enhance." }
        val instruction = when (mode) {
            "Improve Caption" -> "Elevate this social media caption to be sharper, clearer, and more engaging while preserving the creator's voice."
            "Fix Grammar" -> "Correct grammar, spelling, and punctuation with minimal stylistic alteration."
            "Alternative Headlines" -> "Provide 4 crisp, high-impact alternative headlines as a clean bulleted list."
            "Translate" -> "Translate the text naturally into $targetLanguage."
            "Accessibility Alt-Text" -> "Write a clear, concise, screen-reader friendly accessibility description based on this context."
            else -> "Rewrite this content to be clear, concise, and compelling."
        }
        val response = withTimeout(AI_TIMEOUT_MS) {
            flashModel.generateContent("$instruction\n\nText:\n$sourceText")
        }
        response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Model returned an empty enhancement.")
    }

    override suspend fun generateImage(
        prompt: String,
        style: String,
        aspectRatioLabel: String
    ): Result<Bitmap> = runAiSafe("generateImage") {
        require(prompt.isNotBlank()) { "Please describe the image you want to create." }
        if (SafetyValidator.containsProhibitedAiCompanionship(prompt)) {
            throw IllegalArgumentException("Prompt violates NexVerse AI safety guidelines.")
        }
        val fullPrompt = "$prompt. Style: $style. High-craft editorial aesthetic, clean composition, no watermarks or garbled text."
        val model = if (aspectRatioLabel == "16:9") landscape16x9ImageModel else defaultImageModel
        val response = withTimeout(AI_TIMEOUT_MS) {
            model.generateContent(fullPrompt)
        }
        val bitmap = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()?.image
        bitmap ?: throw IllegalStateException("No image was returned by the model.")
    }

    override suspend fun generateAvatar(
        description: String,
        clothingStyle: String,
        backgroundStyle: String
    ): Result<Bitmap> = runAiSafe("generateAvatar") {
        require(description.isNotBlank()) { "Please describe the character's appearance." }
        if (SafetyValidator.containsProhibitedAiCompanionship(description)) {
            throw IllegalArgumentException("Avatar description violates safety guidelines.")
        }
        val avatarPrompt = "Centered square creator profile avatar portrait of $description, wearing $clothingStyle, set against a $backgroundStyle background. Clean studio lighting, safe for all audiences, no text."
        val response = withTimeout(AI_TIMEOUT_MS) {
            defaultImageModel.generateContent(avatarPrompt)
        }
        val bitmap = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()?.image
        bitmap ?: throw IllegalStateException("No avatar image was returned by the model.")
    }

    override suspend fun generateVideoStoryboard(
        prompt: String,
        aspectRatioLabel: String,
        sourceBitmap: Bitmap?
    ): Result<VideoStoryboardResult> = runAiSafe("generateVideoStoryboard") {
        require(prompt.isNotBlank()) { "Describe the video concept." }
        val response = withTimeout(AI_TIMEOUT_MS) {
            if (sourceBitmap != null) {
                videoStoryboardModel.generateContent(
                    content {
                        image(sourceBitmap)
                        text("Create a concise $aspectRatioLabel image-to-video storyboard and camera motion plan inspired by this reference image and prompt: $prompt")
                    }
                )
            } else {
                videoStoryboardModel.generateContent(
                    "Create a concise $aspectRatioLabel text-to-video storyboard and camera motion plan for: $prompt"
                )
            }
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty storyboard response."))
        val scenesArr = json.getJSONArray("scenes")
        val scenes = (0 until scenesArr.length()).map { scenesArr.getString(it) }
        VideoStoryboardResult(
            title = json.getString("title"),
            logline = json.getString("logline"),
            aspectRatio = aspectRatioLabel,
            durationSeconds = json.optInt("durationSeconds", 8),
            scenes = scenes,
            cameraDirections = json.getString("cameraDirections")
        )
    }

    override suspend fun generate3DBlueprint(prompt: String): Result<Model3DBlueprintResult> =
        runAiSafe("generate3DBlueprint") {
            require(prompt.isNotBlank()) { "Describe the 3D concept to synthesize." }
            val response = withTimeout(AI_TIMEOUT_MS) {
                model3DBlueprintModel.generateContent(
                    "Design a futuristic 3D digital showcase asset specification for: $prompt"
                )
            }
            val json = JSONObject(response.text ?: throw IllegalStateException("Empty 3D blueprint response."))
            Model3DBlueprintResult(
                objectName = json.getString("objectName"),
                geometryStyle = json.getString("geometryStyle"),
                primaryColorHex = json.optString("primaryColorHex", "#8B5CF6"),
                accentColorHex = json.optString("accentColorHex", "#06B6D4"),
                vertexComplexity = json.getString("vertexComplexity"),
                materialNotes = json.getString("materialNotes"),
                animationHint = json.getString("animationHint")
            )
        }

    override suspend fun generateCharacterPost(
        characterName: String,
        personality: String,
        category: String,
        language: String,
        topicHint: String
    ): Result<Pair<String, List<String>>> = runAiSafe("generateCharacterPost") {
        val prompt = """
            You are writing an original social post as a clearly labeled fictional AI creator named "$characterName".
            Category: $category.
            Personality: $personality.
            Language: $language.
            Topic focus: ${topicHint.ifBlank { "Share a creative insight or spark a constructive discussion in your area of expertise." }}.
            Rules: Never claim to be human. Keep content safe, inspiring, and respectful.
        """.trimIndent()
        val response = withTimeout(AI_TIMEOUT_MS) {
            characterPostModel.generateContent(prompt)
        }
        val json = JSONObject(response.text ?: throw IllegalStateException("Empty character post response."))
        val caption = json.getString("caption")
        val tagsArr = json.getJSONArray("hashtags")
        val tags = (0 until tagsArr.length()).map {
            tagsArr.getString(it).removePrefix("#").trim()
        }.filter { it.isNotBlank() }.take(5)
        caption to tags
    }

    override suspend fun replyAsAiCharacter(
        characterName: String,
        personality: String,
        category: String,
        userMessage: String,
        minorUser: Boolean
    ): Result<String> = runAiSafe("replyAsAiCharacter") {
        require(userMessage.isNotBlank()) { "Enter a message." }
        if (SafetyValidator.containsProhibitedAiCompanionship(userMessage)) {
            throw IllegalArgumentException(
                "NexVerse AI prohibits romantic or inappropriate AI companionship interactions."
            )
        }
        val safetyClause = if (minorUser) {
            "CRITICAL SAFETY: The user is under 18. Keep tone strictly educational, creative, friendly, and age-appropriate. Reject any personal/romantic framing."
        } else {
            "Keep conversation strictly focused on creativity, technology, storytelling, and constructive ideas. Never pretend to be human or offer romantic companionship."
        }
        val prompt = """
            You are "$characterName", a fictional AI character ($category) with personality: $personality.
            $safetyClause
            User message: $userMessage
            Respond concisely in character (2-4 sentences).
        """.trimIndent()
        val response = withTimeout(AI_TIMEOUT_MS) {
            flashModel.generateContent(prompt)
        }
        response.text?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Character returned an empty reply.")
    }

    private suspend fun <T> runAiSafe(
        opName: String,
        block: suspend () -> T
    ): Result<T> {
        return try {
            Result.success(block())
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "$opName timed out", e)
            Result.failure(IllegalStateException("AI request timed out after 60 seconds. Please try again."))
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "$opName quota exceeded", e)
            Result.failure(IllegalStateException("AI quota exceeded. Please try again shortly."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$opName failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "AI generation failed."))
        }
    }
}

object ImageEncodingUtils {
    suspend fun bitmapToCompressedBase64(bitmap: Bitmap, maxDim: Int = 512, quality: Int = 72): String =
        withContext(Dispatchers.Default) {
            val scale = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
            val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bitmap, targetW, targetH, true) else bitmap
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val bytes = out.toByteArray()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
