package metricsmanager.analytics

import metricsmanager.domain.Grade
import metricsmanager.domain.Student
import kotlin.math.sqrt

class AverageCalculator {
    
    fun calculateWeightedAverage(grades: List<Grade>): Double {
        if (grades.isEmpty()) return 0.0
        
        val totalWeightedScore = grades.sumOf { it.score * it.subject.coefficient }
        val totalCoefficients = grades.sumOf { it.subject.coefficient }
        
        return if (totalCoefficients > 0) totalWeightedScore / totalCoefficients else 0.0
    }
    
    fun calculateGeneralAverage(students: List<Student>): Double {
        if (students.isEmpty()) return 0.0
        return students.map { it.average }.average()
    }
    
    fun calculateMedian(students: List<Student>): Double {
        if (students.isEmpty()) return 0.0
        
        val sorted = students.map { it.average }.sorted()
        val size = sorted.size
        
        return if (size % 2 == 0) {
            (sorted[size / 2 - 1] + sorted[size / 2]) / 2.0
        } else {
            sorted[size / 2]
        }
    }
    
    fun calculateStandardDeviation(students: List<Student>): Double {
        if (students.isEmpty()) return 0.0
        
        val mean = calculateGeneralAverage(students)
        val variance = students.map { (it.average - mean) * (it.average - mean) }.average()
        
        return sqrt(variance)
    }
}
