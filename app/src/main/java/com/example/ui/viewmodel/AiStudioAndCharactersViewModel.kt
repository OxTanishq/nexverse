package com.example.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.AiService
import com.example.data.firebase.ImageEncodingUtils
import com.example.data.firebase.Model3DBlueprintResult
import com.example.data.firebase.NexVerseRepository
import com.example.data.firebase.VideoStoryboardResult
import com.example.data.model.AiCharacter
import com.example.data.model.AiGenerationRecord
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface AiStudioTaskState<out T> {
    data object Idle : AiStudioTaskState<Nothing>
    data object Loading : AiStudioTaskState<Nothing>
    data class Streaming(val text: String) : AiStudioTaskState<Nothing>
    data class Success<T>(val data: T) : AiStudioTaskState<T>
    data class Error(val message: String) : AiStudioTaskState<Nothing>
}

data class CharacterChatTurn(
    val fromUser: Boolean,
    val text: String
)

class AiStudioAndCharactersViewModel(
    private val aiService: AiService,
    private val repository: NexVerseRepository,
    private val currentUserId: String
) : ViewModel() {

    val historyState: StateFlow<UiState<List<AiGenerationRecord>>> =
        repository.observeAiGenerations(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load AI history")

    val publicCharactersState: StateFlow<UiState<List<AiCharacter>>> =
        repository.observePublicAiCharacters()
            .toUiStateFlow(viewModelScope, "Failed to load AI characters")

    val ownedCharactersState: StateFlow<UiState<List<AiCharacter>>> =
        repository.observeOwnedAiCharacters(currentUserId)
            .toUiStateFlow(viewModelScope, "Failed to load your AI characters")

    private val _imageGenState = MutableStateFlow<AiStudioTaskState<Bitmap>>(AiStudioTaskState.Idle)
    val imageGenState: StateFlow<AiStudioTaskState<Bitmap>> = _imageGenState.asStateFlow()

    private val _writingState = MutableStateFlow<AiStudioTaskState<String>>(AiStudioTaskState.Idle)
    val writingState: StateFlow<AiStudioTaskState<String>> = _writingState.asStateFlow()

    private val _enhancerState = MutableStateFlow<AiStudioTaskState<String>>(AiStudioTaskState.Idle)
    val enhancerState: StateFlow<AiStudioTaskState<String>> = _enhancerState.asStateFlow()

    private val _avatarGenState = MutableStateFlow<AiStudioTaskState<Bitmap>>(AiStudioTaskState.Idle)
    val avatarGenState: StateFlow<AiStudioTaskState<Bitmap>> = _avatarGenState.asStateFlow()

    private val _videoStoryboardState = MutableStateFlow<AiStudioTaskState<VideoStoryboardResult>>(AiStudioTaskState.Idle)
    val videoStoryboardState: StateFlow<AiStudioTaskState<VideoStoryboardResult>> = _videoStoryboardState.asStateFlow()

    private val _model3DState = MutableStateFlow<AiStudioTaskState<Model3DBlueprintResult>>(AiStudioTaskState.Idle)
    val model3DState: StateFlow<AiStudioTaskState<Model3DBlueprintResult>> = _model3DState.asStateFlow()

    private val _characterChatHistory = MutableStateFlow<Map<String, List<CharacterChatTurn>>>(emptyMap())
    val characterChatHistory: StateFlow<Map<String, List<CharacterChatTurn>>> = _characterChatHistory.asStateFlow()

    private val _isCharacterBusy = MutableStateFlow(false)
    val isCharacterBusy: StateFlow<Boolean> = _isCharacterBusy.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun generateImage(prompt: String, style: String, aspectRatio: String) {
        viewModelScope.launch {
            _imageGenState.value = AiStudioTaskState.Loading
            val res = aiService.generateImage(prompt, style, aspectRatio)
            res.fold(
                onSuccess = { bitmap ->
                    _imageGenState.value = AiStudioTaskState.Success(bitmap)
                    val b64 = ImageEncodingUtils.bitmapToCompressedBase64(bitmap, maxDim = 480, quality = 70)
                    repository.saveAiGenerationRecord(
                        toolType = "IMAGE",
                        prompt = prompt,
                        style = style,
                        aspectRatio = aspectRatio,
                        outputText = null,
                        outputImageBase64 = b64,
                        modelUsed = "gemini-nano-banana-2.1",
                        status = "COMPLETED",
                        tokensEstimate = 450L
                    )
                },
                onFailure = { err ->
                    _imageGenState.value = AiStudioTaskState.Error(err.localizedMessage ?: "Image generation failed.")
                }
            )
        }
    }

    fun streamWriting(writingType: String, topic: String, tone: String) {
        viewModelScope.launch {
            _writingState.value = AiStudioTaskState.Loading
            var finalOut = ""
            aiService.streamWriting(writingType, topic, tone)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _writingState.value = AiStudioTaskState.Error(error.localizedMessage ?: "Writing generation failed.")
                }
                .collect { partial ->
                    finalOut = partial
                    _writingState.value = AiStudioTaskState.Streaming(partial)
                }
            if (finalOut.isNotBlank()) {
                _writingState.value = AiStudioTaskState.Success(finalOut)
                repository.saveAiGenerationRecord(
                    toolType = "WRITING",
                    prompt = "$writingType ($tone): $topic",
                    style = tone,
                    aspectRatio = null,
                    outputText = finalOut,
                    outputImageBase64 = null,
                    modelUsed = "gemini-3.8-flash",
                    status = "COMPLETED",
                    tokensEstimate = (finalOut.length / 4L).coerceAtLeast(50L)
                )
            }
        }
    }

    fun enhanceContent(mode: String, sourceText: String, targetLanguage: String) {
        viewModelScope.launch {
            _enhancerState.value = AiStudioTaskState.Loading
            val res = aiService.enhanceContent(mode, sourceText, targetLanguage)
            res.fold(
                onSuccess = { out ->
                    _enhancerState.value = AiStudioTaskState.Success(out)
                    repository.saveAiGenerationRecord(
                        toolType = "ENHANCER",
                        prompt = "$mode: $sourceText",
                        style = mode,
                        aspectRatio = null,
                        outputText = out,
                        outputImageBase64 = null,
                        modelUsed = "gemini-3.8-flash",
                        status = "COMPLETED",
                        tokensEstimate = (out.length / 4L).coerceAtLeast(40L)
                    )
                },
                onFailure = { err ->
                    _enhancerState.value = AiStudioTaskState.Error(err.localizedMessage ?: "Enhancement failed.")
                }
            )
        }
    }

    fun generateAvatar(description: String, clothing: String, background: String) {
        viewModelScope.launch {
            _avatarGenState.value = AiStudioTaskState.Loading
            val res = aiService.generateAvatar(description, clothing, background)
            res.fold(
                onSuccess = { bitmap ->
                    _avatarGenState.value = AiStudioTaskState.Success(bitmap)
                    val b64 = ImageEncodingUtils.bitmapToCompressedBase64(bitmap, maxDim = 400, quality = 70)
                    repository.saveAiGenerationRecord(
                        toolType = "AVATAR",
                        prompt = "$description | $clothing | $background",
                        style = "Avatar Studio",
                        aspectRatio = "1:1",
                        outputText = null,
                        outputImageBase64 = b64,
                        modelUsed = "gemini-nano-banana-2.1",
                        status = "COMPLETED",
                        tokensEstimate = 400L
                    )
                },
                onFailure = { err ->
                    _avatarGenState.value = AiStudioTaskState.Error(err.localizedMessage ?: "Avatar generation failed.")
                }
            )
        }
    }

    fun generateVideoStoryboard(prompt: String, aspectRatio: String, sourceBitmap: Bitmap? = null) {
        viewModelScope.launch {
            _videoStoryboardState.value = AiStudioTaskState.Loading
            val res = aiService.generateVideoStoryboard(prompt, aspectRatio, sourceBitmap)
            res.fold(
                onSuccess = { storyboard ->
                    _videoStoryboardState.value = AiStudioTaskState.Success(storyboard)
                    repository.saveAiGenerationRecord(
                        toolType = "VIDEO_CONCEPT",
                        prompt = prompt,
                        style = "Storyboard",
                        aspectRatio = aspectRatio,
                        outputText = "${storyboard.title}: ${storyboard.logline}",
                        outputImageBase64 = null,
                        modelUsed = "gemini-3.8-flash",
                        status = "COMPLETED",
                        tokensEstimate = 320L
                    )
                },
                onFailure = { err ->
                    _videoStoryboardState.value = AiStudioTaskState.Error(err.localizedMessage ?: "Storyboard generation failed.")
                }
            )
        }
    }

    fun generate3DBlueprint(prompt: String) {
        viewModelScope.launch {
            _model3DState.value = AiStudioTaskState.Loading
            val res = aiService.generate3DBlueprint(prompt)
            res.fold(
                onSuccess = { model3d ->
                    _model3DState.value = AiStudioTaskState.Success(model3d)
                    repository.saveAiGenerationRecord(
                        toolType = "MODEL_3D",
                        prompt = prompt,
                        style = model3d.geometryStyle,
                        aspectRatio = "3D",
                        outputText = "${model3d.objectName} (${model3d.vertexComplexity}): ${model3d.materialNotes}",
                        outputImageBase64 = null,
                        modelUsed = "gemini-3.8-flash",
                        status = "COMPLETED",
                        tokensEstimate = 280L
                    )
                },
                onFailure = { err ->
                    _model3DState.value = AiStudioTaskState.Error(err.localizedMessage ?: "3D synthesis failed.")
                }
            )
        }
    }

    fun publishGeneratedBitmapToFeed(
        authorProfile: UserProfile,
        bitmap: Bitmap,
        prompt: String,
        caption: String,
        style: String,
        onPublished: () -> Unit
    ) {
        viewModelScope.launch {
            val base64 = ImageEncodingUtils.bitmapToCompressedBase64(bitmap, maxDim = 540, quality = 72)
            val res = repository.createPost(
                authorProfile = authorProfile,
                postType = "AI_IMAGE",
                caption = caption.ifBlank { "Created in NEXVERSE AI Studio ($style): $prompt" },
                altText = "AI-generated artwork in $style style: $prompt",
                hashtags = listOf("NexVerseAI", "AIArt", style.replace(" ", "")),
                mediaBase64 = base64,
                aiPrompt = prompt,
                aiModel = "gemini-nano-banana-2.1",
                aiGenerated = true,
                visibility = "PUBLIC"
            )
            if (res.isSuccess) {
                _statusBanner.value = "Published AI creation to Home Feed!"
                onPublished()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Publish failed."
            }
        }
    }

    fun publish3DShowcaseToFeed(
        authorProfile: UserProfile,
        blueprint: Model3DBlueprintResult,
        prompt: String,
        onPublished: () -> Unit
    ) {
        viewModelScope.launch {
            val caption = "3D Showcase: ${blueprint.objectName} [${blueprint.geometryStyle} • ${blueprint.vertexComplexity}]\n${blueprint.materialNotes}"
            val res = repository.createPost(
                authorProfile = authorProfile,
                postType = "SHOWCASE_3D",
                caption = caption,
                altText = "Interactive 3D showcase of ${blueprint.objectName}",
                hashtags = listOf("NexVerse3D", "3DArt", blueprint.geometryStyle.replace(" ", "")),
                aiPrompt = prompt,
                aiModel = "gemini-3.8-flash",
                aiGenerated = true,
                visibility = "PUBLIC"
            )
            if (res.isSuccess) {
                _statusBanner.value = "3D Showcase published!"
                onPublished()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun createAiCharacter(
        name: String,
        username: String,
        bio: String,
        personality: String,
        category: String,
        language: String,
        interests: List<String>,
        autoPublishApproved: Boolean
    ) {
        viewModelScope.launch {
            _isCharacterBusy.value = true
            val res = repository.createAiCharacter(
                name = name,
                username = username,
                bio = bio,
                personality = personality,
                category = category,
                language = language,
                interests = interests,
                avatarBase64 = null,
                autoPublishApproved = autoPublishApproved
            )
            _isCharacterBusy.value = false
            _statusBanner.value = if (res.isSuccess) {
                "AI Character @$username created!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to create character."
            }
        }
    }

    fun generateAndPublishCharacterPost(
        ownerProfile: UserProfile,
        character: AiCharacter,
        topicHint: String
    ) {
        viewModelScope.launch {
            if (character.ownerId != currentUserId) {
                _statusBanner.value = "Only the character owner can authorize automated publishing."
                return@launch
            }
            _isCharacterBusy.value = true
            val gen = aiService.generateCharacterPost(
                characterName = character.name,
                personality = character.personality,
                category = character.category,
                language = character.language,
                topicHint = topicHint
            )
            gen.fold(
                onSuccess = { (caption, tags) ->
                    val postRes = repository.createPost(
                        authorProfile = ownerProfile,
                        postType = "TEXT",
                        caption = caption,
                        altText = "AI character post by ${character.name}",
                        hashtags = tags,
                        aiPrompt = topicHint.ifBlank { character.personality },
                        aiModel = "gemini-3.8-flash",
                        aiGenerated = true,
                        visibility = "PUBLIC",
                        authorType = "AI_CHARACTER",
                        aiCharacterId = character.id,
                        authorNameOverride = character.name,
                        authorUsernameOverride = character.username
                    )
                    _statusBanner.value = if (postRes.isSuccess) {
                        "Published original post as AI Character ${character.name}."
                    } else {
                        postRes.exceptionOrNull()?.localizedMessage ?: "Failed to publish post."
                    }
                },
                onFailure = { err ->
                    _statusBanner.value = err.localizedMessage ?: "Character generation failed."
                }
            )
            _isCharacterBusy.value = false
        }
    }

    fun sendCharacterChat(character: AiCharacter, message: String, minorUser: Boolean) {
        viewModelScope.launch {
            if (message.isBlank()) return@launch
            val existing = _characterChatHistory.value[character.id].orEmpty()
            _characterChatHistory.value = _characterChatHistory.value + (character.id to (existing + CharacterChatTurn(true, message)))
            _isCharacterBusy.value = true
            val res = aiService.replyAsAiCharacter(
                characterName = character.name,
                personality = character.personality,
                category = character.category,
                userMessage = message,
                minorUser = minorUser
            )
            val reply = res.getOrElse { err ->
                "Safety / AI Notice: ${err.localizedMessage ?: "Unable to reply."}"
            }
            val updated = _characterChatHistory.value[character.id].orEmpty()
            _characterChatHistory.value = _characterChatHistory.value + (character.id to (updated + CharacterChatTurn(false, reply)))
            _isCharacterBusy.value = false
        }
    }

    companion object {
        fun provideFactory(
            aiService: AiService,
            repository: NexVerseRepository,
            uid: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { AiStudioAndCharactersViewModel(aiService, repository, uid) }
        }
    }
}
