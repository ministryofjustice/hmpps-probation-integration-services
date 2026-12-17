package uk.gov.justice.digital.hmpps.repository.shared

import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.shared.person.Person

interface PersonRepository : JpaRepository<Person, Long> {
    fun findByCrn(crn: String): Person?
}