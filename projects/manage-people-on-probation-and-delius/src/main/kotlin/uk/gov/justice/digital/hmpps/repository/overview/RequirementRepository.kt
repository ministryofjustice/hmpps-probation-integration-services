package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import uk.gov.justice.digital.hmpps.entity.shared.requirement.Requirement

interface RequirementRepository : JpaRepository<Requirement, Long> {
    @Query(
        """
        select r.disposalId as disposalId,
            sum(case when c.id is not null and c.attended = true
                and (c.complied = true or c.complied is null) then 1 else 0 end) as completed,
            sum(case when c.id is not null and c.attended is null
                and (c.complied = true or c.complied is null) then 1 else 0 end) as scheduled
        from Requirement r
        join OverviewDisposal d on d.id = r.disposalId
        left join OverviewContact c on c.requirementId = r.id
        where d.event.person.id = :personId and r.mainCategory.code = 'F'
        group by r.disposalId
        """
    )
    fun getRarDayCounts(personId: Long): List<RarDayCounts>
}

interface RarDayCounts {
    val disposalId: Long
    val completed: Long
    val scheduled: Long
}