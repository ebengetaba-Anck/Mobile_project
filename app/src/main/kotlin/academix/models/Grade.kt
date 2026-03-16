package academix.models

data class Grade(
    val id: Int = 0,
    val studentId: Int,
    val subjectId: Int,
    val score: Double
)

data class StudentResult(
    val rank: Int,
    val student: Student,
    val className: String,
    val average: Double,
    val grade: String,
    val scores: Map<String, Double> = emptyMap()
)
