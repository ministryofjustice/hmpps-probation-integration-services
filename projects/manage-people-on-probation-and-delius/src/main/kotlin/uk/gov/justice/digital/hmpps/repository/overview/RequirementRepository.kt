package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.overview.event.Requirement

interface RequirementRepository : JpaRepository<Requirement, Long> {
    @EntityGraph(attributePaths = ["mainCategoryType"])
    fun findByDisposal_IdInAndMainCategoryType_Code(disposalIds: Collection<Long>, code: String): List<Requirement>
}