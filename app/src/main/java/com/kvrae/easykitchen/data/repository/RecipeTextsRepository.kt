package com.kvrae.easykitchen.data.repository

import android.util.Log
import com.kvrae.easykitchen.data.remote.datasource.TranslationRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.RecipeTranslations
import com.kvrae.easykitchen.domain.model.RecipeTexts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

interface RecipeTextsRepository {
    /** Recipe texts in the chosen language, English until they are loaded. */
    val texts: StateFlow<RecipeTexts>

    /** Switches to [language]: the copy on the phone first, then the server's if it is newer. */
    suspend fun use(language: String)

    /** Like [use], but asks the server again: there are new recipes. */
    suspend fun refresh(language: String)
}

class RecipeTextsRepositoryImpl(
    private val remote: TranslationRemoteDataSource,
    private val folder: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : RecipeTextsRepository {

    private val _texts = MutableStateFlow(RecipeTexts.English)
    override val texts: StateFlow<RecipeTexts> = _texts.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }

    /** Languages already compared with the server since the app started. */
    private val checked = mutableSetOf<String>()

    override suspend fun use(language: String) {
        if (language !in RecipeTexts.TRANSLATED) {
            _texts.value = RecipeTexts.English
            return
        }
        if (_texts.value.language != language) {
            _texts.value = withContext(io) { readSaved(language) } ?: RecipeTexts.English
        }
        if (language in checked) return
        try {
            val isLoaded = _texts.value.language == language
            val fresh = withContext(io) {
                val known = if (isLoaded) versionFile(language).takeIf { it.exists() }?.readText() else null
                remote.download(language, known)?.let { download ->
                    // Read before saving, so that a broken answer never replaces a good copy
                    parse(language, download.json).also { save(language, download.json, download.version) }
                }
            }
            if (fresh != null) _texts.value = fresh
            checked += language
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline or a sleeping server: keep what is on the phone, or English
            Log.w("RecipeTextsRepository", "Couldn't update the $language recipe texts: ${e.javaClass.simpleName}")
        }
    }

    override suspend fun refresh(language: String) {
        checked -= language
        use(language)
    }

    private fun readSaved(language: String): RecipeTexts? = try {
        textFile(language).takeIf { it.exists() }?.let { parse(language, it.readText()) }
    } catch (e: Exception) {
        Log.w("RecipeTextsRepository", "Couldn't read the saved $language recipe texts: ${e.javaClass.simpleName}")
        null
    }

    private fun parse(language: String, text: String) =
        json.decodeFromString<RecipeTranslations>(text).toTexts(language)

    private fun save(language: String, text: String, version: String?) {
        folder.mkdirs()
        // No version until the new text is in place: the worst that can happen is downloading it again
        versionFile(language).delete()
        val temporary = File(folder, "$language.tmp")
        temporary.writeText(text)
        if (temporary.renameTo(textFile(language)) && version != null) versionFile(language).writeText(version)
    }

    private fun textFile(language: String) = File(folder, "$language.json")
    private fun versionFile(language: String) = File(folder, "$language.version")
}
