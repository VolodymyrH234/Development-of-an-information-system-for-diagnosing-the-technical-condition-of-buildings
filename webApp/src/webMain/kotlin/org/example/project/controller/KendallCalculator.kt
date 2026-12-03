package controller

import model.DoubleMatrix
import model.ExpertCompetenceInfo
import model.ExpertItem
import model.RefinementIteration
import kotlin.math.abs

object KendallCalculator {

    /**
     * Обчислення усереднених рангів за зростанням (аналог RANK.AVG(..., 1)):
     * найменша оцінка отримує ранг 1, однакові оцінки отримують середнє арифметичне позицій.
     */
    fun rankAverageAscending(values: List<Double>): List<Double> {
        val indexed = values.mapIndexed { idx, value -> idx to value }
            .sortedBy { it.second }
        val ranks = DoubleArray(values.size)
        var i = 0
        while (i < indexed.size) {
            var j = i
            while (j + 1 < indexed.size && abs(indexed[j + 1].second - indexed[i].second) < 1e-12) {
                j++
            }
            val avgRank = ((i + 1) + (j + 1)) / 2.0
            for (k in i..j) {
                ranks[indexed[k].first] = avgRank
            }
            i = j + 1
        }
        return ranks.toList()
    }

    /**
     * Поправка на зв'язані (однакові) ранги для одного експерта:
     * T_t = (1 / 12) * sum(Z_k^3 - Z_k).
     */
    fun computeTieCorrection(ranks: List<Double>): Double {
        val sorted = ranks.sorted()
        var sum = 0.0
        var i = 0
        while (i < sorted.size) {
            var j = i
            while (j + 1 < sorted.size && abs(sorted[j + 1] - sorted[i]) < 1e-9) {
                j++
            }
            val z = j - i + 1
            if (z > 1) {
                sum += (z * z * z - z) / 12.0
            }
            i = j + 1
        }
        return sum
    }

    /**
     * Етап 2: Оцінювання компетентності експертів за середнім відхиленням від групового середнього A_j.
     * Повертає (список середніх значень A_j, таблицю компетентності експертів).
     */
    fun evaluateCompetence(
        experts: List<ExpertItem>,
        scores: DoubleMatrix
    ): Pair<List<Double>, List<ExpertCompetenceInfo>> {
        val h = experts.size
        val m = scores.cols
        val defectMeansA = scores.columnMeans()

        val deviationsMatrix = (0 until h).map { t ->
            (0 until m).map { j -> abs(scores[t, j] - defectMeansA[j]) }
        }
        val avgDeviations = deviationsMatrix.map { row -> row.sum() / m.toDouble() }
        val competenceRanks = rankAverageAscending(avgDeviations)

        // Порядок експертів від найкомпетентнішого (найменше AVG_delta) до найменш компетентного
        val sortedIndices = (0 until h).sortedWith(
            compareBy<Int> { avgDeviations[it] }.thenBy { it }
        )
        val tuplePositions = IntArray(h)
        sortedIndices.forEachIndexed { pos, originalIdx ->
            tuplePositions[originalIdx] = pos + 1
        }

        val competenceTable = (0 until h).map { t ->
            ExpertCompetenceInfo(
                originalIndex = t,
                expert = experts[t],
                scores = scores.row(t),
                deviations = deviationsMatrix[t],
                avgDeviation = avgDeviations[t],
                competenceRank = competenceRanks[t],
                competenceOrderPosition = tuplePositions[t]
            )
        }
        return defectMeansA to competenceTable
    }

    /**
     * Етапи 3–4: Розрахунок однієї ітерації конкордації Кендалла та вагових коефіцієнтів ознак.
     */
    fun evaluateIteration(
        iterationNumber: Int,
        activeExpertsInTableOrder: List<ExpertCompetenceInfo>,
        allExpertRanks: List<List<Double>>,
        defectCount: Int,
        thresholdF: Double,
        excludedExpert: ExpertCompetenceInfo? = null
    ): RefinementIteration {
        val currH = activeExpertsInTableOrder.size
        val m = defectCount
        val rankMatrix = activeExpertsInTableOrder.map { allExpertRanks[it.originalIndex] }

        val rankSumsQ = (0 until m).map { j ->
            rankMatrix.sumOf { expertRanks -> expertRanks[j] }
        }
        val totalQ = rankSumsQ.sum()
        val meanT = totalQ / m.toDouble()
        val weights = rankSumsQ.map { q -> if (totalQ > 0.0) q / totalQ else 0.0 }

        val deviationsFromT = rankSumsQ.map { q -> q - meanT }
        val squaredDeviations = deviationsFromT.map { d -> d * d }
        val sumSquaredSE = squaredDeviations.sum()

        val tieCorrections = rankMatrix.map { computeTieCorrection(it) }
        val sumTieCorrections = tieCorrections.sum()

        val denominator = (1.0 / 12.0) * currH * currH * (m * m * m - m) - currH * sumTieCorrections
        val coefficientF = if (denominator > 1e-12) sumSquaredSE / denominator else 0.0
        val isConcordant = coefficientF >= thresholdF

        return RefinementIteration(
            iterationNumber = iterationNumber,
            activeExperts = activeExpertsInTableOrder,
            rankMatrix = rankMatrix,
            tieCorrections = tieCorrections,
            sumTieCorrections = sumTieCorrections,
            rankSumsQ = rankSumsQ,
            totalRankSum = totalQ,
            meanRankSumT = meanT,
            deviationsFromT = deviationsFromT,
            squaredDeviations = squaredDeviations,
            sumSquaredDeviationsSE = sumSquaredSE,
            weights = weights,
            coefficientF = coefficientF,
            isConcordant = isConcordant,
            excludedExpert = excludedExpert
        )
    }
}