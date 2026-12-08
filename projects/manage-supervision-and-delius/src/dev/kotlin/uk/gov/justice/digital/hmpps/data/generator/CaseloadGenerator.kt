package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.integrations.delius.user.entity.User

object CaseloadGenerator {
    val STAFF = generateStaff("N01PGT1", "Pagination", "User", emptyList())
    val USER = User(
        id = IdGenerator.getAndIncrement(),
        staff = STAFF,
        username = "PaginationUser",
        forename = "Pagination",
        surname = "User"
    )
    val PEOPLE = (5 downTo 1).map {
        PersonGenerator.generateOverview(crn = "P90000$it", surname = "PaginationTie")
    }
    val CASELOAD_PEOPLE = PEOPLE.map {
        PersonGenerator.generateCaseloadPerson(it.crn, it.forename, it.surname, it.secondName, it.id)
    }
    val CASELOAD = CASELOAD_PEOPLE.map {
        PersonGenerator.generateCaseload(it, STAFF, ContactGenerator.DEFAULT_TEAM)
    }
}
