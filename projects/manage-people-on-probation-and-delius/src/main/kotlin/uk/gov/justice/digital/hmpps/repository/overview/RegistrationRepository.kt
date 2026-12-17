package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.overview.registration.Registration

interface RegistrationRepository : JpaRepository<Registration, Long> {
    @EntityGraph(attributePaths = ["type"])
    fun findByPersonId(personId: Long): List<Registration>
}