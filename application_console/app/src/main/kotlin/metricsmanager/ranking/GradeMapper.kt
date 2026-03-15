package metricsmanager.ranking

class GradeMapper {
    
    data class GradeInfo(
        val letter: String,
        val gpa: Double
    )
    
    fun mapScoreToGrade(score: Double): GradeInfo {
        return when {
            score >= 90 -> GradeInfo("A", 4.0)
            score >= 85 -> GradeInfo("A-", 3.7)
            score >= 80 -> GradeInfo("B+", 3.3)
            score >= 75 -> GradeInfo("B", 3.0)
            score >= 70 -> GradeInfo("B-", 2.7)
            score >= 65 -> GradeInfo("C+", 2.3)
            score >= 60 -> GradeInfo("C", 2.0)
            score >= 55 -> GradeInfo("D+", 1.3)
            score >= 50 -> GradeInfo("D", 1.0)
            else -> GradeInfo("F", 0.0)
        }
    }
    
    fun getGradeDescription(letter: String): String {
        return when (letter) {
            "A" -> "Excellent"
            "A-" -> "Très bien"
            "B+", "B" -> "Bien"
            "B-", "C+" -> "Assez bien"
            "C" -> "Passable"
            "D+", "D" -> "Insuffisant"
            "F" -> "Échec"
            else -> "Inconnu"
        }
    }
}
