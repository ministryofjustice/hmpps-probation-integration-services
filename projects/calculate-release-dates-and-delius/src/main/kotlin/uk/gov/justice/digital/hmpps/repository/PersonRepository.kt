package uk.gov.justice.digital.hmpps.repository

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import uk.gov.justice.digital.hmpps.entity.person.Person

interface PersonRepository : JpaRepository<Person, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findByNomisId(nomisId: String): Person?
}
