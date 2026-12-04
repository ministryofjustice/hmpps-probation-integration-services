package uk.gov.justice.digital.hmpps.data

import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.contact.ContactType
import uk.gov.justice.digital.hmpps.entity.person.Manager
import uk.gov.justice.digital.hmpps.entity.person.Person
import uk.gov.justice.digital.hmpps.entity.reference.Dataset
import uk.gov.justice.digital.hmpps.entity.reference.ReferenceData
import uk.gov.justice.digital.hmpps.entity.registration.RegisterType

object TestData {
    object PersonData {
        val PERSON = Person(id(), "A000001", "A0001AA", manager = manager())
        val NOT_EXCLUDED_PERSON = Person(id(), "A000002", "A0002AA", manager = manager())
        val HISTORICAL_PMEX_PERSON = Person(id(), "A000003", "A0003AA", manager = manager())
        private fun manager() = Manager(id(), 1, 2, 3)
    }

    object ReferenceData {
        val PMEX_TYPE = RegisterType(id(), RegisterType.PROGRESSION_MODEL_EXCLUDED, "Progression Model Exclusion")
        val REGISTRATION_CONTACT_TYPE = ContactType(id(), "ERGN")
        val DOMAIN_EVENT_TYPES = Dataset(id(), "DOMAIN EVENT TYPE")
        val REGISTRATION_ADDED_EVENT_TYPE = ReferenceData(id(), "probation-case.registration.added", DOMAIN_EVENT_TYPES)
    }
}
