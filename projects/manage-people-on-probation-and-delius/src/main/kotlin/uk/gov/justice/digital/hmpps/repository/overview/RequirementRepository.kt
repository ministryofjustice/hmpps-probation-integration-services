package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.overview.requirement.Requirement

interface RequirementRepository : JpaRepository<Requirement, Long> {
    @EntityGraph(attributePaths = ["mainCategoryType"])
    fun findByDisposal_IdInAndMainCategoryType_Code(disposalIds: Collection<Long>, code: String): List<Requirement>

    @EntityGraph(attributePaths = ["mainCategoryType"])
    fun findByDisposal_Event_Person_IdAndMainCategoryType_Code(personId: Long, code: String): List<Requirement>
}