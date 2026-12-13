package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import uk.gov.justice.digital.hmpps.entity.overview.compliance.Nsi

interface NsiRepository : JpaRepository<Nsi, Long> {
    @Query(
        """
        select count(n) as total,
               coalesce(sum(case when n.activeFlag = true then 1L else 0L end), 0L) as active,
               coalesce(sum(case when n.activeFlag = false then 1L else 0L end), 0L) as inactive
        from OverviewNsi n
        where n.personId = :personId
          and n.type.code = :typeCode
    """
    )
    fun getBreachCountsByPersonId(personId: Long, typeCode: String = "BRE"): BreachCounts
}

data class BreachCounts(
    val total: Long,
    val active: Long,
    val inactive: Long,
)