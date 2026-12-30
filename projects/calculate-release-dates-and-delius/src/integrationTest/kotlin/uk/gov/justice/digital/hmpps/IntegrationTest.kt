package uk.gov.justice.digital.hmpps

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue
import uk.gov.justice.digital.hmpps.data.TestData.PersonData.HISTORICAL_PMEX_PERSON
import uk.gov.justice.digital.hmpps.data.TestData.PersonData.NOT_EXCLUDED_PERSON
import uk.gov.justice.digital.hmpps.data.TestData.PersonData.PERSON
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.DEREGISTRATION_CONTACT_TYPE
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.PMEX_TYPE
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.REGISTRATION_CONTACT_TYPE
import uk.gov.justice.digital.hmpps.data.TestData.RegistrationData.PMEX_REGISTRATION
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.MessageAttributes
import uk.gov.justice.digital.hmpps.message.Notification
import uk.gov.justice.digital.hmpps.messaging.HmppsChannelManager
import uk.gov.justice.digital.hmpps.messaging.NotificationExtensions.withNomisId
import uk.gov.justice.digital.hmpps.messaging.Notifier
import uk.gov.justice.digital.hmpps.publisher.NotificationPublisher
import uk.gov.justice.digital.hmpps.repository.*
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import java.time.LocalDate

@SpringBootTest
internal class IntegrationTest @Autowired constructor(
    @Value($$"${messaging.consumer.queue}") private val queueName: String,
    private val channelManager: HmppsChannelManager,
    private val registrations: RegistrationRepository,
    private val deregistrations: DeregistrationRepository,
    private val contacts: ContactRepository,
    private val history: RegistrationHistoryRepository,
    private val domainEvents: DomainEventRepository,
    private val objectMapper: ObjectMapper,
    private val notifier: Notifier,
) {
    @MockitoBean
    private lateinit var telemetryService: TelemetryService

    @MockitoBean(name = "queuePublisher")
    private lateinit var queuePublisher: NotificationPublisher

    @Test
    fun `excluded offences create PMEX registration`() {
        val notification = prepEvent("release-dates-changed")
        publish(notification)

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
        assertThat(historyEntry.startDate).isEqualTo(notification.message.occurredAt)
        val domainEvent = domainEvents.forCrn(PERSON.crn).single()
        assertThat(domainEvent.eventType).isEqualTo("probation-case.registration.added")
        assertThat(domainEvent.additionalInformation["registerTypeCode"]).isEqualTo("PMEX")
        verify(telemetryService).trackEvent(
            "ProgressionModelExclusionAdded",
            mapOf("nomisId" to PERSON.nomisId, "occurredAt" to notification.message.occurredAt.toString())
        )

        // Second event does not create a duplicate registration
        publish(prepEvent("release-dates-changed"))
        assertThat(registrations.findAll().filter { it.person.id == PERSON.id }).hasSize(1)
        assertThat(domainEvents.forCrn(PERSON.crn)).hasSize(1)
        verify(telemetryService).trackEvent(
            "ProgressionModelExclusionAlreadyExists",
            mapOf("nomisId" to PERSON.nomisId, "occurredAt" to notification.message.occurredAt.toString())
        )
    }

    @Test
    fun `case with no excluded offences does not create a registration`() {
        publish(prepEvent("release-dates-changed").withNomisId(NOT_EXCLUDED_PERSON.nomisId!!))
        assertThat(registrations.findAll()).noneMatch { it.person.id == NOT_EXCLUDED_PERSON.id }
        assertThat(contacts.findAll()).noneMatch { it.person.id == NOT_EXCLUDED_PERSON.id }
        assertThat(domainEvents.forCrn(NOT_EXCLUDED_PERSON.crn)).isEmpty()
    }

    @Test
    fun `case with no excluded offences deregisters an existing PMEX only once`() {
        val person = HISTORICAL_PMEX_PERSON
        val notification = prepEvent("release-dates-changed").withNomisId(person.nomisId!!)
        val occurredAt = notification.message.occurredAt
        val registrationId = requireNotNull(PMEX_REGISTRATION.id)
        assertThat(registrations.findById(registrationId)).isPresent()

        publish(notification)
        publish(notification)

        assertThat(registrations.findById(registrationId)).isEmpty()
        val deregistration = deregistrations.findAll().single { it.personId == person.id }
        assertThat(deregistration.date).isEqualTo(occurredAt)
        assertThat(deregistration.notes).isEqualTo("This registration has been removed because the more detailed record held by the Calculate Release Dates Service / Prison record indicates that there is no offence that should mean exclusion from the Progression Model.")
        assertThat(deregistration.contact.type.code).isEqualTo(DEREGISTRATION_CONTACT_TYPE.code)
        assertThat(deregistration.contact.date).isEqualTo(occurredAt.toLocalDate())
        assertThat(deregistration.contact.startTime).isEqualTo(occurredAt)
        val domainEvent = domainEvents.forCrn(person.crn).single()
        assertThat(domainEvent.eventType).isEqualTo("probation-case.registration.deregistered")
        assertThat(domainEvent.occurredAt).isEqualTo(occurredAt)
        assertThat(domainEvent.additionalInformation["registerTypeCode"]).isEqualTo(PMEX_TYPE.code)
        assertThat(domainEvent.additionalInformation["deregistrationId"].toString())
            .isEqualTo(deregistration.id.toString())
        val telemetryProperties = mapOf("nomisId" to person.nomisId, "occurredAt" to occurredAt.toString())
        verify(telemetryService).trackEvent("ProgressionModelExclusionDeregistered", telemetryProperties)
        verify(telemetryService).trackEvent("ProgressionModelExclusionNoActiveRegistration", telemetryProperties)
    }

    @Test
    fun `404 error is ignored`() {
        val notification = prepEvent("release-dates-changed").withNomisId("NOTFOUND")
        publish(notification)

        verify(telemetryService).trackEvent(
            "ProgressionModelExclusionEnvelopeNotFound",
            mapOf("nomisId" to "NOTFOUND", "occurredAt" to notification.message.occurredAt.toString())
        )
    }

    @Test
    fun `bulk update queues one internal event per NOMS number with an active custody record`() {
        notifier.requestBulkUpdate()

        val notifications = argumentCaptor<Notification<HmppsDomainEvent>>()
        verify(queuePublisher, times(2)).publish(notifications.capture())
        assertThat(notifications.allValues.map { it.message.personReference.findNomsNumber() })
            .containsExactlyInAnyOrder(PERSON.nomisId, NOT_EXCLUDED_PERSON.nomisId)
        assertThat(notifications.allValues).allSatisfy {
            assertThat(it.message.eventType).isEqualTo("calculate-release-dates.internal.bulk-update")
            assertThat(it.attributes).isEqualTo(MessageAttributes(it.message.eventType))
        }
    }

    private fun DomainEventRepository.forCrn(crn: String) = findAll()
        .map { objectMapper.readValue<HmppsDomainEvent>(it.messageBody) }
        .filter { it.personReference.findCrn() == crn }

    private fun publish(notification: Notification<HmppsDomainEvent>) {
        channelManager.getChannel(queueName).publishAndWait(notification)
    }
}
