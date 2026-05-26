package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.api.ContentPart
import com.example.api.GeminiClassificationResult
import com.example.api.GeminiRequest
import com.example.api.GenerationConfig
import com.example.api.InlineData
import com.example.api.Part
import com.example.api.RetrofitClient
import com.example.data.AnimalScan
import com.example.data.AppDatabase
import com.squareup.moshi.JsonAdapter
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
import java.util.UUID

class AnimalClassifierViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val scanDao = database.animalScanDao()

    val historyState: StateFlow<List<AnimalScan>> = scanDao.getAllScans()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedImageUri = MutableStateFlow<Uri?>(null)
    val selectedImageUri = _selectedImageUri.asStateFlow()

    private val _localImagePath = MutableStateFlow<String?>(null)
    val localImagePath = _localImagePath.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning = _isScanning.asStateFlow()

    private val _scanResult = MutableStateFlow<GeminiClassificationResult?>(null)
    val scanResult = _scanResult.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val resultAdapter: JsonAdapter<GeminiClassificationResult> =
        RetrofitClient.moshiInstance.adapter(GeminiClassificationResult::class.java)

    fun selectUri(uri: Uri?) {
        _selectedImageUri.value = uri
        _scanResult.value = null
        _errorMessage.value = null
        if (uri != null) {
            saveUriToInternalStorage(uri)
        } else {
            _localImagePath.value = null
        }
    }

    fun loadScanFromHistory(scan: AnimalScan) {
        _selectedImageUri.value = null
        _localImagePath.value = scan.localImagePath
        _errorMessage.value = null
        
        // Parse the fun facts back
        val factsList = try {
            val listAdapter = RetrofitClient.moshiInstance.adapter<List<String>>(
                com.squareup.moshi.Types.newParameterizedType(List::class.java, String::class.java)
            )
            listAdapter.fromJson(scan.funFactsJson) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }

        _scanResult.value = GeminiClassificationResult(
            commonName = scan.commonName,
            scientificName = scan.scientificName,
            confidenceClassified = scan.confidenceClassified,
            kingdom = scan.kingdom,
            phylum = scan.phylum,
            clazz = scan.clazz,
            order = scan.order,
            family = scan.family,
            genus = scan.genus,
            species = scan.species,
            diet = scan.diet,
            habitat = scan.habitat,
            conservationStatus = scan.conservationStatus,
            description = scan.description,
            funFacts = factsList
        )
    }

    private fun saveUriToInternalStorage(uri: Uri) {
        viewModelScope.launch {
            val path = copyUriToCache(uri)
            _localImagePath.value = path
        }
    }

    private suspend fun copyUriToCache(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val context = getApplication<Application>()
            val directory = File(context.filesDir, "images").apply { mkdirs() }
            val file = File(directory, "img_${UUID.randomUUID()}.jpg")
            
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            Log.e("AnimalClassifierVM", "Failed to cache image file", e)
            null
        }
    }

    fun runClassification() {
        val path = _localImagePath.value
        if (path == null) {
            _errorMessage.value = "Please select or capture a photo first."
            return
        }

        viewModelScope.launch {
            _isScanning.value = true
            _errorMessage.value = null
            _scanResult.value = null

            try {
                val bitmap = loadAndResizeBitmap(path)
                if (bitmap == null) {
                    _errorMessage.value = "Unable to process the selected image."
                    _isScanning.value = false
                    return@launch
                }

                val base64Image = withContext(Dispatchers.Default) {
                    bitmapToBase64(bitmap)
                }

                val prompt = """
                    Classify this animal species in the image.
                    Analyze the details carefully and return structured information. If there is no animal in the image, return a JSON with containing empty or standard values stating "No animal found".
                    You MUST respond with a raw JSON object only. No markdown formatting like ```json ... ```. Your response must strictly match this exact JSON structure:
                    {
                      "commonName": "Common Name of the Animal",
                      "scientificName": "Scientific Genus and Species",
                      "confidenceClassified": "high", 
                      "kingdom": "kingdom (e.g. Animalia)",
                      "phylum": "phylum (e.g. Chordata)",
                      "clazz": "class (e.g. Mammalia)",
                      "order": "order (e.g. Carnivora)",
                      "family": "family (e.g. Felidae)",
                      "genus": "genus (e.g. Panthera)",
                      "species": "species (e.g. P. leo)",
                      "diet": "Carnivore, Herbivore, or Omnivore",
                      "habitat": "Detailed habitat summary (e.g. tropical rainforest canopy)",
                      "conservationStatus": "Vulnerable",
                      "description": "2-3 sentence overview describing key behaviors, physical appearance, and characteristics of this animal species.",
                      "funFacts": [
                        "Interesting unique fact about its lifestyle or body.",
                        "Another interesting behavior or historical fun fact.",
                        "A neat taxonomic or physiological adaptation."
                      ]
                    }
                """.trimIndent()

                val systemInstruction = """
                    You are an expert wildlife biologist, taxonomist, and professional animal classification assistant.
                    Only output valid, parseable JSON documents matching the exact schema specified.
                    Do not prefix or suffix your response with markdown backticks or extra text explanation.
                """.trimIndent()

                val apiRequest = GeminiRequest(
                    contents = listOf(
                        ContentPart(
                            parts = listOf(
                                Part(text = prompt),
                                Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                            )
                        )
                    ),
                    generationConfig = GenerationConfig(
                        responseMimeType = "application/json",
                        temperature = 0.2f
                    ),
                    systemInstruction = ContentPart(
                        parts = listOf(Part(text = systemInstruction))
                    )
                )

                val apiKey = BuildConfig.GEMINI_API_KEY
                if (apiKey == "MY_GEMINI_API_KEY" || apiKey.isEmpty()) {
                    _errorMessage.value = "Gemini API Key is missing. Please add it via the AI Studio Secrets panel."
                    _isScanning.value = false
                    return@launch
                }

                val response = withContext(Dispatchers.IO) {
                    RetrofitClient.service.classifyImage(apiKey, apiRequest)
                }

                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawText != null) {
                    val sanitizedJson = sanitizeJsonString(rawText)
                    val classification = withContext(Dispatchers.Default) {
                        resultAdapter.fromJson(sanitizedJson)
                    }

                    if (classification != null && !classification.commonName.isNullOrEmpty() && classification.commonName != "No animal found") {
                        _scanResult.value = classification
                        // Save to history log database
                        saveToHistory(classification, path)
                    } else if (classification != null && classification.commonName == "No animal found") {
                        _errorMessage.value = "No animal could be identified in this image. Please capture a clearer picture."
                    } else {
                        _errorMessage.value = "Unable to classify the animal in the image. Please try again."
                    }
                } else {
                    _errorMessage.value = "Empty response received from classifier model."
                }

            } catch (e: Exception) {
                Log.e("AnimalClassifierVM", "Classification error", e)
                _errorMessage.value = "Error classifying image: ${e.localizedMessage ?: "Network Timeout"}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    private fun sanitizeJsonString(raw: String): String {
        var str = raw.trim()
        if (str.startsWith("```json")) {
            str = str.substringAfter("```json")
        } else if (str.startsWith("```")) {
            str = str.substringAfter("```")
        }
        if (str.endsWith("```")) {
            str = str.substringBeforeLast("```")
        }
        return str.trim()
    }

    private suspend fun saveToHistory(result: GeminiClassificationResult, path: String) = withContext(Dispatchers.IO) {
        val factsJsonAdapter = RetrofitClient.moshiInstance.adapter<List<String>>(
            com.squareup.moshi.Types.newParameterizedType(List::class.java, String::class.java)
        )
        val factsJson = factsJsonAdapter.toJson(result.funFacts ?: emptyList())

        val dbEntry = AnimalScan(
            commonName = result.commonName ?: "Unknown",
            scientificName = result.scientificName ?: "Unknown Species",
            confidenceClassified = result.confidenceClassified ?: "low",
            kingdom = result.kingdom ?: "Animalia",
            phylum = result.phylum ?: "Chordata",
            clazz = result.clazz ?: "UnknownClass",
            order = result.order ?: "Unknown",
            family = result.family ?: "Unknown",
            genus = result.genus ?: "Unknown",
            species = result.species ?: "Unknown",
            diet = result.diet ?: "Unknown",
            habitat = result.habitat ?: "Unknown",
            conservationStatus = result.conservationStatus ?: "Unknown",
            description = result.description ?: "No description provided.",
            funFactsJson = factsJson,
            localImagePath = path
        )

        scanDao.insertScan(dbEntry)
    }

    fun deleteHistoryEntry(scan: AnimalScan) {
        viewModelScope.launch(Dispatchers.IO) {
            // Delete the local cached file
            try {
                val file = File(scan.localImagePath)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                Log.e("AnimalClassifierVM", "Failed to delete cached image file", e)
            }
            
            scanDao.deleteScan(scan)
        }
    }

    private suspend fun loadAndResizeBitmap(path: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(path, options)

            val maxDim = 1024
            var scale = 1
            if (options.outHeight > maxDim || options.outWidth > maxDim) {
                scale = Math.max(options.outHeight / maxDim, options.outWidth / maxDim)
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = scale
            }
            BitmapFactory.decodeFile(path, decodeOptions)
        } catch (e: Exception) {
            Log.e("AnimalClassifierVM", "Failed to load/resize Bitmap", e)
            null
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        val byteArray = outputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }
}
