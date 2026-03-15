package metricsmanager.domain

data class AcademicRecord(
    val students: List<Student>,
    val statistics: Statistics
)

data class Statistics(
    val generalAverage: Double,
    val median: Double,
    val standardDeviation: Double,
    val gradeDistribution: Map<String, Int>
)
