package uk.gov.justice.digital.hmpps.service

import org.springframework.ldap.core.LdapTemplate
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.flags.FeatureFlags
import uk.gov.justice.digital.hmpps.ldap.findPhoneByUsername
import uk.gov.justice.digital.hmpps.model.CodeDescription.Companion.toModel
import uk.gov.justice.digital.hmpps.model.Manager
import uk.gov.justice.digital.hmpps.model.OfficeAddress.Companion.toModel
import uk.gov.justice.digital.hmpps.model.PersonAddress.Companion.toModel
import uk.gov.justice.digital.hmpps.model.PersonalContact.Companion.toModel
import uk.gov.justice.digital.hmpps.model.PersonalDetails
import uk.gov.justice.digital.hmpps.model.Team
import uk.gov.justice.digital.hmpps.repository.PersonAddressRepository
import uk.gov.justice.digital.hmpps.repository.PersonRepository
import uk.gov.justice.digital.hmpps.repository.PersonalContactRepository

@Service
class PersonalDetailsService(
    private val personRepository: PersonRepository,
    private val personAddressRepository: PersonAddressRepository,
    private val personalContactRepository: PersonalContactRepository,
    private val ldapTemplate: LdapTemplate,
    private val featureFlags: FeatureFlags
) {
    fun getName(crn: String) = personRepository.getNameByCrn(crn)

    fun getPersonalDetails(crn: String): PersonalDetails {
        val person = personRepository.getByCrn(crn)
        val phoneNumber =
            if (featureFlags.enabled("manage_my_community_sentence-phone_number")) {
                person.manager.staff.user?.username
                    ?.let { ldapTemplate.findPhoneByUsername(it) }
            } else {
                null
            }
        val mainAddress = personAddressRepository.findMainAddress(person.id)
        val emergencyContacts = personalContactRepository.findEmergencyContacts(person.id)
        val pdu = person.manager.team.district.borough
        return PersonalDetails(
            name = person.name(),
            preferredName = person.preferredName,
            dateOfBirth = person.dateOfBirth,
            lastUpdatedAt = person.lastUpdatedDatetime,
            mainAddress = mainAddress?.toModel(),
            telephoneNumber = person.telephoneNumber,
            mobileNumber = person.mobileNumber,
            emailAddress = person.emailAddress,
            emergencyContacts = emergencyContacts.map { it.toModel() },
            preferredLanguage = person.language?.toModel(),
            hasDisability = person.hasDisability,
            disabilityAnswer = person.disabilityAnswer?.toModel(),
            practitioner = Manager(
                code = person.manager.staff.code,
                name = person.manager.staff.name(),
                team = with(person.manager.team) { Team(telephone, officeLocations.map { it.toModel() }) },
                telephoneNumber = phoneNumber,
                pdu = pdu.toModel(),
                region = pdu.provider.toModel(),
            )
        )
    }
}
