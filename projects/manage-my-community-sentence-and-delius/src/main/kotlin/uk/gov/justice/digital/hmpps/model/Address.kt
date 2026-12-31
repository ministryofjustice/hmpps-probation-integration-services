package uk.gov.justice.digital.hmpps.model

import uk.gov.justice.digital.hmpps.entity.address.Address as AddressEntity

data class Address(
    val houseNumber: String?,
    val buildingName: String?,
    val street: String?,
    val town: String?,
    val district: String?,
    val county: String?,
    val postcode: String?,
    val telephoneNumber: String?,
) {
    companion object {
        fun AddressEntity.toModel() = Address(
            houseNumber = addressNumber,
            buildingName = buildingName,
            street = streetName,
            town = town,
            district = district,
            county = county,
            postcode = postcode,
            telephoneNumber = telephoneNumber,
        )
    }
}
