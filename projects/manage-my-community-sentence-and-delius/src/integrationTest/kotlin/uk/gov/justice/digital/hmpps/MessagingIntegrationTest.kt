package uk.gov.justice.digital.hmpps

import tools.jackson.module.kotlin.jacksonObjectMapper
import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.http.HttpHeaders
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.client.AlfrescoDocument
import uk.gov.justice.digital.hmpps.client.AlfrescoUploadClient
import uk.gov.justice.digital.hmpps.client.DocumentManagementClient
import uk.gov.justice.digital.hmpps.client.DocumentManagementMetadata
import uk.gov.justice.digital.hmpps.data.TestData
import uk.gov.justice.digital.hmpps.entity.document.Document
import uk.gov.justice.digital.hmpps.entity.document.DocumentRepository
import uk.gov.justice.digital.hmpps.exception.NotFoundException
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.MessageAttributes
import uk.gov.justice.digital.hmpps.message.Notification
import uk.gov.justice.digital.hmpps.message.PersonIdentifier
import uk.gov.justice.digital.hmpps.message.PersonReference
import uk.gov.justice.digital.hmpps.messaging.Handler
import uk.gov.justice.digital.hmpps.repository.AlertRepository
import uk.gov.justice.digital.hmpps.repository.ContactRepository
import uk.gov.justice.digital.hmpps.telemetry.TelemetryMessagingExtensions.notificationReceived
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import java.time.LocalDateTime
import java.util.UUID

