package uk.gov.justice.digital.hmpps.client.model

import java.time.ZonedDateTime

data class ProbationCreateAddress(
    val deliusAddressId: Long?, // TODO remove this once we have fully migrated to CPR ID
    val noFixedAbode: Boolean,
    val startDate: ZonedDateTime,
    val endDate: ZonedDateTime? = null,
    val postcode: String? = null,
    val uprn: String? = null,
    val subBuildingName: String? = null,
    val buildingName: String? = null,
    val buildingNumber: String? = null,
    val thoroughfareName: String? = null,
    val dependentLocality: String? = null,
    val postTown: String? = null,
    val county: String? = null,
    val comment: String? = null,
    val statusCode: String,
    val typeVerified: Boolean? = null,
    val usage: ProbationCreateAddressUsage? = null,
    val contacts: List<ProbationCreateAddressContact> = emptyList(),
)