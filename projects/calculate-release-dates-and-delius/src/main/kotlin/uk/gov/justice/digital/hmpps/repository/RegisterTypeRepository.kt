package uk.gov.justice.digital.hmpps.repository

import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.registration.RegisterType
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy

interface RegisterTypeRepository : JpaRepository<RegisterType, Long> {
    fun findByCode(code: String): RegisterType?
    fun getByCode(code: String) = findByCode(code).orNotFoundBy("code", code)
}
