package uk.gov.justice.digital.hmpps.model

import uk.gov.justice.digital.hmpps.entity.staff.OfficeLocation
import java.time.ZonedDateTime

data class PickUpLocationsResponse(
    val locations: List<PickUpLocation> = emptyList()
)

data class PickUpLocation(
    val code: String,
    val description: String,
    val streetName: String?,
    val buildingName: String?,
    val addressNumber: String?,
    val townCity: String?,
    val county: String?,
    val postCode: String?,
    val startDate: ZonedDateTime,
    val endDate: ZonedDateTime?
)

fun OfficeLocation.toPickUpLocation() = PickUpLocation(
    this.code,
    this.description,
    this.streetName,
    this.buildingName,
    this.buildingNumber,
    this.town,
    this.county,
    this.postcode,
    this.startDate,
    this.endDate
)
