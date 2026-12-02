package uk.gov.justice.digital.hmpps

import com.github.tomakehurst.wiremock.client.WireMock.*
import com.github.tomakehurst.wiremock.matching.RequestPatternBuilder
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.within
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.justice.digital.hmpps.data.generator.DocumentGenerator.FINAL_DOCUMENT
import uk.gov.justice.digital.hmpps.data.generator.UserGenerator
import uk.gov.justice.digital.hmpps.entity.CourtReportRepository
import uk.gov.justice.digital.hmpps.entity.DocumentRepository
import uk.gov.justice.digital.hmpps.message.MessageAttributes
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.PRE_SENTENCE_REPORT_COMPLETED
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.PRE_SENTENCE_REPORT_LOCKED
import uk.gov.justice.digital.hmpps.telemetry.TelemetryMessagingExtensions.notificationReceived
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

internal class MessagingIntegrationTest @Autowired constructor(
    private val documentRepository: DocumentRepository,
    private val courtReportRepository: CourtReportRepository
) : BaseIntegrationTest() {

    @BeforeEach
    fun resetWireMockRequests() {
        wireMockServer.resetRequests()
    }

    @Test
    fun `psr not found`() {
        // Given a message with a detail url that returns 404
        val notification = prepEvent("pre-sentence-report-created", wireMockServer.port()).run {
            copy(message = message.copy(detailUrl = "http://localhost:${wireMockServer.port()}/pre-sentence-report/pdf/404"))
        }

        // When it is received
        channelManager.getChannel(queueName).publishAndWait(notification)

        // Then it is logged to telemetry
        verify(telemetryService).notificationReceived(notification)

        // But no changes are made
        verify(telemetryService, never()).trackEvent(eq("DocumentUploaded"), any(), any())
        wireMockServer.verify(0, anyRequestedFor(urlPathMatching("/alfresco/.*")))
    }

    @Test
    fun `document not found`() {
        // Given a message with a non-existent psr id
        val notification = prepEvent("pre-sentence-report-created", wireMockServer.port()).run {
            copy(message = message.copy(additionalInformation = mapOf("psrId" to "99999999-9999-9999-9999-999999999999")))
        }

        // When it is received
        channelManager.getChannel(queueName).publishAndWait(notification)

        // Then it is logged to telemetry
        verify(telemetryService).notificationReceived(notification)

        // But no changes are made
        verify(telemetryService, never()).trackEvent(eq("DocumentUploaded"), any(), any())
        wireMockServer.verify(0, anyRequestedFor(urlPathMatching("/alfresco/.*")))
    }

    @Test
    fun `invalid pdf`() {
        // Given a message with a detail url that returns a bad response
        val notification = prepEvent("pre-sentence-report-created", wireMockServer.port()).run {
            copy(message = message.copy(detailUrl = "http://localhost:${wireMockServer.port()}/pre-sentence-report/pdf/invalid"))
        }

        // When it is received
        channelManager.getChannel(queueName).publishAndWait(notification)

        // Then it is logged to telemetry
        verify(telemetryService).notificationReceived(notification)

        // But no changes are made
        verify(telemetryService, never()).trackEvent(eq("DocumentUploaded"), any(), any())
        wireMockServer.verify(0, anyRequestedFor(urlPathMatching("/alfresco/.*")))
    }

    @Test
    fun `psr is created`() {
        // Given a message
        val notification = prepEvent("pre-sentence-report-created", wireMockServer.port())

        // When it is received
        channelManager.getChannel(queueName).publishAndWait(notification)

        // Then it is logged to telemetry
        verify(telemetryService).notificationReceived(notification)
        verify(telemetryService).trackEvent(
            "DocumentUploaded",
            mapOf(
                "crn" to "X012771",
                "psrId" to "00000000-0000-0000-0000-000000000001",
                "username" to "TestUser"
            ),
            mapOf()
        )

        // And the document is updated in the database
        val document = documentRepository.findById(FINAL_DOCUMENT.id).get()
        assertThat(document.name).isEqualTo("Final Person's court report.pdf")
        assertThat(document.status).isEqualTo("Y")
        assertThat(document.workInProgress).isEqualTo("N")
        assertThat(document.lastSaved).isCloseTo(ZonedDateTime.now(), within(1, ChronoUnit.SECONDS))
        assertThat(document.lastUpdatedUserId).isEqualTo(UserGenerator.TEST_USER.id)
        // check the court report is marked as completed
        val courtReport = courtReportRepository.findById(FINAL_DOCUMENT.courtReport.id).get()
        assertThat(courtReport.completedDate).isEqualTo(notification.message.occurredAt.toLocalDate())
        assertThat(courtReport.lastUpdatedDatetime).isNotEqualTo(courtReport.createdDatetime)

        // And the file is uploaded to Alfresco
        wireMockServer.verify(
            postRequestedFor(urlEqualTo("/alfresco/uploadnew"))
                .withRequestBodyPart(aMultipart().withFileName("Final Person's court report.pdf").build())
                .withRequestBodyPart(
                    aMultipart().withName("fileName").withBody(equalTo("Final Person's court report.pdf")).build()
                )
                .withAlfrescoHeaders()
        )
    }

    @Test
    fun `psr is completed`() {
        val notification = prepNotification(PRE_SENTENCE_REPORT_COMPLETED)

        channelManager.getChannel(queueName).publishAndWait(notification)

        verify(telemetryService).notificationReceived(notification)
        verify(telemetryService).trackEvent(
            "DocumentMarkedAsCompleted",
            mapOf(
                "crn" to "X012771",
                "psrId" to "00000000-0000-0000-0000-000000000001",
                "username" to "TestUser"
            ),
            mapOf()
        )

        val document = documentRepository.findById(FINAL_DOCUMENT.id).get()
        assertThat(document.status).isEqualTo("N")
        assertThat(document.workInProgress).isEqualTo("N")
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/alfresco/uploadnew")).withAlfrescoHeaders())
    }

    @Test
    fun `psr is locked`() {
        val notification = prepNotification(PRE_SENTENCE_REPORT_LOCKED)
        val existingCompletedDate = LocalDate.of(2024, 1, 15)
        courtReportRepository.findById(FINAL_DOCUMENT.courtReport.id).get().apply {
            completedDate = existingCompletedDate
        }.also(courtReportRepository::save)

        channelManager.getChannel(queueName).publishAndWait(notification)

        verify(telemetryService).notificationReceived(notification)
        verify(telemetryService).trackEvent(
            "DocumentLocked",
            mapOf(
                "crn" to "X012771",
                "psrId" to "00000000-0000-0000-0000-000000000001",
                "username" to "TestUser"
            ),
            mapOf()
        )

        val document = documentRepository.findById(FINAL_DOCUMENT.id).get()
        assertThat(document.status).isEqualTo("Y")
        assertThat(document.workInProgress).isEqualTo("N")
        val courtReport = courtReportRepository.findById(FINAL_DOCUMENT.courtReport.id).get()
        assertThat(courtReport.completedDate).isEqualTo(existingCompletedDate)
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/alfresco/uploadnew")).withAlfrescoHeaders())
    }

    private fun prepNotification(eventType: String) =
        prepEvent("pre-sentence-report-created", wireMockServer.port()).let { notification ->
            notification.copy(
                message = notification.message.copy(eventType = eventType),
                attributes = MessageAttributes(eventType)
            )
        }

    private fun RequestPatternBuilder.withAlfrescoHeaders() = withHeader("Authorization", absent())
        .withHeader("X-DocRepository-Remote-User", equalTo("N00"))
        .withHeader("X-DocRepository-Real-Remote-User", equalTo("PreSentenceService"))
}