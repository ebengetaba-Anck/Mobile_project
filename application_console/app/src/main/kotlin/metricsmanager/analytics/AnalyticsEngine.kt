package metricsmanager.analytics

import metricsmanager.domain.AcademicRecord
import metricsmanager.domain.Statistics
import metricsmanager.domain.Student
import metricsmanager.ranking.RankingEngine

class AnalyticsEngine(
    private val averageCalculator: AverageCalculator,
    private val rankingEngine: RankingEngine
) {
    
    fun processStudents(students: List<Student>): AcademicRecord {
        // Calculer les moyennes
        students.forEach { student ->
            student.average = averageCalculator.calculateWeightedAverage(student.subjects)
        }
        
        // Classer les étudiants
        val rankedStudents = rankingEngine.rankStudents(students)
        
        // Calculer les statistiques
        val statistics = calculateStatistics(rankedStudents)
        
        return AcademicRecord(rankedStudents, statistics)
    }
    
    private fun calculateStatistics(students: List<Student>): Statistics {
        val generalAverage = averageCalculator.calculateGeneralAverage(students)
        val median = averageCalculator.calculateMedian(students)
        val standardDeviation = averageCalculator.calculateStandardDeviation(students)
        val gradeDistribution = rankingEngine.getGradeDistribution(students)
        
        return Statistics(
            generalAverage = generalAverage,
            median = median,
            standardDeviation = standardDeviation,
            gradeDistribution = gradeDistribution
        )
    }
}
