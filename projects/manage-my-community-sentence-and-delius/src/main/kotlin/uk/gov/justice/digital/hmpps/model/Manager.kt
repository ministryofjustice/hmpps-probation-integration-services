package uk.gov.justice.digital.hmpps.model

data class Manager(
    val code: String,
    val name: Name,
    val team: Team,
    val telephoneNumber: String?,
    val pdu: CodeDescription,
    val region: CodeDescription,
)