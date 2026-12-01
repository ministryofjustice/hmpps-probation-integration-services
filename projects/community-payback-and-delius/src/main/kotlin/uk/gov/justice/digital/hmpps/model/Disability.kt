package uk.gov.justice.digital.hmpps.model

import java.time.LocalDate

data class Disability(
    val type: CodeDescription?,
    val condition: CodeDescription?,
    val diagnosed: CodeDescription?,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val notes: String?
)
