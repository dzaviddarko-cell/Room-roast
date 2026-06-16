package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.RoastEntity
import com.example.data.RoastRepository
import com.example.network.Content
import com.example.network.GeminiApiClient
import com.example.network.GenerateContentRequest
import com.example.network.GenerationConfig
import com.example.network.InlineData
import com.example.network.InteriorRoastResult
import com.example.network.Part
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

sealed interface UiState {
    object Idle : UiState
    object Loading : UiState
    data class Success(val roast: RoastEntity) : UiState
    data class Error(val message: String) : UiState
}

class RoastViewModel(private val repository: RoastRepository) : ViewModel() {

    // Active bottom navigation tab: "Home", "History", "Stats", "Profile"
    private val _activeTab = MutableStateFlow("Home")
    val activeTab = _activeTab.asStateFlow()

    // Captured or selected image Uri
    private val _selectedImageUri = MutableStateFlow<Uri?>(null)
    val selectedImageUri = _selectedImageUri.asStateFlow()

    // Custom configuration selections
    private val _selectedTone = MutableStateFlow("Sarcastic Savage")
    val selectedTone = _selectedTone.asStateFlow()

    private val _selectedRoomType = MutableStateFlow("Living Room")
    val selectedRoomType = _selectedRoomType.asStateFlow()

    // Roast operation UI State
    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState = _uiState.asStateFlow()

    // Historic roasts saved locally in Room DB
    val roastsHistory: StateFlow<List<RoastEntity>> = repository.allItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setActiveTab(tab: String) {
        _activeTab.value = tab
    }

    fun setImageUri(uri: Uri?) {
        _selectedImageUri.value = uri
        if (uri != null && _uiState.value is UiState.Success) {
            _uiState.value = UiState.Idle
        }
    }

    fun setTone(tone: String) {
        _selectedTone.value = tone
    }

    fun setRoomType(roomType: String) {
        _selectedRoomType.value = roomType
    }

    fun startNewRoast() {
        _uiState.value = UiState.Idle
        _selectedImageUri.value = null
    }

    fun deleteRoast(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun generateRoast(context: Context) {
        val uri = _selectedImageUri.value
        if (uri == null) {
            _uiState.value = UiState.Error("Please select or capture a photo first!")
            return
        }

        _uiState.value = UiState.Loading

        viewModelScope.launch {
            try {
                // Read bitmap from selected URI on IO dispatcher
                val bitmap = withContext(Dispatchers.IO) {
                    getBitmapFromUri(context, uri)
                }

                if (bitmap == null) {
                    _uiState.value = UiState.Error("Failed to interpret image data. Verify image format.")
                    return@launch
                }

                // Convert to base-64 string for Gemini input
                val base64Image = withContext(Dispatchers.IO) {
                    bitmap.toBase64()
                }

                // Save to local directory mapping in file_paths.xml i.e. context.filesDir/roast_photos
                val savedLocalPath = withContext(Dispatchers.IO) {
                    saveBitmapToAppFiles(context, bitmap)
                }

                // Prompt asking for a JSON format
                val promptText = """
                    You are a professional, extremely witty interior design critic who roasts home decor layouts.
                    Analyze this photo of a ${selectedRoomType.value} under the persona of "${selectedTone.value}".
                    Give a hilarious, sharp, of-the-wall critique about furniture placement, aesthetics, color mismatches, clutter levels, or overall style choices.
                    Make specific humorous references to visible elements in the space. Keep it punchy!
                    
                    You MUST respond strictly with a single JSON object. Don't frame it with markdown backticks of any type.
                    JSON outline format:
                    {
                      "roastText": "Your entertaining, high-IQ savage critique in 3 to 4 sentences.",
                      "styleScore": 3,
                      "clutterLevel": "A comedic 2-4 word messy tier label (e.g., 'Doomsday Prepper-chic', 'Sterile Dental Lobby', 'Hoarder Packrat', 'Slightly Chaotic')",
                      "roomType": "${selectedRoomType.value}",
                      "focusObject": "The specific object in the image that triggers your critique the most"
                    }
                """.trimIndent()

                val responseBody = withContext(Dispatchers.IO) {
                    val request = GenerateContentRequest(
                        contents = listOf(
                            Content(
                                parts = listOf(
                                    Part(text = promptText),
                                    Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                                )
                            )
                        ),
                        generationConfig = GenerationConfig(
                            responseMimeType = "application/json",
                            temperature = 0.9f
                        )
                    )
                    
                    GeminiApiClient.service.generateContent(
                        apiKey = BuildConfig.GEMINI_API_KEY,
                        request = request
                    )
                }

                val rawResponseJson = responseBody.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: throw Exception("The roast generator didn't return a verdict.")

                // Clean and parse structured JSON
                val parsedResult = parseRoastJson(rawResponseJson)

                // Save entity in database
                val entity = RoastEntity(
                    imagePath = savedLocalPath,
                    roastText = parsedResult.roastText,
                    styleScore = parsedResult.styleScore,
                    clutterLevel = parsedResult.clutterLevel,
                    roomType = parsedResult.roomType,
                    roastTone = selectedTone.value
                )

                val savedId = withContext(Dispatchers.IO) {
                    repository.insert(entity)
                }

                val finalEntity = entity.copy(id = savedId.toInt())
                _uiState.value = UiState.Success(finalEntity)

            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.value = UiState.Error(e.localizedMessage ?: "Network timed out checking photo decor.")
            }
        }
    }

    private fun parseRoastJson(rawJson: String): InteriorRoastResult {
        val clean = rawJson.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        return try {
            val adapter = GeminiApiClient.moshiParser.adapter(InteriorRoastResult::class.java)
            adapter.fromJson(clean) ?: throw Exception()
        } catch (e: Exception) {
            // Decisive fallback mapping so we survive parsing errors
            InteriorRoastResult(
                roastText = clean.ifEmpty { "This room has a unique talent for layout chaos. Looking at it gives 'thrift shop exploded inside a shipping crate' energy." },
                styleScore = 3,
                clutterLevel = "Unspeakable Clutter",
                roomType = selectedRoomType.value,
                focusObject = "Everything visible"
            )
        }
    }

    private fun getBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val options = BitmapFactory.Options().apply {
                inSampleSize = 2 // balance size & speed
            }
            BitmapFactory.decodeStream(inputStream, null, options)
        } catch (e: Exception) {
            null
        }
    }

    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        this.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    private fun saveBitmapToAppFiles(context: Context, bitmap: Bitmap): String {
        val directory = File(context.filesDir, "roast_photos")
        if (!directory.exists()) {
            directory.mkdirs()
        }
        val file = File(directory, "roast_img_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        return file.absolutePath
    }
}

class RoastViewModelFactory(private val repository: RoastRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RoastViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return RoastViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
