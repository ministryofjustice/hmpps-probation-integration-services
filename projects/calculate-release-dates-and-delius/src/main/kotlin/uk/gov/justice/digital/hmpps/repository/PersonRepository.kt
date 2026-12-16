package uk.gov.justice.digital.hmpps.repository

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import uk.gov.justice.digital.hmpps.entity.person.Person

interface PersonRepository : JpaRepository<Person, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findByNomisId(nomisId: String): Person?

    @Query(
        """
        select distinct p.nomisId
        from Custody c
        join c.disposal d
        join d.event e
        join e.person p
        where p.nomisId is not null
        """
    )
    fun findNomisIdsWithActiveCustody(): List<String>
}
