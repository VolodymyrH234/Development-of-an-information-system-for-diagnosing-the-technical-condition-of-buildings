package io

import model.DefectItem
import model.DiagnosticProject
import model.DoubleMatrix
import model.ExpertItem

@JsFun(
    """(filename, content, mimeType) => {
        const blob = new Blob([content], { type: mimeType });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = filename;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        URL.revokeObjectURL(url);
    }"""
)
internal external fun browserDownloadText(filename: String, content: String, mimeType: String)

@JsFun(
    """(accept, onLoaded) => {
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = accept;
        input.onchange = (e) => {
            const file = e.target.files[0];
            if (!file) return;
            const reader = new FileReader();
            reader.onload = (ev) => {
                onLoaded(file.name, String(ev.target.result || ''));
            };
            reader.readAsText(file, 'UTF-8');
        };
        input.click();
    }"""
)
internal external fun browserPickAndReadFile(accept: String, onLoaded: (String, String) -> Unit)

object JsonStorage {

    private fun escapeJson(value: String): String = buildString {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private fun unescapeJson(value: String): String = value
        .replace("\\n", "\n")
        .replace("\\r", "\r")
        .replace("\\t", "\t")
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")

    fun serializeProject(project: DiagnosticProject): String = buildString {
        appendLine("{")
        appendLine("  \"title\": \"${escapeJson(project.title)}\",")
        appendLine("  \"thresholdF\": ${project.thresholdF},")
        appendLine("  \"defects\": [")
        project.defects.forEachIndexed { idx, d ->
            val comma = if (idx < project.defects.lastIndex) "," else ""
            appendLine(
                "    {\"id\": \"${escapeJson(d.id)}\", \"code\": \"${escapeJson(d.code)}\", " +
                        "\"name\": \"${escapeJson(d.name)}\", \"description\": \"${escapeJson(d.description)}\"}$comma"
            )
        }
        appendLine("  ],")
        appendLine("  \"experts\": [")
        project.experts.forEachIndexed { idx, e ->
            val comma = if (idx < project.experts.lastIndex) "," else ""
            val rowScores = project.scores.row(idx).joinToString(", ")
            appendLine(
                "    {\"id\": \"${escapeJson(e.id)}\", \"code\": \"${escapeJson(e.code)}\", " +
                        "\"name\": \"${escapeJson(e.name)}\", \"position\": \"${escapeJson(e.position)}\", " +
                        "\"scores\": [$rowScores]}$comma"
            )
        }
        appendLine("  ]")
        append("}")
    }

    fun deserializeProject(json: String): DiagnosticProject {
        val title = Regex("\"title\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"")
            .find(json)?.groupValues?.get(1)?.let(::unescapeJson)
            ?: "Імпортований проєкт"

        val threshold = Regex("\"thresholdF\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?)")
            .find(json)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.50

        val defectsBlock = Regex("\"defects\"\\s*:\\s*\\[(.*?)]", RegexOption.DOT_MATCHES_ALL)
            .find(json)?.groupValues?.get(1)
            ?: throw IllegalArgumentException("Відсутній блок defects у JSON.")

        val objRegex = Regex("\\{(.*?)\\}", RegexOption.DOT_MATCHES_ALL)
        val defects = objRegex.findAll(defectsBlock).mapIndexed { idx, m ->
            val body = m.groupValues[1]
            val id = extractStringField(body, "id") ?: "d${idx + 1}"
            val code = extractStringField(body, "code") ?: "m${idx + 1}"
            val name = extractStringField(body, "name") ?: "Ознака ${idx + 1}"
            val desc = extractStringField(body, "description") ?: ""
            DefectItem(id, code, name, desc)
        }.toList()

        val expertsBlock = Regex("\"experts\"\\s*:\\s*\\[(.*)]", RegexOption.DOT_MATCHES_ALL)
            .find(json)?.groupValues?.get(1)
            ?: throw IllegalArgumentException("Відсутній блок experts у JSON.")

        val experts = mutableListOf<ExpertItem>()
        val matrixRows = mutableListOf<List<Double>>()

        objRegex.findAll(expertsBlock).forEachIndexed { idx, m ->
            val body = m.groupValues[1]
            val id = extractStringField(body, "id") ?: "e${idx + 1}"
            val code = extractStringField(body, "code") ?: "h${idx + 1}"
            val name = extractStringField(body, "name") ?: "Експерт ${idx + 1}"
            val pos = extractStringField(body, "position") ?: ""
            val scoresRaw = Regex("\"scores\"\\s*:\\s*\\[(.*?)]", RegexOption.DOT_MATCHES_ALL)
                .find(body)?.groupValues?.get(1)
                ?: throw IllegalArgumentException("Відсутні оцінки для експерта $code.")

            val scores = scoresRaw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { it.toDouble() }

            experts.add(ExpertItem(id, code, name, pos))
            matrixRows.add(scores)
        }

        require(defects.size >= 2 && experts.size >= 2) {
            "У файлі має бути щонайменше 2 ознаки пошкоджень і 2 експерти."
        }
        require(matrixRows.all { it.size == defects.size }) {
            "Кількість оцінок кожного експерта має збігатися з кількістю ознак (${defects.size})."
        }

        return DiagnosticProject(
            title = title,
            thresholdF = threshold,
            defects = defects,
            experts = experts,
            scores = DoubleMatrix.of(matrixRows)
        )
    }

    private fun extractStringField(objectBody: String, fieldName: String): String? {
        val match = Regex("\"$fieldName\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"").find(objectBody)
        return match?.groupValues?.get(1)?.let(::unescapeJson)
    }

    fun downloadProjectJson(project: DiagnosticProject) {
        val safeName = project.title.replace(Regex("[^a-zA-Zа-яА-ЯіІїЇєЄ0-9_-]"), "_").take(40)
        browserDownloadText(
            filename = "${safeName.ifEmpty { "diagnostics" }}.json",
            content = serializeProject(project),
            mimeType = "application/json;charset=utf-8"
        )
    }

    fun pickAndLoadProjectJson(
        onSuccess: (DiagnosticProject) -> Unit,
        onError: (String) -> Unit
    ) {
        browserPickAndReadFile(".json,application/json") { _, content ->
            try {
                onSuccess(deserializeProject(content))
            } catch (ex: Exception) {
                onError(ex.message ?: "Невідома помилка читання JSON.")
            }
        }
    }
}