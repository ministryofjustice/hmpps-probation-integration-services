package uk.gov.justice.digital.hmpps

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue
import uk.gov.justice.digital.hmpps.data.TestData.PersonData.NOT_EXCLUDED_PERSON
import uk.gov.justice.digital.hmpps.data.TestData.PersonData.PERSON
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.PMEX_TYPE
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.REGISTRATION_CONTACT_TYPE
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.Notification
import uk.gov.justice.digital.hmpps.messaging.HmppsChannelManager
import uk.gov.justice.digital.hmpps.messaging.NotificationExtensions.withNomisId
import uk.gov.justice.digital.hmpps.repository.ContactRepository
import uk.gov.justice.digital.hmpps.repository.DomainEventRepository
import uk.gov.justice.digital.hmpps.repository.RegistrationHistoryRepository
import uk.gov.justice.digital.hmpps.repository.RegistrationRepository
import java.time.LocalDate

@SpringBootTest
internal class IntegrationTest @Autowired constructor(
    @Value($$"${messaging.consumer.queue}") private val queueName: String,
    private val channelManager: HmppsChannelManager,
    private val registrations: RegistrationRepository,
    private val contacts: ContactRepository,
    private val history: RegistrationHistoryRepository,
    private val domainEvents: DomainEventRepository,
    private val objectMapper: ObjectMapper,
) {
    @Test
    fun `excluded offences create PMEX registration`() {
        publish(prepEvent("release-dates-changed"))

        val registration = registrations.findAll().single { it.person.id == PERSON.id }
        assertThat(registration.deregistered).isFalse()
        assertThat(registration.softDeleted).isFalse()
        assertThat(registration.type.id).isEqualTo(PMEX_TYPE.id)
        assertThat(registration.date).isEqualTo(LocalDate.of(2026, 12, 3))
        assertThat(registration.teamId).isEqualTo(PERSON.manager.teamId)
        assertThat(registration.staffId).isEqualTo(PERSON.manager.staffId)
        assertThat(registration.notes).isEqualTo("This registration has been added because the Calculate Release Dates Service has identified from the Prison record that this person has a custodial order for an offence that means that they are excluded from the Progression Model.")
        assertThat(registration.contact.type.code).isEqualTo(REGISTRATION_CONTACT_TYPE.code)
        assertThat(registration.contact.date).isEqualTo(registration.date)
        assertThat(registration.contact.description).isEqualTo("Registration of type Progression Model Exclusion added")
        val historyEntry = history.findAll().single { it.registration.id == registration.id }
        assertThat(historyEntry.startDate).isEqualTo(registration.date)

        val event = domainEvents.forCrn(PERSON.crn).single()
        assertThat(event.eventType).isEqualTo("probation-case.registration.added")
        assertThat(event.additionalInformation["registerTypeCode"]).isEqualTo("PMEX")

        // Second event does not create a duplicate registration
        publish(prepEvent("release-dates-changed"))
        assertThat(registrations.findAll().filter { it.person.id == PERSON.id }).hasSize(1)
        assertThat(domainEvents.forCrn(PERSON.crn)).hasSize(1)
    }

    @Test
    fun `case with no excluded offences does not create a registration`() {
        publish(prepEvent("release-dates-changed").withNomisId(NOT_EXCLUDED_PERSON.nomisId!!))
        assertThat(registrations.findAll()).noneMatch { it.person.id == NOT_EXCLUDED_PERSON.id }
        assertThat(contacts.findAll()).noneMatch { it.person.id == NOT_EXCLUDED_PERSON.id }
        assertThat(domainEvents.forCrn(NOT_EXCLUDED_PERSON.crn)).isEmpty()
    }

    private fun DomainEventRepository.forCrn(crn: String) = findAll()
        .map { objectMapper.readValue<HmppsDomainEvent>(it.messageBody) }
        .filter { it.personReference.findCrn() == crn }

    private fun publish(notification: Notification<HmppsDomainEvent>) {
        channelManager.getChannel(queueName).publishAndWait(notification)
    }
}
