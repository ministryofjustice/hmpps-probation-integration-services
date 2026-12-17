package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import uk.gov.justice.digital.hmpps.entity.shared.compliance.Nsi
import uk.gov.justice.digital.hmpps.model.response.BreachCounts

interface NsiRepository : JpaRepository<Nsi, Long> {
    @Query(
        """
        select count(n)
        from Nsi n
        where n.personId = :personId
          and n.type.code ='BRE'
          and (
              n.event.activeFlag = false
              or n.event.disposal.activeFlag = false
          )
    """
    )
    fun countPreviousOrderBreaches(personId: Long): Int

    @Query(
        """
        select count(n) as total,
               count(case when n.activeFlag = true then 1L end) as active,
               count(case when n.activeFlag = false then 1L end) as inactive
        from Nsi n
        where n.personId = :personId
          and n.type.code = :typeCode
    """
    )
    fun getBreachCountsByPersonId(personId: Long, typeCode: String = "BRE"): BreachCounts
}