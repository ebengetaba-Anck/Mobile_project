package academix.repository

import academix.database.Grades
import academix.models.Grade
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction

class GradeRepository {

    fun findByStudent(studentId: Int): List<Grade> = transaction {
        Grades.selectAll().where { Grades.studentId eq studentId }.map { it.toGrade() }
    }

    fun upsert(studentId: Int, subjectId: Int, score: Double): Grade = transaction {
        val existing = Grades.selectAll()
            .where { (Grades.studentId eq studentId) and (Grades.subjectId eq subjectId) }
            .singleOrNull()

        if (existing != null) {
            Grades.update({ (Grades.studentId eq studentId) and (Grades.subjectId eq subjectId) }) {
                it[Grades.score] = score
            }
            existing.toGrade().copy(score = score)
        } else {
            val id = Grades.insert {
                it[Grades.studentId] = studentId
                it[Grades.subjectId] = subjectId
                it[Grades.score]     = score
            } get Grades.id
            Grade(id, studentId, subjectId, score)
        }
    }

    fun deleteByStudent(studentId: Int): Int = transaction {
        Grades.deleteWhere { Grades.studentId eq studentId }
    }

    private fun ResultRow.toGrade() = Grade(
        this[Grades.id], this[Grades.studentId],
        this[Grades.subjectId], this[Grades.score]
    )
}
