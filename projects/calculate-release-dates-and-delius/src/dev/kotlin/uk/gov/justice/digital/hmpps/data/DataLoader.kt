package uk.gov.justice.digital.hmpps.data

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.data.generator.UserGenerator
import uk.gov.justice.digital.hmpps.data.loader.BaseDataLoader
import uk.gov.justice.digital.hmpps.data.manager.DataManager

@Component
class DataLoader(dataManager: DataManager) : BaseDataLoader(dataManager) {
    override fun systemUser() = UserGenerator.AUDIT_USER

    override fun setupData() {
        saveAll(
            TestData.ReferenceData.PMEX_TYPE,
            TestData.ReferenceData.REGISTRATION_CONTACT_TYPE,
            TestData.ReferenceData.DEREGISTRATION_CONTACT_TYPE,
            TestData.ReferenceData.DOMAIN_EVENT_TYPES,
            TestData.ReferenceData.REGISTRATION_ADDED_EVENT_TYPE,
            TestData.ReferenceData.REGISTRATION_DEREGISTERED_EVENT_TYPE,
            TestData.PersonData.PERSON,
            TestData.PersonData.NOT_EXCLUDED_PERSON,
            TestData.PersonData.HISTORICAL_PMEX_PERSON,
            TestData.PersonData.NO_NOMIS_ID_PERSON,
            TestData.RegistrationData.PMEX_CONTACT,
            TestData.RegistrationData.PMEX_REGISTRATION,
            *TestData.SentenceData.CUSTODIAL.toTypedArray(),
            TestData.SentenceData.NON_CUSTODIAL,
        )
    }
}
