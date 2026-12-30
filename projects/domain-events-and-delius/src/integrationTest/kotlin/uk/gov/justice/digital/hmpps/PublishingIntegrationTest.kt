package uk.gov.justice.digital.hmpps

import com.github.tomakehurst.wiremock.WireMockServer
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import uk.gov.justice.digital.hmpps.data.generator.DomainEventGenerator
import uk.gov.justice.digital.hmpps.integrations.delius.DomainEventRepository
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.MessageAttributes
import uk.gov.justice.digital.hmpps.messaging.HmppsChannelManager
import uk.gov.justice.digital.hmpps.service.enhancement.EnhancedEventType
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.objectMapper

@SpringBootTest
internal class PublishingIntegrationTest @Autowired constructor(
    @Value($$"${messaging.producer.topic}")
    private val topicName: String,
    private val hmppsChannelManager: HmppsChannelManager,
    private val domainEventRepository: DomainEventRepository,
    private val wireMockServer: WireMockServer
) {
    @MockitoBean
    lateinit var telemetryService: TelemetryService

    @Test
    fun `messages are published successfully`() {
        domainEventRepository.saveAll(
            listOf(
                DomainEventGenerator.generate("manual-ogrs"),
                DomainEventGenerator.generate("registration-added"),
                DomainEventGenerator.generate(EnhancedEventType.ProbationCaseEngagementCreated.value)
            )
        )

        val topic = hmppsChannelManager.getChannel(topicName)
        val messages = topic.pollFor(3)

        val messageTypes = messages.mapNotNull { it.eventType }
        assertThat(
            messageTypes,
            equalTo(
                listOf(
                    "probation-case.risk-scores.ogrs.manual-calculation",
                    "probation-case.registration.added",
                    "probation-case.engagement.created"
                )
            )
        )

        val engagementCreated =
            messages.first { it.eventType == EnhancedEventType.ProbationCaseEngagementCreated.value }.message as HmppsDomainEvent
        assertThat(
            engagementCreated.detailUrl,
            equalTo("http://localhost:${wireMockServer.port()}/probation-case.engagement.created/X789654")
        )

        verify(telemetryService, times(3)).trackEvent(eq("DomainEventPublished"), any(), any())
        assertEquals(0, domainEventRepository.count())
    }

    @ParameterizedTest
    @CsvSource("created, true", "updated, true", "deleted, true", "created, false")
    fun `address events include the CPR address ID when linked`(operation: String, linked: Boolean) {
        val eventType = "probation-case.address.$operation"
        val cprId = "00000000-0000-0000-0000-000000000001"
        val additionalInformation: Map<String, Any?> = if (linked) {
            mapOf("deliusAddressId" to 123, "externalReference" to "urn:uk:gov:hmpps:person:address:$cprId")
        } else {
            mapOf("deliusAddressId" to 123)
        }
        domainEventRepository.save(
            DomainEventGenerator.generate(
                messageBody = objectMapper.writeValueAsString(
                    HmppsDomainEvent(eventType = eventType, additionalInformation = additionalInformation)
                ),
                messageAttributes = objectMapper.writeValueAsString(MessageAttributes(eventType)),
            )
        )

        val topic = hmppsChannelManager.getChannel(topicName)
        val notification = topic.pollFor(1).single()
        topic.done(notification.id)
        val expected = if (linked) additionalInformation + ("corePersonAddressId" to cprId) else additionalInformation
        assertThat(notification.eventType, equalTo(eventType))
        assertThat((notification.message as HmppsDomainEvent).additionalInformation, equalTo(expected))
    }
}
