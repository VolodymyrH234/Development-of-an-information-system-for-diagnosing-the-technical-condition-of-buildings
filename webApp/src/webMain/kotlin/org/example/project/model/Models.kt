package model

data class DefectItem(
    val id: String,
    val code: String,
    val name: String,
    val description: String = ""
)

data class ExpertItem(
    val id: String,
    val code: String,
    val name: String,
    val position: String = ""
)

data class DiagnosticProject(
    val title: String,
    val thresholdF: Double = 0.5,
    val defects: List<DefectItem>,
    val experts: List<ExpertItem>,
    val scores: DoubleMatrix
)

data class ExpertCompetenceInfo(
    val originalIndex: Int,
    val expert: ExpertItem,
    val scores: List<Double>,
    val deviations: List<Double>,
    val avgDeviation: Double,
    val competenceRank: Double,
    val competenceOrderPosition: Int
)

data class RefinementIteration(
    val iterationNumber: Int,
    val activeExperts: List<ExpertCompetenceInfo>,
    val rankMatrix: List<List<Double>>,
    val tieCorrections: List<Double>,
    val sumTieCorrections: Double,
    val rankSumsQ: List<Double>,
    val totalRankSum: Double,
    val meanRankSumT: Double,
    val deviationsFromT: List<Double>,
    val squaredDeviations: List<Double>,
    val sumSquaredDeviationsSE: Double,
    val weights: List<Double>,
    val coefficientF: Double,
    val isConcordant: Boolean,
    val excludedExpert: ExpertCompetenceInfo?
)

data class DiagnosticReport(
    val project: DiagnosticProject,
    val defectMeansA: List<Double>,
    val competenceTable: List<ExpertCompetenceInfo>,
    val competenceTuple: List<ExpertCompetenceInfo>,
    val iterations: List<RefinementIteration>,
    val finalIteration: RefinementIteration,
    val isConcordant: Boolean
)

data class StoredProjectSummary(
    val key: String,
    val title: String,
    val expertsCount: Int,
    val defectsCount: Int
)