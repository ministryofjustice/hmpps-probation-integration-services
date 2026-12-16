package uk.gov.justice.digital.hmpps.model.shared

data class RarDays(
    val id: Long,
    val scheduled: Int,
    val completed: Int
)
