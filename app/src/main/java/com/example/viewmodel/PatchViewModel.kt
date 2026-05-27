package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.api.Content
import com.example.api.GenerateContentRequest
import com.example.api.GenerationConfig
import com.example.api.ImageConfig
import com.example.api.Part
import com.example.api.RetrofitClient
import com.example.data.AppDatabase
import com.example.data.PatchEntity
import com.example.model.BrainstormSuggestion
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class PatchViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val patchDao = db.patchDao()

    // --- Active Design Properties State Flow ---
    private val _name = MutableStateFlow("VANGUARD VI")
    val name: StateFlow<String> = _name.asStateFlow()

    private val _motto = MutableStateFlow("AD ASTRA PER ASPERA")
    val motto: StateFlow<String> = _motto.asStateFlow()

    private val _primaryColor = MutableStateFlow("#0B3D91") // NASA Blue
    val primaryColor: StateFlow<String> = _primaryColor.asStateFlow()

    private val _secondaryColor = MutableStateFlow("#FC3D21") // NASA Red
    val secondaryColor: StateFlow<String> = _secondaryColor.asStateFlow()

    private val _accentColor = MutableStateFlow("#F1C40F") // NASA Gold
    val accentColor: StateFlow<String> = _accentColor.asStateFlow()

    private val _backgroundColor = MutableStateFlow("#0B132B") // Dark cosmos background
    val backgroundColor: StateFlow<String> = _backgroundColor.asStateFlow()

    private val _textColor = MutableStateFlow("#FFFFFF")
    val textColor: StateFlow<String> = _textColor.asStateFlow()

    private val _fontName = MutableStateFlow("Orbitron")
    val fontName: StateFlow<String> = _fontName.asStateFlow()

    private val _iconType = MutableStateFlow("rocket") // rocket, shuttle, astronaut, saturn, eagle, atom, star, custom
    val iconType: StateFlow<String> = _iconType.asStateFlow()

    private val _iconColor = MutableStateFlow("#F1C40F")
    val iconColor: StateFlow<String> = _iconColor.asStateFlow()

    private val _iconScale = MutableStateFlow(1.1f)
    val iconScale: StateFlow<Float> = _iconScale.asStateFlow()

    private val _iconRotation = MutableStateFlow(0f)
    val iconRotation: StateFlow<Float> = _iconRotation.asStateFlow()

    private val _iconXOffset = MutableStateFlow(0f)
    val iconXOffset: StateFlow<Float> = _iconXOffset.asStateFlow()

    private val _iconYOffset = MutableStateFlow(0f)
    val iconYOffset: StateFlow<Float> = _iconYOffset.asStateFlow()

    private val _starCount = MutableStateFlow(25)
    val starCount: StateFlow<Int> = _starCount.asStateFlow()

    private val _starSeed = MutableStateFlow(42)
    val starSeed: StateFlow<Int> = _starSeed.asStateFlow()

    private val _orbitCount = MutableStateFlow(1)
    val orbitCount: StateFlow<Int> = _orbitCount.asStateFlow()

    private val _orbitRotation = MutableStateFlow(35f)
    val orbitRotation: StateFlow<Float> = _orbitRotation.asStateFlow()

    private val _orbitWidth = MutableStateFlow(140f) // radius x
    val orbitWidth: StateFlow<Float> = _orbitWidth.asStateFlow()

    private val _orbitHeight = MutableStateFlow(40f) // radius y
    val orbitHeight: StateFlow<Float> = _orbitHeight.asStateFlow()

    private val _borderStyle = MutableStateFlow("solid") // solid, dashed, gear
    val borderStyle: StateFlow<String> = _borderStyle.asStateFlow()

    private val _gridOverlay = MutableStateFlow(false)
    val gridOverlay: StateFlow<Boolean> = _gridOverlay.asStateFlow()

    private val _embroidery = MutableStateFlow(false)
    val embroidery: StateFlow<Boolean> = _embroidery.asStateFlow()

    private val _customIconBase64 = MutableStateFlow<String?>(null)
    val customIconBase64: StateFlow<String?> = _customIconBase64.asStateFlow()

    // Created custom visual bitmap cache
    private val _customIconBitmap = MutableStateFlow<Bitmap?>(null)
    val customIconBitmap: StateFlow<Bitmap?> = _customIconBitmap.asStateFlow()


    // --- Local History State Flow (Room) ---
    private val _savedPatches = MutableStateFlow<List<PatchEntity>>(emptyList())
    val savedPatches: StateFlow<List<PatchEntity>> = _savedPatches.asStateFlow()


    // --- AI Brainstorm & Imagen Status States ---
    private val _aiThemeInput = MutableStateFlow("")
    val aiThemeInput: StateFlow<String> = _aiThemeInput.asStateFlow()

    private val _aiSuggestions = MutableStateFlow<List<BrainstormSuggestion>>(emptyList())
    val aiSuggestions: StateFlow<List<BrainstormSuggestion>> = _aiSuggestions.asStateFlow()

    private val _brainstorming = MutableStateFlow(false)
    val brainstorming: StateFlow<Boolean> = _brainstorming.asStateFlow()

    private val _imagenPromptInput = MutableStateFlow("retro minimal space mission vector emblem of a celestial space phoenix, simple lines, white background")
    val imagenPromptInput: StateFlow<String> = _imagenPromptInput.asStateFlow()

    private val _drawingWithAI = MutableStateFlow(false)
    val drawingWithAI: StateFlow<Boolean> = _drawingWithAI.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()


    init {
        // Collect saved list from database automatically
        viewModelScope.launch {
            patchDao.getAllPatches().collectLatest { entities ->
                _savedPatches.value = entities
            }
        }
    }

    // --- State Modifier Operations ---

    fun setName(valName: String) { _name.value = valName.uppercase() }
    fun setMotto(valMotto: String) { _motto.value = valMotto.uppercase() }
    fun setPrimaryColor(color: String) { _primaryColor.value = color }
    fun setSecondaryColor(color: String) { _secondaryColor.value = color }
    fun setAccentColor(color: String) { _accentColor.value = color }
    fun setBackgroundColor(color: String) { _backgroundColor.value = color }
    fun setTextColor(color: String) { _textColor.value = color }
    fun setFontName(font: String) { _fontName.value = font }
    fun setIconType(type: String) { _iconType.value = type }
    fun setIconColor(color: String) { _iconColor.value = color }
    fun setIconScale(scale: Float) { _iconScale.value = scale }
    fun setIconRotation(rot: Float) { _iconRotation.value = rot }
    fun setIconXOffset(ox: Float) { _iconXOffset.value = ox }
    fun setIconYOffset(oy: Float) { _iconYOffset.value = oy }
    fun setStarCount(count: Int) { _starCount.value = count }
    fun randomizeStarSeed() { _starSeed.value = (1..99999).random() }
    fun setOrbitCount(count: Int) { _orbitCount.value = count }
    fun setOrbitRotation(rot: Float) { _orbitRotation.value = rot }
    fun setOrbitWidth(w: Float) { _orbitWidth.value = w }
    fun setOrbitHeight(h: Float) { _orbitHeight.value = h }
    fun setBorderStyle(style: String) { _borderStyle.value = style }
    fun toggleGridOverlay() { _gridOverlay.value = !_gridOverlay.value }
    fun toggleEmbroidery() { _embroidery.value = !_embroidery.value }
    fun setAiThemeInput(theme: String) { _aiThemeInput.value = theme }
    fun setImagenPromptInput(prompt: String) { _imagenPromptInput.value = prompt }
    fun clearError() { _errorMessage.value = null }

    // Apply color swatches preset directly
    fun applyPalette(primary: String, secondary: String, accent: String, bg: String, text: String) {
        setPrimaryColor(primary)
        setSecondaryColor(secondary)
        setAccentColor(accent)
        setBackgroundColor(bg)
        setTextColor(text)
        setIconColor(accent)
    }

    // --- Custom Image Conversion Mechanics (Base64 <-> Bitmap) ---

    fun loadCustomImageFromUri(uri: Uri, context: Context) {
        viewModelScope.launch {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val bytes = withContext(Dispatchers.IO) { inputStream?.readBytes() }
                inputStream?.close()

                if (bytes != null) {
                    val base64Str = Base64.encodeToString(bytes, Base64.DEFAULT)
                    _customIconBase64.value = base64Str
                    
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    _customIconBitmap.value = bmp
                    _iconType.value = "custom"
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load customized photo: ${e.message}"
            }
        }
    }

    private fun decodeBase64ToBitmapCache(base64Str: String?) {
        if (base64Str == null) {
            _customIconBitmap.value = null
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val decodedBytes = Base64.decode(base64Str, Base64.DEFAULT)
                val bmp = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                _customIconBitmap.value = bmp
            } catch (e: Exception) {
                Log.e("PatchViewModel", "Failed decoding cached base64 bmp", e)
            }
        }
    }

    // --- Database Operations ---

    fun saveCurrentPatch() {
        viewModelScope.launch {
            try {
                val entity = PatchEntity(
                    name = _name.value,
                    motto = _motto.value,
                    primaryColor = _primaryColor.value,
                    secondaryColor = _secondaryColor.value,
                    accentColor = _accentColor.value,
                    backgroundColor = _backgroundColor.value,
                    textColor = _textColor.value,
                    fontName = _fontName.value,
                    iconType = _iconType.value,
                    iconColor = _iconColor.value,
                    iconScale = _iconScale.value,
                    iconRotation = _iconRotation.value,
                    iconXOffset = _iconXOffset.value,
                    iconYOffset = _iconYOffset.value,
                    starCount = _starCount.value,
                    starSeed = _starSeed.value,
                    orbitCount = _orbitCount.value,
                    orbitRotation = _orbitRotation.value,
                    orbitWidth = _orbitWidth.value,
                    orbitHeight = _orbitHeight.value,
                    borderStyle = _borderStyle.value,
                    gridOverlay = _gridOverlay.value,
                    embroidery = _embroidery.value,
                    customIconBase64 = _customIconBase64.value
                )
                withContext(Dispatchers.IO) {
                    patchDao.insertPatch(entity)
                }
                _errorMessage.value = "Patch saved into database!"
            } catch (e: Exception) {
                _errorMessage.value = "Database action error: ${e.message}"
            }
        }
    }

    fun loadPatch(entity: PatchEntity) {
        _name.value = entity.name
        _motto.value = entity.motto
        _primaryColor.value = entity.primaryColor
        _secondaryColor.value = entity.secondaryColor
        _accentColor.value = entity.accentColor
        _backgroundColor.value = entity.backgroundColor
        _textColor.value = entity.textColor
        _fontName.value = entity.fontName
        _iconType.value = entity.iconType
        _iconColor.value = entity.iconColor
        _iconScale.value = entity.iconScale
        _iconRotation.value = entity.iconRotation
        _iconXOffset.value = entity.iconXOffset
        _iconYOffset.value = entity.iconYOffset
        _starCount.value = entity.starCount
        _starSeed.value = entity.starSeed
        _orbitCount.value = entity.orbitCount
        _orbitRotation.value = entity.orbitRotation
        _orbitWidth.value = entity.orbitWidth
        _orbitHeight.value = entity.orbitHeight
        _borderStyle.value = entity.borderStyle
        _gridOverlay.value = entity.gridOverlay
        _embroidery.value = entity.embroidery
        _customIconBase64.value = entity.customIconBase64
        decodeBase64ToBitmapCache(entity.customIconBase64)
    }

    fun deletePatch(entity: PatchEntity) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    patchDao.deletePatch(entity)
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed deleting from library: ${e.message}"
            }
        }
    }

    // --- Asynchronous AI Integrations ---

    private fun getValidApiKey(): String? {
        val key = BuildConfig.GEMINI_API_KEY
        return if (key.isNullOrBlank() || key == "MY_GEMINI_API_KEY" || key.contains("PLACEHOLDER")) {
            null
        } else {
            key
        }
    }

    fun brainstormMissions() {
        val theme = _aiThemeInput.value.trim()
        if (theme.isEmpty()) return

        val apiKey = getValidApiKey()
        if (apiKey == null) {
            _errorMessage.value = "API Key missing! Configure GEMINI_API_KEY in the AI Studio Secrets panel."
            return
        }

        _brainstorming.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                val schemaPrompt = """
                    Act as an expert space exploration patch designer. Brainstorm 3 distinct, creative mission designs centered on the theme: "$theme".
                    Provide the response STRICTLY as a JSON array matching this exact parameter list:
                    [
                      {
                        "name": "MISSION TITLE (upper cases, 1-2 words limit)",
                        "tagline": "DIGNIFIED IMPACTFUL MOTTO",
                        "primaryColor": "#HEX_COLOR (outer ring deep base, must be rich tone like deep Navy, dark Red, or Rust)",
                        "secondaryColor": "#HEX_COLOR (accent border ring or outline)",
                        "accentColor": "#HEX_COLOR (neon/star/gold emphasis color)",
                        "backgroundColor": "#HEX_COLOR (center disk backfill color)",
                        "textColor": "#HEX_COLOR (text contrast color)",
                        "iconType": "preset id (must be ONLY one of: rocket, shuttle, astronaut, saturn, eagle, atom, star)",
                        "explanation": "1-sentence visual reasoning summary"
                      }
                    ]
                    No formatting markup (no surrounding markdown like ```json or ```). Ensure valid, raw minified JSON.
                """.trimIndent()

                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = schemaPrompt)))),
                    generationConfig = GenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.82f
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateBrainstorm(apiKey, request)
                }

                val jsonResponse = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (!jsonResponse.isNullOrBlank()) {
                    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
                    val listType = Types.newParameterizedType(List::class.java, BrainstormSuggestion::class.java)
                    val adapter = moshi.adapter<List<BrainstormSuggestion>>(listType)
                    
                    val parsedSuggestions = withContext(Dispatchers.Default) {
                        adapter.fromJson(jsonResponse)
                    }
                    if (parsedSuggestions != null) {
                        _aiSuggestions.value = parsedSuggestions
                    } else {
                        throw Exception("JSON structure parse resulted in null")
                    }
                } else {
                    throw Exception("No valid design response from Gemini")
                }
            } catch (e: Exception) {
                Log.e("PatchViewModel", "Gemini brainstorm failure", e)
                _errorMessage.value = "AI brainstorm transmission failure: ${e.localizedMessage ?: "Try again."}"
            } finally {
                _brainstorming.value = false
            }
        }
    }

    fun applySuggestion(sug: BrainstormSuggestion) {
        setName(sug.name)
        setMotto(sug.tagline)
        setPrimaryColor(sug.primaryColor)
        setSecondaryColor(sug.secondaryColor)
        setAccentColor(sug.accentColor)
        setBackgroundColor(sug.backgroundColor)
        setTextColor(sug.textColor)
        setIconType(sug.iconType)
        setIconColor(sug.accentColor)
        _errorMessage.value = "Applied proposed theme: ${sug.name}!"
    }

    fun generateImagenArtwork() {
        val prompt = _imagenPromptInput.value.trim()
        if (prompt.isEmpty()) return

        val apiKey = getValidApiKey()
        if (apiKey == null) {
            _errorMessage.value = "API Key missing! Configure GEMINI_API_KEY in the AI Studio Secrets panel."
            return
        }

        _drawingWithAI.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                // Prepare request object for Gemini's general image generation capability
                val request = GenerateContentRequest(
                    contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                    generationConfig = GenerationConfig(
                        imageConfig = ImageConfig(aspectRatio = "1:1", imageSize = "512"),
                        responseModalities = listOf("TEXT", "IMAGE")
                    )
                )

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.generateImage(apiKey, request)
                }

                val part = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull { it.inlineData != null }
                val base64Data = part?.inlineData?.data

                if (!base64Data.isNullOrBlank()) {
                    _customIconBase64.value = base64Data
                    val imageBytes = Base64.decode(base64Data, Base64.DEFAULT)
                    val bmp = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                    if (bmp != null) {
                        _customIconBitmap.value = bmp
                        _iconType.value = "custom"
                        _errorMessage.value = "Centerpiece graphic updated via Gemini Image AI!"
                    } else {
                        throw Exception("Failed to decode rendered image bytes")
                    }
                } else {
                    throw Exception("No image binary response received. Check prompt detail parameters.")
                }
            } catch (e: Exception) {
                Log.e("PatchViewModel", "Gemini Imagen failure", e)
                _errorMessage.value = "Image compilation failure: ${e.localizedMessage ?: "Check connection."}"
            } finally {
                _drawingWithAI.value = false
            }
        }
    }
}
