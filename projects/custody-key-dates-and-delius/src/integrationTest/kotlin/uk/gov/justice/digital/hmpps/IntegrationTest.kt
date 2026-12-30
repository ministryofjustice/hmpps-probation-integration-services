package uk.gov.justice.digital.hmpps

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyMap
import org.mockito.kotlin.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import uk.gov.justice.digital.hmpps.data.generator.MessageGenerator
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator
import uk.gov.justice.digital.hmpps.data.generator.SentenceGenerator.DEFAULT_CUSTODY
import uk.gov.justice.digital.hmpps.flags.FeatureFlags
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.Custody
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.CustodyDateType
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.CustodyRepository
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.KeyDateRepository
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.contact.ContactRepository
import uk.gov.justice.digital.hmpps.integrations.delius.person.Person
import uk.gov.justice.digital.hmpps.message.*
import uk.gov.justice.digital.hmpps.messaging.CustodyDateChanged
import uk.gov.justice.digital.hmpps.messaging.HmppsChannelManager
import uk.gov.justice.digital.hmpps.resourceloader.ResourceLoader
import uk.gov.justice.digital.hmpps.telemetry.TelemetryMessagingExtensions.notificationReceived
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.CompletableFuture

@SpringBootTest
internal class IntegrationTest @Autowired constructor(
    @Value($$"${messaging.consumer.queue}")
    private val queueName: String,
    @Value($$"${messaging.producer.topic}")
    private val topicName: String,
    private val channelManager: HmppsChannelManager,
    private val contactRepository: ContactRepository,
    private val custodyRepository: CustodyRepository,
    private val keyDateRepository: KeyDateRepository,
) {

    @MockitoBean
    lateinit var featureFlags: FeatureFlags

    @MockitoBean
    lateinit var telemetryService: TelemetryService

    private val sedDate = "2029-09-10"

    @BeforeEach
    fun clearTopic() {
        val topic = channelManager.getChannel(topicName)
        do {
            val message = topic.receive()?.also { topic.done(it.id) }
        } while (message != null)
    }

    @Test
    fun `Custody Key Dates updated as expected`() {
        featureFlagEnabled(true)
        val notification = Notification(message = MessageGenerator.SENTENCE_DATE_CHANGED)

        val first = CompletableFuture.runAsync {
            channelManager.getChannel(queueName).publishAndWait(notification)
        }
        val second = CompletableFuture.runAsync {
            channelManager.getChannel(queueName).publishAndWait(notification)
        }

        CompletableFuture.allOf(first, second).join()

        verify(telemetryService, times(2)).notificationReceived(notification)

        val custodyId = custodyRepository.findCustodyId(PersonGenerator.DEFAULT.id, DEFAULT_CUSTODY.bookingRef).first()
        val custody = custodyRepository.findCustodyById(custodyId)
        assertThat(custody.disposal.sdsPlus, equalTo(null))
        verifyUpdatedKeyDates(custody)
        verifyContactCreated()

        verify(telemetryService).trackEvent(
            eq("KeyDatesUpdated"),
            check {
                assertThat(it[CustodyDateType.SENTENCE_EXPIRY_DATE.code], equalTo(sedDate))
            },
            anyMap()
        )

        verify(telemetryService).trackEvent(
            eq("KeyDatesUnchanged"),
            anyMap(),
            anyMap()
        )

        verifyDomainEventPublished(PersonGenerator.DEFAULT)
    }

    @Test
    fun `Custody Key Dates updated from SENTENCE_CHANGED event`() {
        featureFlagEnabled(true)
        val notification = Notification(
            message = MessageGenerator.SENTENCE_CHANGED,
            attributes = MessageAttributes(eventType = "SENTENCE_CHANGED")
        )

        val custodyId =
            custodyRepository.findCustodyId(PersonGenerator.PERSON_WITH_KEYDATES_BY_CRN.id, "48340A").first()

        var custody = custodyRepository.findCustodyById(custodyId)

        //check key date is soft deleted b4 message is processed
        val led = custody.keyDate(CustodyDateType.LICENCE_EXPIRY_DATE.code)
        assertThat(led?.softDeleted, equalTo(true))

        val first = CompletableFuture.runAsync {
            channelManager.getChannel(queueName).publishAndWait(notification)
        }
        val second = CompletableFuture.runAsync {
            channelManager.getChannel(queueName).publishAndWait(notification)
        }

        CompletableFuture.allOf(first, second).join()

        verify(telemetryService, times(2)).notificationReceived(notification)


        custody = custodyRepository.findCustodyById(custodyId)
        verifyUpdatedKeyDates(custody)

        verify(telemetryService).trackEvent(
            eq("KeyDatesUpdated"),
            check {
                assertThat(it[CustodyDateType.SENTENCE_EXPIRY_DATE.code], equalTo(sedDate))
            },
            anyMap()
        )

        verify(telemetryService).trackEvent(
            eq("KeyDatesUnchanged"),
            anyMap(),
            anyMap()
        )

        verifyDomainEventPublished(PersonGenerator.PERSON_WITH_KEYDATES_BY_CRN)
    }

    @Test
    fun `EMED is created and FTHRD is deleted when Delius disposal has SDS plus flag`() {
        featureFlagEnabled(true)
        val notification = Notification(message = MessageGenerator.SENTENCE_DATE_CHANGED_SDS)
        channelManager.getChannel(queueName).publishAndWait(notification)
        val custodyId = custodyRepository.findCustodyId(PersonGenerator.SDS_PLUS_PERSON.id, "78340A").first()
        val custody = custodyRepository.findCustodyById(custodyId)

        assertThat(custody.disposal.sdsPlus, equalTo(true))
        assertThat(
            custody.keyDate(CustodyDateType.ELECTRONIC_MONITORING_END_DATE.code)?.date,
            equalTo(LocalDate.parse("2026-12-04"))
        )
        assertThat(custody.keyDate(CustodyDateType.FINAL_THIRD_START_DATE.code), equalTo(null))

        verify(telemetryService).trackEvent(
            eq("SdsPlusFlagUpdated"),
            eq(
                mapOf(
                    "crn" to PersonGenerator.SDS_PLUS_PERSON.crn,
                    "nomsNumber" to PersonGenerator.SDS_PLUS_PERSON.nomsId,
                    "eventNumber" to custody.disposal.event.eventNumber,
                    "sdsPlus" to "true",
                    "sdsPlusBefore" to "true",
                    "sdsPlusChanged" to "false",
                    "finalThirdRemoved" to "1"
                )
            ),
            anyMap()
        )
    }

    @Test
    fun `Custody Key Dates calculated from CRDS data when feature flag disabled`() {
        featureFlagEnabled(false)
        val notification = Notification(message = MessageGenerator.SENTENCE_DATE_CHANGED_CRDS)

        channelManager.getChannel(queueName).publishAndWait(notification)

        verify(telemetryService).notificationReceived(notification)

        val custodyId = custodyRepository.findCustodyId(PersonGenerator.CRDS_PERSON.id, "88340A").first()
        val custody = custodyRepository.findCustodyById(custodyId)

        // Check disposal.sdsPlus is updated to false from CRDS envelope
        assertThat(custody.disposal.sdsPlus, equalTo(false))

        val emed = custody.keyDate(CustodyDateType.ELECTRONIC_MONITORING_END_DATE.code)
        val fthrd = custody.keyDate(CustodyDateType.FINAL_THIRD_START_DATE.code)

        assertNotNull(emed)
        assertNotNull(fthrd)

        assertThat(emed!!.date, equalTo(LocalDate.parse("2022-11-29")))
        assertThat(fthrd!!.date, equalTo(LocalDate.parse("2025-08-24")))

        verify(telemetryService).trackEvent(
            eq("KeyDatesUpdated"),
            anyMap(),
            anyMap()
        )
    }

    @Test
    fun `SDS Plus disposal updated from CRDS data and final third date removed`() {
        val notification = Notification(message = MessageGenerator.SENTENCE_DATE_CHANGED_CRDS_SDS)

        // Starts with final third
        assertNotNull(run {
            val custodyId = custodyRepository.findCustodyId(PersonGenerator.CRDS_PERSON_SDS_PLUS.id, "98340A").first()
            val custody = custodyRepository.findCustodyById(custodyId)
            custody.keyDate(CustodyDateType.FINAL_THIRD_START_DATE.code)
        })

        channelManager.getChannel(queueName).publishAndWait(notification)

        verify(telemetryService).notificationReceived(notification)

        val custodyId = custodyRepository.findCustodyId(PersonGenerator.CRDS_PERSON_SDS_PLUS.id, "98340A").first()
        val custody = custodyRepository.findCustodyById(custodyId)

        // Check disposal.sdsPlus is updated to true from CRDS envelope
        assertThat(custody.disposal.sdsPlus, equalTo(true))

        val emed = custody.keyDate(CustodyDateType.ELECTRONIC_MONITORING_END_DATE.code)
        val fthrd = custody.keyDate(CustodyDateType.FINAL_THIRD_START_DATE.code)

        assertNotNull(emed)

        // Final third is removed
        assertThat(fthrd, equalTo(null))

        assertThat(emed!!.date, equalTo(LocalDate.parse("2023-01-27")))

        verify(telemetryService).trackEvent(
            eq("SdsPlusFlagUpdated"),
            eq(
                mapOf(
                    "crn" to PersonGenerator.CRDS_PERSON_SDS_PLUS.crn,
                    "nomsNumber" to PersonGenerator.CRDS_PERSON_SDS_PLUS.nomsId,
                    "eventNumber" to custody.disposal.event.eventNumber,
                    "sdsPlus" to "true",
                    "sdsPlusBefore" to "null",
                    "sdsPlusChanged" to "true",
                    "finalThirdRemoved" to "1"
                )
            ),
            anyMap()
        )

        verify(telemetryService).trackEvent(
            eq("KeyDatesUpdated"),
            anyMap(),
            anyMap()
        )
    }

    @Test
    fun `derived dates use newly added ACR and SED`() {
        featureFlagEnabled(true)
        val person = PersonGenerator.PERSON_WITH_KEYDATES
        val custodyId = custodyRepository.findCustodyId(person.id, "38340A").single()
        keyDateRepository.deleteAll(custodyRepository.findCustodyById(custodyId).keyDates)
        assertThat(custodyRepository.findCustodyById(custodyId).keyDates.isEmpty(), equalTo(true))

        val notification = Notification(
            message = CustodyDateChanged(bookingId = 1200836, offenderIdDisplay = person.nomsId!!)
        )
        channelManager.getChannel(queueName).publishAndWait(notification)

        val custody = custodyRepository.findCustodyById(custodyId)
        assertThat(
            custody.keyDate(CustodyDateType.AUTOMATIC_CONDITIONAL_RELEASE_DATE.code)?.date,
            equalTo(LocalDate.parse("2027-01-17"))
        )
        assertThat(
            custody.keyDate(CustodyDateType.SENTENCE_EXPIRY_DATE.code)?.date,
            equalTo(LocalDate.parse("2027-01-16"))
        )
        assertThat(
            custody.keyDate(CustodyDateType.ELECTRONIC_MONITORING_END_DATE.code)?.date,
            equalTo(LocalDate.parse("2027-01-20"))
        )
        assertThat(
            custody.keyDate(CustodyDateType.FINAL_THIRD_START_DATE.code)?.date,
            equalTo(LocalDate.parse("2026-12-30"))
        )
    }

    @Test
    fun `PSSED key date is added when disposal type has pss requirement`() {
        featureFlagEnabled(true)
        val notification = Notification(
            message = MessageGenerator.SENTENCE_DATE_CHANGED,
            attributes = MessageAttributes(eventType = "SENTENCE_DATES-CHANGED")
        )
        // Override to use PSS person's booking
        val pssNotification = notification.copy(
            message = ResourceLoader.message<CustodyDateChanged>("sentence-date-changed-pss")
        )
        channelManager.getChannel(queueName).publishAndWait(pssNotification)

        val custodyId = custodyRepository.findCustodyId(PersonGenerator.PSS_PERSON.id, "68340A").first()
        val custody = custodyRepository.findCustodyById(custodyId)
        val pssed = custody.keyDates.firstOrNull { it.type.code == "PSSED" }
        assertNotNull(pssed)
        assertThat(pssed!!.date, equalTo(LocalDate.parse("2026-06-15")))
    }

    private fun Custody.keyDate(code: String) = keyDates.firstOrNull { it.type.code == code }

    private fun featureFlagEnabled(enabled: Boolean) {
        whenever(featureFlags.enabled("calculate-key-dates-from-delius")).thenReturn(enabled)
    }

    private fun verifyUpdatedKeyDates(custody: Custody) {
        val sed = custody.keyDate(CustodyDateType.SENTENCE_EXPIRY_DATE.code)
        val crd = custody.keyDate(CustodyDateType.AUTOMATIC_CONDITIONAL_RELEASE_DATE.code)
        val led = custody.keyDate(CustodyDateType.LICENCE_EXPIRY_DATE.code)
        val erd = custody.keyDate(CustodyDateType.EXPECTED_RELEASE_DATE.code)
        val hde = custody.keyDate(CustodyDateType.HDC_EXPECTED_DATE.code)
        val pr1 = custody.keyDate(CustodyDateType.SUSPENSION_DATE_IF_RESET.code)
        val emed = custody.keyDate(CustodyDateType.ELECTRONIC_MONITORING_END_DATE.code)
        val fthrd = custody.keyDate(CustodyDateType.FINAL_THIRD_START_DATE.code)

        assertThat(sed?.date, equalTo(LocalDate.parse(sedDate)))
        assertThat(crd?.date, equalTo(LocalDate.parse("2026-11-26")))
        assertThat(led?.date, equalTo(LocalDate.parse("2029-09-11")))
        assertThat(erd?.date, equalTo(LocalDate.parse("2026-11-27")))
        assertThat(hde?.date, equalTo(LocalDate.parse("2026-10-28")))
        assertThat(pr1?.date, equalTo(LocalDate.parse("2028-10-05")))
        assertThat(emed?.date, equalTo(LocalDate.parse("2026-11-29")))
        assertThat(fthrd?.date, equalTo(LocalDate.parse("2029-08-24")))

        assertThat(led?.softDeleted, equalTo(false))
    }

    private fun verifyContactCreated() {
        val event = DEFAULT_CUSTODY.disposal.event
        val contact = contactRepository.findAll()
            .firstOrNull { it.personId == PersonGenerator.DEFAULT.id && it.eventId == event.id }
        assertNotNull(contact)
        assertThat(
            contact!!.date.truncatedTo(ChronoUnit.DAYS),
            equalTo(ZonedDateTime.now().truncatedTo(ChronoUnit.DAYS))
        )
        assertThat(contact.staffId, equalTo(3))
        assertThat(contact.teamId, equalTo(2))
        assertThat(contact.providerId, equalTo(1))
        assertThat(
            contact.notes,
            equalTo(
                """
            LED 11/09/2029
            ACR 26/11/2026
            SED 10/09/2029
            EXP 27/11/2026
            HDE 28/10/2026
            PR1 05/10/2028
            EMED 29/11/2026
            FTHRD 24/08/2029
                """.trimIndent()
            )
        )
    }

    private fun verifyDomainEventPublished(person: Person) {
        val topic = channelManager.getChannel(topicName)

        val notification = topic.pollFor(1).single().also { topic.done(it.id) }
        val event = notification.message as HmppsDomainEvent
        assertThat(notification.eventType, equalTo("probation-case.custody-key-dates.updated"))
        assertThat(event.eventType, equalTo("probation-case.custody-key-dates.updated"))
        assertThat(event.version, equalTo(1))
        assertThat(event.description, equalTo("Probation case updated with custody key dates"))
        assertThat(
            event.personReference,
            equalTo(
                PersonReference(
                    listOf(
                        PersonIdentifier("NOMS", person.nomsId!!),
                        PersonIdentifier("CRN", person.crn)
                    )
                )
            )
        )
    }
}
