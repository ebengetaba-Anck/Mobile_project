package metricsmanager.ranking

import metricsmanager.domain.Student

class   RankingEngine(private val gradeMapper: GradeMapper) {
    
    fun rankStudents(students: List<Student>): List<Student> {
        val sorted = students.sortedByDescending { it.average }
        
        sorted.forEachIndexed { index, student ->
            student.rank = index + 1
            val gradeInfo = gradeMapper.mapScoreToGrade(student.average)
            student.letterGrade = gradeInfo.letter
        }
        
        return sorted
    }
    
    fun getGradeDistribution(students: List<Student>): Map<String, Int> {
        return students.groupingBy { it.letterGrade }.eachCount()
    }
}
