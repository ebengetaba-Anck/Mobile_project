package academix.services

object GradeMapper {
    fun toLetterGrade(average: Double): String = when {
        average >= 90 -> "A"
        average >= 85 -> "A-"
        average >= 80 -> "B+"
        average >= 75 -> "B"
        average >= 70 -> "B-"
        average >= 65 -> "C+"
        average >= 60 -> "C"
        average >= 55 -> "D+"
        average >= 50 -> "D"
        else          -> "F"
    }
}
