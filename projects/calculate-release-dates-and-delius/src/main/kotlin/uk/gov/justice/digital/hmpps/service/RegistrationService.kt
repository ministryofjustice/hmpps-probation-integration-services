package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.entity.contact.Contact
import uk.gov.justice.digital.hmpps.entity.contact.ContactType
import uk.gov.justice.digital.hmpps.entity.registration.Deregistration
import uk.gov.justice.digital.hmpps.entity.registration.Registration
import uk.gov.justice.digital.hmpps.entity.registration.RegistrationHistory
import uk.gov.justice.digital.hmpps.repository.*
import uk.gov.justice.digital.hmpps.service.RegistrationService.Result.*
import java.time.ZonedDateTime

@Service
class RegistrationService(
    private val personRepository: PersonRepository,
    private val registrationRepository: RegistrationRepository,
    private val deregistrationRepository: DeregistrationRepository,
    private val registerTypeRepository: RegisterTypeRepository,
    private val historyRepository: RegistrationHistoryRepository,
    private val contactRepository: ContactRepository,
    private val contactTypeRepository: ContactTypeRepository,
    private val domainEventService: DomainEventService,
) {
    enum class Result {
        PersonNotFound,
        AlreadyExists,
        Added,
        NoActiveRegistration,
        Deregistered,
    }

    @Transactional
    fun addRegistration(nomisId: String, typeCode: String, occurredAt: ZonedDateTime): Result {
        // Lock the offender before checking the register so that concurrent messages cannot add duplicates.
        val person = personRepository.findByNomisId(nomisId) ?: return PersonNotFound
        if (registrationRepository.existsByPersonIdAndTypeCode(person.id, typeCode)) return AlreadyExists

        val registerType = registerTypeRepository.getByCode(typeCode)
        val contact = contactRepository.save(
            Contact(
                person = person,
                type = contactTypeRepository.getByCode(ContactType.REGISTRATION),
                description = "Registration of type ${registerType.description} added",
                date = occurredAt.toLocalDate(),
                startTime = occurredAt,
            )
        )
        val registration = registrationRepository.save(
            Registration(
                person = person,
                type = registerType,
                date = occurredAt.toLocalDate(),
                contact = contact,
                notes = "This registration has been added because the Calculate Release Dates Service has identified from the Prison record that this person has a custodial order for an offence that means that they are excluded from the Progression Model."
            )
        )
        historyRepository.save(RegistrationHistory(registration = registration, startDate = occurredAt))
        domainEventService.publishRegistrationAdded(registration, occurredAt)
        return Added
    }

    @Transactional
    fun deregister(nomisId: String, typeCode: String, occurredAt: ZonedDateTime): Result {
        val person = personRepository.findByNomisId(nomisId) ?: return PersonNotFound
        val registrations = registrationRepository.findAllByPersonIdAndTypeCode(person.id, typeCode)
            .ifEmpty { return NoActiveRegistration }

        val contactType = contactTypeRepository.getByCode(ContactType.DEREGISTRATION)
        registrations.forEach { registration ->
            val contact = contactRepository.save(
                Contact(
                    person = person,
                    type = contactType,
                    description = "De-registration of type ${registration.type.description}",
                    date = occurredAt.toLocalDate(),
                    startTime = occurredAt,
                )
            )
            val deregistration = deregistrationRepository.save(
                Deregistration(
                    registration = registration,
                    contact = contact,
                    date = occurredAt,
                    notes = "This registration has been removed because the more detailed record held by the Calculate Release Dates Service / Prison record indicates that there is no offence that should mean exclusion from the Progression Model."
                )
            )
            registration.deregistered = true
            domainEventService.publishDeregistration(deregistration, occurredAt)
        }
        return Deregistered
    }
}
