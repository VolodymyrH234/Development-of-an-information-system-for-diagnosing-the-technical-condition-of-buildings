package controller

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.CloudStorage
import io.ExcelCsvStorage
import io.JsonStorage
import model.DefectItem
import model.DiagnosticProject
import model.DiagnosticReport
import model.DoubleMatrix
import model.ExpertItem
import model.StoredProjectSummary

enum class AppScreen(val title: String) {
    DIAGNOSTICS("Діагностика та розрахунок"),
    CATALOGS("Довідники та сховище")
}

class AppController {

    var currentScreen by mutableStateOf(AppScreen.DIAGNOSTICS)
        private set

    var project by mutableStateOf(createConcordantPreset())
        private set

    var report by mutableStateOf<DiagnosticReport?>(null)
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set

    var savedProjects by mutableStateOf<List<StoredProjectSummary>>(emptyList())
        private set

    init {
        recalculate()
        refreshSavedProjects()
    }

    fun selectScreen(screen: AppScreen) {
        currentScreen = screen
    }

    fun clearStatus() {
        statusMessage = null
    }

    fun updateTitle(newTitle: String) {
        project = project.copy(title = newTitle)
    }

    fun updateThreshold(newThreshold: Double) {
        val clamped = newThreshold.coerceIn(0.05, 0.99)
        project = project.copy(thresholdF = clamped)
        recalculate()
    }

    fun updateScore(expertIndex: Int, defectIndex: Int, value: Double) {
        if (value < 0.0 || value.isNaN()) return
        val updatedScores = project.scores.withCellUpdated(expertIndex, defectIndex, value)
        project = project.copy(scores = updatedScores)
        recalculate()
    }

    fun addExpert(code: String = "", name: String = "", position: String = "") {
        val nextNum = project.experts.size + 1
        val finalCode = code.trim().ifEmpty { "h$nextNum" }
        val finalName = name.trim().ifEmpty { "Експерт $nextNum" }
        val newExpert = ExpertItem(
            id = "exp_${nextNum}_${project.experts.hashCode()}",
            code = finalCode,
            name = finalName,
            position = position.trim()
        )
        val defaultRow = List(project.defects.size) { 0.15 }
        project = project.copy(
            experts = project.experts + newExpert,
            scores = project.scores.withRowAdded(defaultRow)
        )
        recalculate()
        statusMessage = "Додано експерта: $finalCode ($finalName)"
    }

    fun updateExpert(index: Int, code: String, name: String, position: String) {
        if (index !in project.experts.indices) return
        val updatedList = project.experts.mapIndexed { idx, item ->
            if (idx == index) item.copy(code = code, name = name, position = position) else item
        }
        project = project.copy(experts = updatedList)
        recalculate()
    }

    fun removeExpert(index: Int) {
        if (project.experts.size <= 2) {
            statusMessage = "У комісії має залишатися щонайменше 2 експерти."
            return
        }
        val removed = project.experts[index]
        project = project.copy(
            experts = project.experts.filterIndexed { idx, _ -> idx != index },
            scores = project.scores.withRowRemoved(index)
        )
        recalculate()
        statusMessage = "Видалено експерта: ${removed.code}"
    }

    fun addDefect(code: String = "", name: String = "", description: String = "") {
        val nextNum = project.defects.size + 1
        val finalCode = code.trim().ifEmpty { "m$nextNum" }
        val finalName = name.trim().ifEmpty { "Ознака пошкодження $nextNum" }
        val newDefect = DefectItem(
            id = "def_${nextNum}_${project.defects.hashCode()}",
            code = finalCode,
            name = finalName,
            description = description.trim()
        )
        project = project.copy(
            defects = project.defects + newDefect,
            scores = project.scores.withColumnAdded(0.15)
        )
        recalculate()
        statusMessage = "Додано ознаку пошкодження: $finalCode ($finalName)"
    }

