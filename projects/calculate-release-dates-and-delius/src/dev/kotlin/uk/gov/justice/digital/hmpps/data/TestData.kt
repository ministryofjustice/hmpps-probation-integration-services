package uk.gov.justice.digital.hmpps.data

import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.contact.Contact
import uk.gov.justice.digital.hmpps.entity.contact.ContactType
import uk.gov.justice.digital.hmpps.entity.person.Manager
import uk.gov.justice.digital.hmpps.entity.person.Person
import uk.gov.justice.digital.hmpps.entity.reference.Dataset
import uk.gov.justice.digital.hmpps.entity.reference.ReferenceData
import uk.gov.justice.digital.hmpps.entity.registration.RegisterType
import uk.gov.justice.digital.hmpps.entity.registration.Registration
import uk.gov.justice.digital.hmpps.entity.sentence.Custody
import uk.gov.justice.digital.hmpps.entity.sentence.Disposal
import uk.gov.justice.digital.hmpps.entity.sentence.Event
import java.time.ZonedDateTime

object TestData {
    object PersonData {
        val PERSON = Person(id(), "A000001", "A0001AA", manager = manager())
        val NOT_EXCLUDED_PERSON = Person(id(), "A000002", "A0002AA", manager = manager())
        val HISTORICAL_PMEX_PERSON = Person(id(), "A000003", "A0003AA", manager = manager())
        val NO_NOMIS_ID_PERSON = Person(id(), "A000004", null, manager = manager())
        private fun manager() = Manager(id(), 1, 2, 3)
    }

    object SentenceData {
        val NON_CUSTODIAL = Disposal(id(), Event(id(), PersonData.HISTORICAL_PMEX_PERSON))
        val CUSTODIAL = listOf(
            Custody(id(), Disposal(id(), Event(id(), PersonData.PERSON))),
            Custody(id(), Disposal(id(), Event(id(), PersonData.PERSON))),
            Custody(id(), Disposal(id(), Event(id(), PersonData.NOT_EXCLUDED_PERSON))),
            Custody(id(), Disposal(id(), Event(id(), PersonData.NO_NOMIS_ID_PERSON))),
        )
    }

    object ReferenceData {
        val PMEX_TYPE = RegisterType(id(), RegisterType.PROGRESSION_MODEL_EXCLUDED, "Progression Model Exclusion")
        val REGISTRATION_CONTACT_TYPE = ContactType(id(), ContactType.REGISTRATION)
        val DEREGISTRATION_CONTACT_TYPE = ContactType(id(), ContactType.DEREGISTRATION)
        val DOMAIN_EVENT_TYPES = Dataset(id(), "DOMAIN EVENT TYPE")
        val REGISTRATION_ADDED_EVENT_TYPE = ReferenceData(id(), "probation-case.registration.added", DOMAIN_EVENT_TYPES)
        val REGISTRATION_DEREGISTERED_EVENT_TYPE =
            ReferenceData(id(), "probation-case.registration.deregistered", DOMAIN_EVENT_TYPES)
    }

    object RegistrationData {
        private val registeredAt = ZonedDateTime.parse("2026-11-03T13:00:00Z")
        val PMEX_CONTACT = Contact(
            id = id(),
            person = PersonData.HISTORICAL_PMEX_PERSON,
            type = ReferenceData.REGISTRATION_CONTACT_TYPE,
            date = registeredAt.toLocalDate(),
            startTime = registeredAt,
        )
        val PMEX_REGISTRATION = Registration(
            id = id(),
            person = PersonData.HISTORICAL_PMEX_PERSON,
            date = registeredAt.toLocalDate(),
            type = ReferenceData.PMEX_TYPE,
            contact = PMEX_CONTACT,
        )
    }
}
