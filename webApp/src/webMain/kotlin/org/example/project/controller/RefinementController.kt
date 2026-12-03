package controller

import model.DiagnosticProject
import model.DiagnosticReport
import model.RefinementIteration

object RefinementController {

    /**
     * Повний ітеративний розрахунок узгодженості експертної групи.
     * Якщо F < thresholdF і в групі > 2 експертів, покроково виключає найменш компетентного
     * експерта з кінця кортежу D* до досягнення узгодженості.
     */
    fun runDiagnostics(project: DiagnosticProject): DiagnosticReport {
        val h = project.experts.size
        val m = project.defects.size
        require(h >= 2) { "Кількість експертів має бути не менше 2." }
        require(m >= 2) { "Кількість ознак пошкоджень має бути не менше 2." }
        require(project.scores.rows == h && project.scores.cols == m) {
            "Розмірність матриці оцінок має відповідати кількості експертів ($h) та ознак ($m)."
        }

        val (defectMeansA, competenceTable) = KendallCalculator.evaluateCompetence(
            experts = project.experts,
            scores = project.scores
        )

        // Кортеж D* від найкомпетентнішого до найменш компетентного
        val competenceTuple = competenceTable.sortedBy { it.competenceOrderPosition }

        // Індивідуальні ранги ознак для кожного експерта
        val allExpertRanks = (0 until h).map { t ->
            KendallCalculator.rankAverageAscending(project.scores.row(t))
        }

        val activeTuple = competenceTuple.toMutableList()
        val iterations = mutableListOf<RefinementIteration>()
        var iterationNumber = 1

        while (activeTuple.size >= 2) {
            val activeInTableOrder = activeTuple.sortedBy { it.originalIndex }
            val probeStep = KendallCalculator.evaluateIteration(
                iterationNumber = iterationNumber,
                activeExpertsInTableOrder = activeInTableOrder,
                allExpertRanks = allExpertRanks,
                defectCount = m,
                thresholdF = project.thresholdF
            )

            val canExcludeMore = !probeStep.isConcordant && activeTuple.size > 2
            val excluded = if (canExcludeMore) activeTuple.removeAt(activeTuple.lastIndex) else null

            val finalStepForIter = if (excluded != null) {
                probeStep.copy(excludedExpert = excluded)
            } else {
                probeStep
            }
            iterations.add(finalStepForIter)

            if (finalStepForIter.isConcordant || !canExcludeMore) {
                break
            }
            iterationNumber++
        }

        val lastStep = iterations.last()
        return DiagnosticReport(
            project = project,
            defectMeansA = defectMeansA,
            competenceTable = competenceTable,
            competenceTuple = competenceTuple,
            iterations = iterations,
            finalIteration = lastStep,
            isConcordant = lastStep.isConcordant
        )
    }
}