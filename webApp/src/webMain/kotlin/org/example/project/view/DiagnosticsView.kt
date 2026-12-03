package view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import controller.AppController
import model.DiagnosticReport
import model.fmt

@Composable
fun DiagnosticsView(controller: AppController) {
    val project = controller.project
    val report = controller.report
    val mainScroll = rememberScrollState()

    var thresholdText by remember(project.thresholdF) { mutableStateOf(project.thresholdF.fmt(2)) }
    var selectedResultTab by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(mainScroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Панель керування проєктом та експорту/імпорту
        SectionCard(
            title = "Параметри обстеження та операції з файлами",
            subtitle = "Підтримується довільна кількість експертів (h >= 2) та ознак пошкоджень (m >= 2)"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = project.title,
                    onValueChange = { controller.updateTitle(it) },
                    label = { Text("Назва об'єкта дослідження") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { raw ->
                        thresholdText = raw
                        raw.replace(',', '.').toDoubleOrNull()?.let { controller.updateThreshold(it) }
                    },
                    label = { Text("Поріг F") },
                    singleLine = true,
                    modifier = Modifier.width(110.dp)
                )

                Button(onClick = { controller.recalculate() }) {
                    Text("Перерахувати")
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(onClick = { controller.importJson() }) {
                    Text("Імпорт JSON")
                }
                FilledTonalButton(onClick = { controller.exportJson() }) {
                    Text("Експорт JSON")
                }
                FilledTonalButton(onClick = { controller.importExcelCsv() }) {
                    Text("Імпорт CSV (Excel)")
                }
                FilledTonalButton(onClick = { controller.exportExcelCsv() }) {
                    Text("Експорт звіту CSV")
                }
                OutlinedButton(onClick = { controller.saveToCloudStorage() }) {
                    Text("Зберегти у браузері")
                }
            }
        }

        // 2. Редагована матриця експертних оцінок
        SectionCard(
            title = "Вхідна матриця експертних оцінок Y = ||a_tj|| (${project.experts.size} × ${project.defects.size})",
            subtitle = "Змінюйте оцінки безпосередньо в комірках — розрахунок оновлюється миттєво",
            headerAction = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { controller.addExpert() }) { Text("+ Експерт") }
                    OutlinedButton(onClick = { controller.addDefect() }) { Text("+ Ознака") }
                }
            }
        ) {
            val matrixScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(matrixScroll)
                    .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
            ) {
                // Шапка матриці
                Row(
                    modifier = Modifier.background(Color(0xFFF1F5F9)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.width(70.dp).padding(10.dp)) {
                        Text("Код", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                    Box(Modifier.width(180.dp).padding(10.dp)) {
                        Text("Експерт", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                    project.defects.forEachIndexed { defIdx, defect ->
                        Box(Modifier.width(150.dp).padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = defect.code,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = defect.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF64748B),
                                        maxLines = 1
                                    )
                                }
                                TextButton(
                                    onClick = { controller.removeDefect(defIdx) },
                                    enabled = project.defects.size > 2,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Text(
                                        text = "×",
                                        color = if (project.defects.size > 2) Color(0xFFDC2626) else Color.Gray,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Box(Modifier.width(90.dp).padding(10.dp)) {
                        Text("Дії", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                }
                HorizontalDivider(color = Color(0xFFCBD5E1))

                // Рядки експертів
                project.experts.forEachIndexed { expIdx, expert ->
                    Row(
                        modifier = Modifier.background(if (expIdx % 2 == 1) Color(0xFFFAFAFA) else Color.White),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.width(70.dp).padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(expert.code, fontWeight = FontWeight.SemiBold)
                        }
                        Box(Modifier.width(180.dp).padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(expert.name, style = MaterialTheme.typography.bodyMedium)
                        }
                        project.defects.forEachIndexed { defIdx, _ ->
                            val currentVal = project.scores[expIdx, defIdx]
                            var cellText by remember(expIdx, defIdx, currentVal) {
                                mutableStateOf(currentVal.toString())
                            }
                            Box(Modifier.width(150.dp).padding(horizontal = 8.dp, vertical = 4.dp)) {
                                OutlinedTextField(
                                    value = cellText,
                                    onValueChange = { raw ->
                                        cellText = raw
                                        val parsed = raw.replace(',', '.').toDoubleOrNull()
                                        if (parsed != null && parsed >= 0.0) {
                                            controller.updateScore(expIdx, defIdx, parsed)
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Box(Modifier.width(90.dp).padding(horizontal = 6.dp)) {
                            TextButton(
                                onClick = { controller.removeExpert(expIdx) },
                                enabled = project.experts.size > 2
                            ) {
                                Text("×", color = if (project.experts.size > 2) Color(0xFFDC2626) else Color.Gray)
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                }

                // Рядок середніх значень A_j
                if (report != null) {
                    Row(
                        modifier = Modifier.background(Color(0xFFEFF6FF)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.width(70.dp).padding(10.dp)) {
                            Text("A_j", fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                        }
                        Box(Modifier.width(180.dp).padding(10.dp)) {
                            Text("Середнє групи", fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                        }
                        report.defectMeansA.forEach { meanVal ->
                            Box(Modifier.width(150.dp).padding(10.dp)) {
                                Text(
                                    text = meanVal.fmt(4),
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1D4ED8)
                                )
                            }
                        }
                        Box(Modifier.width(90.dp))
                    }
                }
            }
        }

        // 3. Зведений блок результатів та вкладки по етапах
        if (report != null) {
            ResultsSection(
                report = report,
                selectedTab = selectedResultTab,
                onSelectTab = { selectedResultTab = it }
            )
        }
    }
}

@Composable
private fun ResultsSection(
    report: DiagnosticReport,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val finalStep = report.finalIteration
    val defects = report.project.defects

    SectionCard(
        title = "Результати діагностики та оцінювання узгодженості",
        subtitle = "Коефіцієнт конкордації Кендалла з урахуванням зв'язаних рангів та компетентності експертів",
        headerAction = {
            ConcordanceBadge(
                coefficientF = finalStep.coefficientF,
                thresholdF = report.project.thresholdF,
                isConcordant = report.isConcordant
            )
        }
    ) {
        // Ключові метрики у вигляді плиток
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricChip(
                label = "Підсумковий коефіцієнт F",
                value = finalStep.coefficientF.fmt(6),
                accentColor = if (report.isConcordant) Color(0xFF16A34A) else Color(0xFFD97706),
                modifier = Modifier.weight(1f)
            )
            MetricChip(
                label = "Виконано ітерацій",
                value = "${report.iterations.size}",
                modifier = Modifier.weight(1f)
            )
            MetricChip(
                label = "Узгоджений склад групи",
                value = "${finalStep.activeExperts.size} з ${report.project.experts.size} експертів",
                modifier = Modifier.weight(1f)
            )
            val bestIdx = finalStep.weights.indices.maxByOrNull { finalStep.weights[it] } ?: 0
            MetricChip(
                label = "Найвагоміша ознака",
                value = "${defects[bestIdx].code} (a = ${finalStep.weights[bestIdx].fmt(3)})",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(16.dp))

        val tabs = listOf(
            "Підсумкові ваги a_j",
            "Етап 2: Компетентність (D*)",
            "Етап 3: Ранги та поправки T_t",
            "Етап 4: Ітерації (${report.iterations.size})"
        )

        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { onSelectTab(idx) },
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        when (selectedTab) {
            0 -> FinalWeightsTab(report)
            1 -> CompetenceTab(report)
            2 -> RanksAndTiesTab(report)
            3 -> IterationsTab(report)
        }
    }
}

@Composable
private fun FinalWeightsTab(report: DiagnosticReport) {
    val finalStep = report.finalIteration
    val defects = report.project.defects
    val activeCodes = finalStep.activeExperts.joinToString(", ") { "${it.expert.code} (${it.expert.name})" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Узгоджена експертна група: $activeCodes",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF334155)
        )

        val sortedIndices = defects.indices.sortedByDescending { finalStep.weights[it] }
        sortedIndices.forEachIndexed { rankPos, j ->
            val weight = finalStep.weights[j]
            val defect = defects[j]
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFF8FAFC),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${rankPos + 1}. ${defect.code} — ${defect.name}",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Q_${j + 1} = ${finalStep.rankSumsQ[j].fmt(2)}  |  a_${j + 1} = ${weight.fmt(4)} (${(weight * 100).fmt(1)}%)",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { weight.toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF2563EB),
                        trackColor = Color(0xFFE2E8F0)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompetenceTab(report: DiagnosticReport) {
    val defects = report.project.defects
    val headers = buildList {
        add("Код" to 70.dp)
        add("Експерт" to 170.dp)
        defects.forEachIndexed { j, _ -> add("delta_${j + 1}" to 95.dp) }
        add("AVG_delta" to 110.dp)
        add("Ранг комп." to 105.dp)
        add("Поз. D*" to 85.dp)
    }

    val rows = report.competenceTable.map { row ->
        buildList {
            add(row.expert.code)
            add(row.expert.name)
            row.deviations.forEach { d -> add(d.fmt(4)) }
            add(row.avgDeviation.fmt(6))
            add(row.competenceRank.fmt(2))
            add(row.competenceOrderPosition.toString())
        }
    }

    val tupleText = report.competenceTuple.joinToString("  ->  ") {
        "${it.expert.code} (${it.avgDeviation.fmt(4)})"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Кортеж компетентності D* (від найкомпетентнішого до найменш компетентного): $tupleText",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E293B)
        )
        ReadOnlyDataTable(headers = headers, rows = rows)
    }
}

@Composable
private fun RanksAndTiesTab(report: DiagnosticReport) {
    val firstIter = report.iterations.first()
    val defects = report.project.defects

    val headers = buildList {
        add("Ознака" to 80.dp)
        add("Визначення" to 210.dp)
        firstIter.activeExperts.forEach { exp -> add(exp.expert.code to 80.dp) }
        add("Сума Q_j" to 95.dp)
        add("Вага a_j" to 100.dp)
    }

    val rows = buildList {
        defects.forEachIndexed { j, d ->
            add(
                buildList {
                    add(d.code)
                    add(d.name)
                    firstIter.activeExperts.indices.forEach { t -> add(firstIter.rankMatrix[t][j].fmt(2)) }
                    add(firstIter.rankSumsQ[j].fmt(2))
                    add(firstIter.weights[j].fmt(4))
                }
            )
        }
        // Рядок поправок на зв'язані ранги T_t
        add(
            buildList {
                add("T_t")
                add("Поправка на зв'язані ранги")
                firstIter.tieCorrections.forEach { tt -> add(tt.fmt(4)) }
                add("ΣT = ${firstIter.sumTieCorrections.fmt(2)}")
                add("—")
            }
        )
    }

    ReadOnlyDataTable(headers = headers, rows = rows, highlightLastRow = true)
}

@Composable
private fun IterationsTab(report: DiagnosticReport) {
    val defects = report.project.defects
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        report.iterations.forEach { step ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF8FAFC),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val activeList = step.activeExperts.joinToString(", ") { it.expert.code }
                        Text(
                            text = "Ітерація №${step.iterationNumber} (експертів h = ${step.activeExperts.size}: $activeList)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        ConcordanceBadge(
                            coefficientF = step.coefficientF,
                            thresholdF = report.project.thresholdF,
                            isConcordant = step.isConcordant
                        )
                    }

                    Text(
                        text = "F = ${step.coefficientF.fmt(6)}  |  S_E = ${step.sumSquaredDeviationsSE.fmt(4)}  |  " +
                                "ΣQ_j = ${step.totalRankSum.fmt(2)}  |  T = ${step.meanRankSumT.fmt(4)}  |  " +
                                "ΣT_t = ${step.sumTieCorrections.fmt(4)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF475569)
                    )

                    val headers = buildList {
                        add("Ознака" to 80.dp)
                        step.activeExperts.forEach { add(it.expert.code to 75.dp) }
                        add("Q_j" to 85.dp)
                        add("Q_j - T" to 95.dp)
                        add("(Q_j - T)^2" to 110.dp)
                        add("Вага a_j" to 95.dp)
                    }

                    val rows = defects.mapIndexed { j, d ->
                        buildList {
                            add(d.code)
                            step.activeExperts.indices.forEach { t -> add(step.rankMatrix[t][j].fmt(2)) }
                            add(step.rankSumsQ[j].fmt(2))
                            add(step.deviationsFromT[j].fmt(4))
                            add(step.squaredDeviations[j].fmt(4))
                            add(step.weights[j].fmt(4))
                        }
                    }

                    ReadOnlyDataTable(headers = headers, rows = rows)

                    if (step.excludedExpert != null) {
                        val ex = step.excludedExpert
                        Text(
                            text = "Рішення: F < ${report.project.thresholdF} — виключено найменш компетентного експерта " +
                                    "${ex.expert.code} (${ex.expert.name}, AVG_delta = ${ex.avgDeviation.fmt(4)}).",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFB45309)
                        )
                    } else if (step.isConcordant) {
                        Text(
                            text = "Рішення: F >= ${report.project.thresholdF} — узгодженість експертної групи досягнуто.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF15803D)
                        )
                    }
                }
            }
        }
    }
}