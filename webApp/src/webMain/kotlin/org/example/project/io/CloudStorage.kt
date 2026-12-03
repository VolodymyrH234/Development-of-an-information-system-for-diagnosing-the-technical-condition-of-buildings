package io

import model.DiagnosticProject
import model.StoredProjectSummary
import kotlin.random.Random

@JsFun(
    """(key, value) => {
        try {
            window.localStorage.setItem(key, value);
            return true;
        } catch (e) {
            return false;
        }
    }"""
)
private external fun storageSetItem(key: String, value: String): Boolean

@JsFun(
    """(key) => {
        try {
            return window.localStorage.getItem(key);
        } catch (e) {
            return null;
        }
    }"""
)
private external fun storageGetItem(key: String): String?

@JsFun(
    """(key) => {
        try {
            window.localStorage.removeItem(key);
        } catch (e) {}
    }"""
)
private external fun storageRemoveItem(key: String)

/**
 * Постійне сховище проєктів у браузері (Web LocalStorage) з підтримкою списку збережених об'єктів.
 */
object CloudStorage {

    private const val INDEX_KEY = "isdb_saved_projects_index_v1"
    private const val ITEM_PREFIX = "isdb_project_"

    fun saveProject(project: DiagnosticProject): Boolean {
        val existingKeys = readIndexKeys().toMutableList()
        // Якщо вже є проєкт з такою самою назвою — оновлюємо його
        val matchingKey = existingKeys.firstOrNull { key ->
            loadProject(key)?.title?.equals(project.title, ignoreCase = true) == true
        }
        val targetKey = matchingKey ?: "$ITEM_PREFIX${Random.nextInt(100_000, 999_999)}"
        val json = JsonStorage.serializeProject(project)
        val saved = storageSetItem(targetKey, json)
        if (saved && targetKey !in existingKeys) {
            existingKeys.add(0, targetKey)
            writeIndexKeys(existingKeys)
        }
        return saved
    }

    fun loadProject(key: String): DiagnosticProject? {
        val raw = storageGetItem(key) ?: return null
        return try {
            JsonStorage.deserializeProject(raw)
        } catch (_: Exception) {
            null
        }
    }

    fun deleteProject(key: String) {
        storageRemoveItem(key)
        val updated = readIndexKeys().filter { it != key }
        writeIndexKeys(updated)
    }

    fun listProjects(): List<StoredProjectSummary> {
        return readIndexKeys().mapNotNull { key ->
            val proj = loadProject(key) ?: return@mapNotNull null
            StoredProjectSummary(
                key = key,
                title = proj.title,
                expertsCount = proj.experts.size,
                defectsCount = proj.defects.size
            )
        }
    }

    private fun readIndexKeys(): List<String> {
        val raw = storageGetItem(INDEX_KEY) ?: return emptyList()
        return raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun writeIndexKeys(keys: List<String>) {
        storageSetItem(INDEX_KEY, keys.joinToString("|"))
    }
}