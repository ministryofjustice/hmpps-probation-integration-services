package uk.gov.justice.digital.hmpps.model

import java.util.*

data class DutyToRefer(
    val id: UUID,
    val crn: String,
    val viewUrl: String,
    val status: DutyToReferStatus,
)

enum class DutyToReferStatus(val description: String) {
    SUBMITTED("Submitted"),
    ACCEPTED("Accepted"),
    NOT_ACCEPTED("Not Accepted"),
    WITHDRAWN("Withdrawn"),
}
