package uk.gov.justice.digital.hmpps.model

import java.time.ZonedDateTime

data class MissedAppointmentMessageDetail(
    val uploadId: String,
    val crn: String,
    val uploadType: String,
    val contactId: Long,
    val source: String,
    val uploadedAt: ZonedDateTime,
    val notes: String,
    val deliusNotePrefix: String,
    val filename: String,
    val documents: List<String>,
)
