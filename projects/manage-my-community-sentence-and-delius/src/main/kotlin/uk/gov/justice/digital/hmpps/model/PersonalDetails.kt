package uk.gov.justice.digital.hmpps.model

import java.time.LocalDate
import java.time.ZonedDateTime

data class PersonalDetails(
    val name: Name,
    val preferredName: String?,
    val dateOfBirth: LocalDate,
    val lastUpdatedAt: ZonedDateTime,
    val mainAddress: PersonAddress?,
    val telephoneNumber: String?,
    val mobileNumber: String?,
    val emailAddress: String?,
    val emergencyContacts: List<PersonalContact>,
    val preferredLanguage: CodeDescription?,
    val hasDisability: Boolean?,
    val disabilityAnswer: CodeDescription?,
    val practitioner: Manager,
)