package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.overview.event.Event

interface EventRepository : JpaRepository<Event, Long> {
    @EntityGraph(
        attributePaths = [
            "disposal",
            "disposal.type",
            "disposal.custody",
            "disposal.custody.status",
            "disposal.custody.sentenceExpiryDate",
            "disposal.custody.sentenceExpiryDate.type",
            "person",
            "mainOffence.offence",
            "additionalOffences.offence",
        ],
    )
    fun findByPerson_Id(personId: Long): List<Event>
}