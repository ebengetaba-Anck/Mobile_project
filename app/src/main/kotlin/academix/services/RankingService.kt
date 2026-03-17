package academix.services

import academix.models.*
import academix.repository.*

class RankingService(
    private val studentRepo : StudentRepository,
    private val subjectRepo : SubjectRepository,
    private val gradeRepo   : GradeRepository,
    private val classRepo   : ClassRepository,
    private val calculator  : GradeCalculator = GradeCalculator()
) {

    fun computeResults(): List<StudentResult> {
        val students = studentRepo.findAll()
        val subjects = subjectRepo.findAll()
        val classes  = classRepo.findAll().associateBy { it.id }

        return students
            .map { student ->
                val grades    = gradeRepo.findByStudent(student.id)
                val average   = calculator.weightedAverage(grades, subjects)
                val scoreMap  = grades.associate { g ->
                    (subjects.find { it.id == g.subjectId }?.name ?: "?") to g.score
                }
                StudentResult(
                    rank      = 0,
                    student   = student,
                    className = classes[student.classId]?.name ?: "—",
                    average   = average,
                    grade     = GradeMapper.toLetterGrade(average),
                    scores    = scoreMap
                )
            }
            .sortedByDescending { it.average }
            .mapIndexed { idx, r -> r.copy(rank = idx + 1) }
    }
}
