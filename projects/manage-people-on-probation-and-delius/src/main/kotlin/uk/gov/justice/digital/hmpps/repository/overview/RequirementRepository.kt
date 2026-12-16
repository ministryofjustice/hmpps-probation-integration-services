package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import uk.gov.justice.digital.hmpps.entity.shared.requirement.Requirement

interface RequirementRepository : JpaRepository<Requirement, Long> {
    @Query(
        """ 
            select exists (select 1 from Requirement r
            where r.disposalId = :disposalId
            and r.mainCategory.code = 'F'
            and r.softDeleted = false) """
    )
    fun hasRarRequirement(disposalId: Long): Boolean


    @Query(
        """
        select count(r) from Requirement r
        join r.mainCategory
        join OverviewContact c on c.requirementId = r.id
        where r.disposalId = :disposalId
          and r.mainCategory.code = :code
          and r.softDeleted = false
          and c.attended = true
          and (c.complied = true or c.complied is null)
        """
    )
    fun countRarDaysCompleted(disposalId: Long, code: String): Long

    @Query(
        """
        select count(r) from Requirement r
        join r.mainCategory
        join OverviewContact c on c.requirementId = r.id
        where r.disposalId = :disposalId
          and r.mainCategory.code = :code
          and r.softDeleted = false
          and c.attended is null
          and (c.complied is null or c.complied = true)
        """
    )
    fun countRarDaysScheduled(disposalId: Long, code: String): Long

}