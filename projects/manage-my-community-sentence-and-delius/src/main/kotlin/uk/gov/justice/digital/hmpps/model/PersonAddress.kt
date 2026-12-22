package uk.gov.justice.digital.hmpps.model

import java.time.ZonedDateTime
import uk.gov.justice.digital.hmpps.entity.address.PersonAddress as PersonAddressEntity

data class PersonAddress(
    val houseNumber: String?,
    val buildingName: String?,
    val street: String?,
    val town: String?,
    val district: String?,
    val county: String?,
    val postcode: String?,
    val lastUpdatedAt: ZonedDateTime,
) {
    companion object {
        fun PersonAddressEntity.toModel() = PersonAddress(
            houseNumber = addressNumber,
            buildingName = buildingName,
            street = streetName,
            town = town,
            district = district,
            county = county,
            postcode = postcode,
            lastUpdatedAt = lastUpdatedDatetime,
        )
    }
}
