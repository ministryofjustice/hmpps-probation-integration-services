package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.overview.event.AdditionalOffence

interface AdditionalOffenceRepository : JpaRepository<AdditionalOffence, Long> {
    @EntityGraph(attributePaths = ["offence"])
    fun findByEvent_IdIn(eventIds: List<Long>): List<AdditionalOffence>
}