package metricsmanager.domain

data class Student(
    val id: String,
    val name: String,
    val subjects: MutableList<Grade> = mutableListOf(),
    var average: Double = 0.0,
    var letterGrade: String = "",
    var rank: Int = 0
)