    fun updateDefect(index: Int, code: String, name: String, description: String) {
        if (index !in project.defects.indices) return
        val updatedList = project.defects.mapIndexed { idx, item ->
            if (idx == index) item.copy(code = code, name = name, description = description) else item
        }
        project = project.copy(defects = updatedList)
        recalculate()
    }

    fun removeDefect(index: Int) {
        if (project.defects.size <= 2) {
            statusMessage = "Має залишатися щонайменше 2 ознаки пошкоджень."
            return
        }
        val removed = project.defects[index]
        project = project.copy(
            defects = project.defects.filterIndexed { idx, _ -> idx != index },
            scores = project.scores.withColumnRemoved(index)
        )
        recalculate()
        statusMessage = "Видалено ознаку: ${removed.code}"
    }

    fun recalculate() {
        try {
            report = RefinementController.runDiagnostics(project)
        } catch (ex: Exception) {
            statusMessage = "Помилка розрахунку: ${ex.message}"
        }
    }

    fun loadPreset(presetIndex: Int) {
        project = when (presetIndex) {
            0 -> createConcordantPreset()
            1 -> createNonConcordantPreset()
            else -> createTwoIterationPreset()
        }
        recalculate()
        statusMessage = "Завантажено набір даних: ${project.title}"
    }

    // --- Операції вводу/виводу (IO) ---

    fun exportJson() {
        JsonStorage.downloadProjectJson(project)
        statusMessage = "Проєкт експортовано у файл JSON."
    }

    fun importJson() {
        JsonStorage.pickAndLoadProjectJson(
            onSuccess = { loaded ->
                project = loaded
                recalculate()
                statusMessage = "Успішно завантажено JSON: ${loaded.title}"
            },
            onError = { err ->
                statusMessage = "Помилка імпорту JSON: $err"
            }
        )
    }

    fun exportExcelCsv() {
        val currentReport = report ?: RefinementController.runDiagnostics(project)
        ExcelCsvStorage.downloadReportCsv(currentReport)
        statusMessage = "Таблицю та звіт експортовано у CSV для Excel."
    }

    fun importExcelCsv() {
        ExcelCsvStorage.pickAndLoadCsv(
            onSuccess = { loaded ->
                project = loaded
                recalculate()
                statusMessage = "Успішно імпортовано CSV: ${loaded.title}"
            },
            onError = { err ->
                statusMessage = "Помилка імпорту CSV: $err"
            }
        )
    }

    fun saveToCloudStorage() {
        val ok = CloudStorage.saveProject(project)
        refreshSavedProjects()
        statusMessage = if (ok) {
            "Проєкт «${project.title}» збережено у локальному сховищі браузера."
        } else {
            "Не вдалося зберегти проєкт у сховище."
        }
    }

    fun loadFromCloudStorage(key: String) {
        val loaded = CloudStorage.loadProject(key)
        if (loaded != null) {
            project = loaded
            recalculate()
            currentScreen = AppScreen.DIAGNOSTICS
            statusMessage = "Відкрито збережений проєкт: ${loaded.title}"
        } else {
            statusMessage = "Не вдалося прочитати збережений проєкт."
        }
    }

    fun deleteFromCloudStorage(key: String) {
        CloudStorage.deleteProject(key)
        refreshSavedProjects()
        statusMessage = "Запис видалено зі сховища."
    }

    fun refreshSavedProjects() {
        savedProjects = CloudStorage.listProjects()
    }