@SpringBootTest(
    webEnvironment = RANDOM_PORT,
    properties = ["integrations.alfresco.url=http://localhost:8089/alfresco"]
)
internal class MessagingIntegrationTest @Autowired constructor(
    private val handler: Handler,
    private val wireMockServer: WireMockServer,
    private val documentRepository: DocumentRepository,
    private val contactRepository: ContactRepository,
    private val alertRepository: AlertRepository,
) {
    @MockitoBean
    lateinit var telemetryService: TelemetryService

    @MockitoBean
    lateinit var documentManagementClient: DocumentManagementClient

    @MockitoBean
    lateinit var alfrescoUploadClient: AlfrescoUploadClient

    @BeforeEach
    fun resetWiremock() {
        wireMockServer.resetAll()
        wireMockServer.stubFor(
            post(urlEqualTo("/auth/oauth/token"))
                .willReturn(okJson("""{"access_token":"test-access-token","token_type":"bearer","expires_in":3600}"""))
        )
    }

    @Test
    @Transactional
    fun `missed appointment evidence upload event creates contact document and alert`() {
        val uploadId = UUID.fromString("1d6b28ff-95fd-4f3c-9a7f-d96d869f4f4a")
        val detailPath = "/event-details/missed-appointment"
        val documentId = "88f0d7b6-c769-47ec-b7c0-7ef3d87c9b14"
        val notes = "Evidence uploaded from probation account"
        val contactId = TestData.AppointmentData.PAST_NOT_ATTENDED.id
        val alertCountBefore = alertRepository.count()

        wireMockServer.stubFor(
            get(urlEqualTo(detailPath))
                .willReturn(
                    okJson(
                        """
                        {
                          "uploadId": "$uploadId",
                          "crn": "${TestData.PersonData.DEFAULT.crn}",
                          "uploadType": "MISSED_APPOINTMENT",
                          "contactId": $contactId,
                          "source": "PROBATION_ACCOUNT",
                          "uploadedAt": "2026-12-07T12:00:00Z",
                          "notes": "$notes",
                          "deliusNotePrefix": "Missed appointment evidence uploaded",
                          "filename": "attendance-evidence.pdf",
                          "documents": ["$documentId"]
                        }
                        """.trimIndent()
                    )
                )
        )

        whenever(documentManagementClient.getMetadata(documentId))
            .thenReturn(
                DocumentManagementMetadata(
                    documentUuid = documentId,
                    documentType = "EVIDENCE",
                    documentFilename = "attendance-evidence.pdf",
                    filename = "attendance-evidence.pdf",
                    fileExtension = "pdf",
                    fileSize = 120L,
                    fileHash = "hash",
                    fileContentHash = "content-hash",
                    mimeType = "application/pdf",
                    metadata = jacksonObjectMapper().readTree("""{"source":"test"}"""),
                    createdTime = LocalDateTime.of(2026, 12, 7, 12, 0),
                    createdByServiceName = "manage-my-community-sentence-and-delius",
                    createdByUserName = "service-user",
                    duplicateOf = null,
                )
            )
        whenever(documentManagementClient.getContent(documentId)).thenReturn("pdf-content".toByteArray())
        whenever(alfrescoUploadClient.upload(any())).thenReturn(AlfrescoDocument("alfresco-document-id"))

        val notification = notification(
            eventType = MISSED_APPOINTMENT_EVENT_TYPE,
            detailPath = detailPath,
            crn = TestData.PersonData.DEFAULT.crn,
            applicationId = uploadId.toString(),
        )

        handler.handle(notification)

        wireMockServer.verify(
            postRequestedFor(urlEqualTo("/auth/oauth/token"))
                .withHeader(
                    "Authorization",
                    equalTo(
                        "Basic " + HttpHeaders.encodeBasicAuth(
                            "manage-my-community-sentence-and-delius",
                            "manage-my-community-sentence-and-delius",
                            null
                        )
                    )
                )
                .withRequestBody(equalTo("grant_type=client_credentials"))
        )
        wireMockServer.verify(
            getRequestedFor(urlEqualTo(detailPath))
                .withHeader("Authorization", equalTo("Bearer test-access-token"))
        )
        verify(telemetryService).notificationReceived(notification)
        verify(telemetryService).trackEvent(
            "MissedAppointmentContactCreated",
            mapOf("crn" to TestData.PersonData.DEFAULT.crn),
            mapOf()
        )

        val savedDocument =
            documentRepository.findByExternalReference(Document.missedAppointmentUrn(uploadId.toString()))
        assertNotNull(savedDocument)
        assertEquals("alfresco-document-id", savedDocument?.alfrescoId)
        assertEquals("attendance-evidence.pdf", savedDocument?.name)
        assertEquals("Y", savedDocument?.status)
        assertEquals("N", savedDocument?.workInProgress)
        assertEquals(contactId, savedDocument?.contact?.id)
        assertEquals(TestData.PersonData.DEFAULT.id, savedDocument?.person?.id)

        val updatedContact = contactRepository.findById(contactId).orElseThrow()
        val lineBreak = System.lineSeparator() + System.lineSeparator()
        assertEquals(
            "Missed appointment evidence uploaded$lineBreak$notes",
            updatedContact.notes
        )
        assertEquals(true, updatedContact.alert)
        assertEquals(alertCountBefore + 1, alertRepository.count())

        verify(documentManagementClient).getMetadata(documentId)
        verify(documentManagementClient).getContent(documentId)
        verify(alfrescoUploadClient).upload(any())
    }

    @Test
    @Transactional
    fun `unsupported event type is ignored`() {
        val notification = notification(
            eventType = "probation.accounts.missed-appointment.ignored",
            detailPath = "/event-details/ignored",
            crn = TestData.PersonData.DEFAULT.crn,
            applicationId = UUID.randomUUID().toString(),
        )

        handler.handle(notification)

        verify(telemetryService).notificationReceived(notification)
        verify(telemetryService, never()).trackEvent(eq("MissedAppointmentContactCreated"), any(), any())
        verifyNoInteractions(documentManagementClient, alfrescoUploadClient)
    }

    @Test
    @Transactional
    fun `missing CRN raises not found and does not upload documents`() {
        val notification = notification(
            eventType = MISSED_APPOINTMENT_EVENT_TYPE,
            detailPath = "/event-details/missing-crn",
            crn = null,
            applicationId = UUID.randomUUID().toString(),
        )

        assertThrows(NotFoundException::class.java) { handler.handle(notification) }

        verify(telemetryService).notificationReceived(notification)
        verify(telemetryService, never()).trackEvent(eq("MissedAppointmentContactCreated"), any(), any())
        verifyNoInteractions(documentManagementClient, alfrescoUploadClient)
    }

    private fun notification(
        eventType: String,
        detailPath: String,
        crn: String?,
        applicationId: String,
    ) = Notification(
        message = HmppsDomainEvent(
            eventType = eventType,
            detailUrl = "http://localhost:${wireMockServer.port()}$detailPath",
            additionalInformation = mapOf("applicationId" to applicationId),
            personReference = PersonReference(
                identifiers = listOfNotNull(
                    crn?.let { PersonIdentifier("CRN", it) }
                )
            )
        ),
        attributes = MessageAttributes(eventType)
    )

    companion object {
        private const val MISSED_APPOINTMENT_EVENT_TYPE = "probation.accounts.missed-appointment.evidence-upload"
    }
}
