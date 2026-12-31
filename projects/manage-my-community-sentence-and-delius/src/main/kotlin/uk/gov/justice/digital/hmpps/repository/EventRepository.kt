package uk.gov.justice.digital.hmpps.repository

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.sentence.Event

interface EventRepository : JpaRepository<Event, Long> {
    @EntityGraph(
        attributePaths = [
            "disposal.type",
            "disposal.custody.sentenceExpiryDates",
            "disposal.requirements.mainCategory.lengthUnits",
            "disposal.requirements.subCategory",
            "disposal.requirements.terminationReason",
            "disposal.licenceConditions.mainCategory",
            "disposal.licenceConditions.subCategory",
            "mainOffence.offence",
            "additionalOffences.offence",
        ]
    )
    fun findByPersonIdAndDisposalNotNull(personId: Long): List<Event>

    @EntityGraph(attributePaths = ["disposal.type"])
    fun findByPersonId(personId: Long): List<Event>
}