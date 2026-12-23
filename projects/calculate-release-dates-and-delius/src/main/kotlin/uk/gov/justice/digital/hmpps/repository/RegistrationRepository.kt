package uk.gov.justice.digital.hmpps.repository

import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.registration.Registration

interface RegistrationRepository : JpaRepository<Registration, Long> {
    fun existsByPersonIdAndTypeCode(personId: Long, typeCode: String): Boolean
    fun findAllByPersonIdAndTypeCode(personId: Long, typeCode: String): List<Registration>
}
