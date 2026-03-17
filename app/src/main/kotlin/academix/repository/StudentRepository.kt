package academix.repository

import academix.database.Students
import academix.models.Student
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction

class StudentRepository {

    fun findAll(): List<Student> = transaction {
        Students.selectAll().map { it.toStudent() }
    }

    fun findById(id: Int): Student? = transaction {
        Students.selectAll().where { Students.id eq id }.singleOrNull()?.toStudent()
    }

    fun findByClass(classId: Int): List<Student> = transaction {
        Students.selectAll().where { Students.classId eq classId }.map { it.toStudent() }
    }

    fun insert(firstName: String, lastName: String, classId: Int): Student = transaction {
        val id = Students.insert {
            it[Students.firstName] = firstName
            it[Students.lastName]  = lastName
            it[Students.classId]   = classId
        } get Students.id
        Student(id, firstName, lastName, classId)
    }

    fun update(id: Int, firstName: String, lastName: String, classId: Int): Boolean = transaction {
        Students.update({ Students.id eq id }) {
            it[Students.firstName] = firstName
            it[Students.lastName]  = lastName
            it[Students.classId]   = classId
        } > 0
    }

    fun delete(id: Int): Boolean = transaction {
        Students.deleteWhere { Students.id eq id } > 0
    }

    private fun ResultRow.toStudent() = Student(
        this[Students.id], this[Students.firstName],
        this[Students.lastName], this[Students.classId]
    )
}
