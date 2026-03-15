package metricsmanager.reporting

import metricsmanager.domain.AcademicRecord
import metricsmanager.domain.Statistics
import metricsmanager.domain.Student
import metricsmanager.ranking.GradeMapper

class ConsoleReporter(private val gradeMapper: GradeMapper) {
    
    fun printAnalysis(record: AcademicRecord) {
        printRanking(record.students)
        println()
        printStatistics(record.statistics)
    }
    
    fun printRanking(students: List<Student>) {
        println("═".repeat(80))
        println("🏆 CLASSEMENT ACADÉMIQUE")
        println("═".repeat(80))
        println()
        
        println(String.format("%-6s %-25s %-12s %-8s %-15s", 
            "Rang", "Étudiant", "Moyenne", "Note", "Mention"))
        println("─".repeat(80))
        
        students.forEach { student ->
            val mention = gradeMapper.getGradeDescription(student.letterGrade)
            println(String.format("%-6d %-25s %-12.2f %-8s %-15s",
                student.rank,
                student.name,
                student.average,
                student.letterGrade,
                mention
            ))
        }
        
        println("═".repeat(80))
    }
    
    fun printStatistics(stats: Statistics) {
        println("═".repeat(80))
        println("📈 STATISTIQUES")
        println("═".repeat(80))
        println()
        
        println("Moyenne générale    : %.2f".format(stats.generalAverage))
        println("Médiane            : %.2f".format(stats.median))
        println("Écart type         : %.2f".format(stats.standardDeviation))
        println()
        
        println("Distribution des notes:")
        println("─".repeat(40))
        
        val sortedDistribution = stats.gradeDistribution.toList()
            .sortedByDescending { (grade, _) -> 
                when(grade) {
                    "A" -> 13
                    "A-" -> 12
                    "B+" -> 11
                    "B" -> 10
                    "B-" -> 9
                    "C+" -> 8
                    "C" -> 7
                    "D+" -> 6
                    "D" -> 5
                    "F" -> 4
                    else -> 0
                }
            }
        
        sortedDistribution.forEach { (grade, count) ->
            val bar = "█".repeat(count)
            println("  %-4s : %3d %s".format(grade, count, bar))
        }
        
        println("═".repeat(80))
    }
    
    fun printFullReport(record: AcademicRecord) {
        printRanking(record.students)
        println()
        printStatistics(record.statistics)
        println()
        printTopPerformers(record.students)
    }
    
    private fun printTopPerformers(students: List<Student>) {
        println("═".repeat(80))
        println("🌟 TOP 3 ÉTUDIANTS")
        println("═".repeat(80))
        
        students.take(3).forEach { student ->
            println()
            println("${student.rank}. ${student.name}")
            println("   Moyenne: %.2f | Note: %s | Mention: %s".format(
                student.average,
                student.letterGrade,
                gradeMapper.getGradeDescription(student.letterGrade)
            ))
            
            if (student.subjects.isNotEmpty()) {
                println("   Matières:")
                student.subjects.forEach { grade ->
                    println("     - ${grade.subject.name}: %.2f (coef: %.1f)".format(
                        grade.score,
                        grade.subject.coefficient
                    ))
                }
            }
        }
        
        println("═".repeat(80))
    }
}