    companion object {
        fun createConcordantPreset(): DiagnosticProject = DiagnosticProject(
            title = "Будівля 1 — Узгоджена експертиза",
            thresholdF = 0.50,
            defects = listOf(
                DefectItem("d1", "m1", "Тріщина в цоколі", "Пошкодження цокольної частини"),
                DefectItem("d2", "m2", "Тріщина в стіні", "Вертикальні та похилі тріщини стін"),
                DefectItem("d3", "m3", "Тріщина в плиті", "Деформація плити перекриття"),
                DefectItem("d4", "m4", "Тріщина в балці", "Пошкодження несучої балки")
            ),
            experts = listOf(
                ExpertItem("e1", "h1", "Експерт 1", "Провідний інженер"),
                ExpertItem("e2", "h2", "Експерт 2", "Головний конструктор"),
                ExpertItem("e3", "h3", "Експерт 3", "Інженер-діагност"),
                ExpertItem("e4", "h4", "Експерт 4", "Експерт з обстежень"),
                ExpertItem("e5", "h5", "Експерт 5", "Інженер-будівельник")
            ),
            scores = DoubleMatrix.of(
                listOf(
                    listOf(0.41, 0.31, 0.10, 0.16),
                    listOf(0.67, 0.33, 0.05, 0.17),
                    listOf(0.15, 0.21, 0.13, 0.21),
                    listOf(0.44, 0.23, 0.13, 0.66),
                    listOf(0.33, 0.40, 0.05, 0.21)
                )
            )
        )

        fun createNonConcordantPreset(): DiagnosticProject = DiagnosticProject(
            title = "Будівля 1 — Ітеративне уточнення (4 кроки)",
            thresholdF = 0.50,
            defects = listOf(
                DefectItem("d1", "m1", "Тріщина в цоколі", "Пошкодження цокольної частини"),
                DefectItem("d2", "m2", "Тріщина в стіні", "Вертикальні та похилі тріщини стін"),
                DefectItem("d3", "m3", "Тріщина в плиті", "Деформація плити перекриття"),
                DefectItem("d4", "m4", "Тріщина в балці", "Пошкодження несучої балки")
            ),
            experts = listOf(
                ExpertItem("e1", "h1", "Експерт 1", "Провідний інженер"),
                ExpertItem("e2", "h2", "Експерт 2", "Головний конструктор"),
                ExpertItem("e3", "h3", "Експерт 3", "Інженер-діагност"),
                ExpertItem("e4", "h4", "Експерт 4", "Експерт з обстежень"),
                ExpertItem("e5", "h5", "Експерт 5", "Інженер-будівельник")
            ),
            scores = DoubleMatrix.of(
                listOf(
                    listOf(0.26, 0.31, 0.11, 0.41),
                    listOf(0.31, 0.42, 0.21, 0.12),
                    listOf(0.02, 0.09, 0.11, 0.22),
                    listOf(0.44, 0.23, 0.34, 0.26),
                    listOf(0.18, 0.31, 0.23, 0.05)
                )
            )
        )

        fun createTwoIterationPreset(): DiagnosticProject = DiagnosticProject(
            title = "Складська будівля — 2 ітерації",
            thresholdF = 0.50,
            defects = listOf(
                DefectItem("d1", "m1", "Тріщина в цоколі фундаменту"),
                DefectItem("d2", "m2", "Тріщина в стіні"),
                DefectItem("d3", "m3", "Тріщина в плиті перекриття"),
                DefectItem("d4", "m4", "Тріщина в кроквяних балках")
            ),
            experts = listOf(
                ExpertItem("e1", "h1", "Експерт 1", "Керівник групи"),
                ExpertItem("e2", "h2", "Експерт 2", "Головний інженер"),
                ExpertItem("e3", "h3", "Експерт 3", "Інженер І категорії"),
                ExpertItem("e4", "h4", "Експерт 4", "Інженер-обстежувач"),
                ExpertItem("e5", "h5", "Експерт 5", "Молодший спеціаліст")
            ),
            scores = DoubleMatrix.of(
                listOf(
                    listOf(0.41, 0.21, 0.10, 0.16),
                    listOf(0.37, 0.33, 0.08, 0.17),
                    listOf(0.05, 0.11, 0.33, 0.21),
                    listOf(0.44, 0.23, 0.13, 0.06),
                    listOf(0.33, 0.30, 0.05, 0.21)
                )
            )
        )
    }
}