package uk.gov.justice.digital.hmpps.model

import java.time.LocalDate

data class InviteEligibility(
    val crn: String,
    val active: Boolean,
    val regionCode: String,
    val pduCode: String,
    val deceasedDate: LocalDate?,
    val flags: List<String>,
)
