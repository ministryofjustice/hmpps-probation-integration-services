package uk.gov.justice.digital.hmpps.repository

import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.reference.ReferenceData
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy

interface ReferenceDataRepository : JpaRepository<ReferenceData, Long> {
    fun findByCodeAndDatasetName(code: String, dataset: String): ReferenceData?
    fun getByCode(code: String, dataset: String) = findByCodeAndDatasetName(code, dataset).orNotFoundBy("code", code)
}
