package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.overview.event.Event

interface EventRepository : JpaRepository<Event, Long> {
    @EntityGraph(
        attributePaths = ["disposal",
            "disposal.disposalType",
            "person",
            "mainOffence",
            "mainOffence.offence",
            "additionalOffences",
            "additionalOffences.offence"],
    )
    fun findByPersonId(personId: Long): List<Event>
}