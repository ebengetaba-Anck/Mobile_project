package academix.repository

import academix.database.Subjects
import academix.models.Subject
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction

class SubjectRepository {

    fun findAll(): List<Subject> = transaction {
        Subjects.selectAll().map { it.toSubject() }
    }

    fun findById(id: Int): Subject? = transaction {
        Subjects.selectAll().where { Subjects.id eq id }.singleOrNull()?.toSubject()
    }

    fun insert(name: String, coefficient: Double): Subject = transaction {
        val id = Subjects.insert {
            it[Subjects.name]        = name
            it[Subjects.coefficient] = coefficient
        } get Subjects.id
        Subject(id, name, coefficient)
    }

    fun update(id: Int, name: String, coefficient: Double): Boolean = transaction {
        Subjects.update({ Subjects.id eq id }) {
            it[Subjects.name]        = name
            it[Subjects.coefficient] = coefficient
        } > 0
    }

    fun delete(id: Int): Boolean = transaction {
        Subjects.deleteWhere { Subjects.id eq id } > 0
    }

    private fun ResultRow.toSubject() = Subject(
        this[Subjects.id], this[Subjects.name], this[Subjects.coefficient]
    )
}
