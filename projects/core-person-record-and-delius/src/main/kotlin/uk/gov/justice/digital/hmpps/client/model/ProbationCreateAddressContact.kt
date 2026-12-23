package uk.gov.justice.digital.hmpps.client.model

data class ProbationCreateAddressContact(
    val typeCode: String,
    val value: String,
    val extension: String? = null,
)