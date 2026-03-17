package academix.services

import academix.models.Grade
import academix.models.Subject

class GradeCalculator {

    /** Weighted average: Σ(score × coeff) / Σ(coeff) */
    fun weightedAverage(grades: List<Grade>, subjects: List<Subject>): Double {
        val subjectMap = subjects.associateBy { it.id }
        var sumWeighted = 0.0
        var sumCoeff    = 0.0
        for (g in grades) {
            val coeff = subjectMap[g.subjectId]?.coefficient ?: continue
            sumWeighted += g.score * coeff
            sumCoeff    += coeff
        }
        return if (sumCoeff == 0.0) 0.0 else sumWeighted / sumCoeff
    }
}
