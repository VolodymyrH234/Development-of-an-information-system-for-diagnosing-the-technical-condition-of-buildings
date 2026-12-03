package io

import model.DefectItem
import model.DiagnosticProject
import model.DiagnosticReport
import model.DoubleMatrix
import model.ExpertItem
import model.fmt

object ExcelCsvStorage {

    /**
     * Формує CSV з UTF-8 BOM та роздільником ';' для коректного відкриття в Microsoft Excel.
     */
    fun buildReportCsv(report: DiagnosticReport): String = buildString {
        append('\uFEFF') // BOM для Excel (кирилиця у UTF-8)
        val p = report.project
        appendLine("ОБ'ЄКТ;${p.title.replace(";", ",")}")
        appendLine("ПОРІГ_F;${p.thresholdF}")
        appendLine()

        // 1. Вхідні дані
        append("Код;Експерт")
        p.defects.forEach { append(";${it.code.replace(";", ",")}") }
        appendLine()

        append("# ОЗНАКИ;")
        p.defects.forEach { append(";${it.name.replace(";", ",")}") }
        appendLine()

        p.experts.forEachIndexed { idx, exp ->
            append("${exp.code.replace(";", ",")};${exp.name.replace(";", ",")}")
            p.scores.row(idx).forEach { s -> append(";${s.fmt(4)}") }
            appendLine()
        }

        append("Середнє A_j;")
        report.defectMeansA.forEach { a -> append(";${a.fmt(4)}") }
        appendLine()
        appendLine()

        // 2. Компетентність експертів
        appendLine("КОМПЕТЕНТНІСТЬ ЕКСПЕРТІВ")
        appendLine("Код;Експерт;Середнє відхилення AVG;Ранг компетентності;Позиція у кортежі D*")
        report.competenceTable.forEach { row ->
            appendLine(
                "${row.expert.code};${row.expert.name};${row.avgDeviation.fmt(6)};" +
                        "${row.competenceRank.fmt(2)};${row.competenceOrderPosition}"
            )
        }
        appendLine()

        // 3. Ітерації та підсумкові ваги
        report.iterations.forEach { step ->
            appendLine("ІТЕРАЦІЯ ${step.iterationNumber};F = ${step.coefficientF.fmt(6)};Узгоджено = ${step.isConcordant}")
            appendLine("Ознака;Визначення;Сума рангів Q_j;Ваговий коефіцієнт a_j;Відхилення (Q_j - T);Квадрат відхилення")
            p.defects.forEachIndexed { j, d ->
                appendLine(
                    "${d.code};${d.name};${step.rankSumsQ[j].fmt(2)};${step.weights[j].fmt(6)};" +
                            "${step.deviationsFromT[j].fmt(4)};${step.squaredDeviations[j].fmt(4)}"
                )
            }
            step.excludedExpert?.let {
                appendLine("Виключено експерта;${it.expert.code} (${it.expert.name})")
            }
            appendLine()
        }
    }

    fun parseCsvToProject(fileName: String, content: String): DiagnosticProject {
        val cleanContent = content.removePrefix("\uFEFF")
        val lines = cleanContent.lines().filter { it.isNotBlank() }
        var title = fileName.substringBeforeLast('.')
        var threshold = 0.50
        var defectCodes = listOf<String>()
        var defectNames = listOf<String>()
        val experts = mutableListOf<ExpertItem>()
        val rows = mutableListOf<List<Double>>()

        for (rawLine in lines) {
            val sep = if (rawLine.contains(';')) ';' else ','
            val parts = rawLine.split(sep).map { it.trim() }
            if (parts.isEmpty()) continue

            when {
                parts[0].equals("ОБ'ЄКТ", ignoreCase = true) || parts[0].equals("# TITLE", ignoreCase = true) -> {
                    if (parts.size >= 2 && parts[1].isNotEmpty()) title = parts[1]
                }
                parts[0].equals("ПОРІГ_F", ignoreCase = true) -> {
                    parts.getOrNull(1)?.replace(',', '.')?.toDoubleOrNull()?.let { threshold = it }
                }
                parts[0].equals("# ОЗНАКИ", ignoreCase = true) || parts[0].equals("# DEFECT_NAMES", ignoreCase = true) -> {
                    defectNames = parts.drop(2)
                }
                parts[0].equals("Код", ignoreCase = true) || parts[0].equals("Code", ignoreCase = true) -> {
                    defectCodes = parts.drop(2).filter { it.isNotEmpty() }
                }
                parts[0].equals("КОМПЕТЕНТНІСТЬ ЕКСПЕРТІВ", ignoreCase = true) ||
                        parts[0].startsWith("ІТЕРАЦІЯ", ignoreCase = true) -> {
                    break // Зупиняємось, якщо відкрито повний експортований звіт
                }
                parts[0].startsWith("#") ||
                        parts[0].equals("Середнє A_j", ignoreCase = true) -> {
                    // Пропускаємо службові рядки
                }
                parts.size >= 4 -> {
                    val code = parts[0]
                    val name = parts[1]
                    val parsedScores = parts.drop(2)
                        .takeWhile { it.isNotEmpty() }
                        .mapNotNull { it.replace(',', '.').toDoubleOrNull() }
                    if (parsedScores.size >= 2) {
                        val idx = experts.size + 1
                        experts.add(ExpertItem("e$idx", code, name))
                        rows.add(parsedScores)
                    }
                }
            }
        }

        val m = if (defectCodes.isNotEmpty()) defectCodes.size else rows.firstOrNull()?.size ?: 0
        require(m >= 2 && experts.size >= 2) {
            "CSV-файл має містити щонайменше 2 ознаки та 2 експертів."
        }
        require(rows.all { it.size == m }) {
            "Усі рядки експертів повинні мати однакову кількість оцінок ($m)."
        }

        val defects = (0 until m).map { j ->
            DefectItem(
                id = "d${j + 1}",
                code = defectCodes.getOrElse(j) { "m${j + 1}" },
                name = defectNames.getOrElse(j) { "Ознака ${j + 1}" }
            )
        }

        return DiagnosticProject(
            title = title,
            thresholdF = threshold,
            defects = defects,
            experts = experts,
            scores = DoubleMatrix.of(rows)
        )
    }

    fun downloadReportCsv(report: DiagnosticReport) {
        val safeName = report.project.title.replace(Regex("[^a-zA-Zа-яА-ЯіІїЇєЄ0-9_-]"), "_").take(40)
        browserDownloadText(
            filename = "${safeName.ifEmpty { "report" }}.csv",
            content = buildReportCsv(report),
            mimeType = "text/csv;charset=utf-8"
        )
    }

    fun pickAndLoadCsv(
        onSuccess: (DiagnosticProject) -> Unit,
        onError: (String) -> Unit
    ) {
        browserPickAndReadFile(".csv,.tsv,.txt,text/csv") { fileName, content ->
            try {
                onSuccess(parseCsvToProject(fileName, content))
            } catch (ex: Exception) {
                onError(ex.message ?: "Помилка читання CSV.")
            }
        }
    }
}