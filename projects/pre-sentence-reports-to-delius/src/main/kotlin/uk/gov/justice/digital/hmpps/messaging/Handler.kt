package uk.gov.justice.digital.hmpps.messaging

import com.asyncapi.kotlinasyncapi.annotation.Schema
import com.asyncapi.kotlinasyncapi.annotation.channel.Channel
import com.asyncapi.kotlinasyncapi.annotation.channel.Message
import com.asyncapi.kotlinasyncapi.annotation.channel.Publish
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.converter.NotificationConverter
import uk.gov.justice.digital.hmpps.detail.DomainEventDetailService
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.Notification
import uk.gov.justice.digital.hmpps.service.DocumentService
import uk.gov.justice.digital.hmpps.telemetry.TelemetryMessagingExtensions.notificationReceived
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService

@Component
@Channel("pre-sentence-reports-to-delius-queue")
class Handler(
    private val telemetryService: TelemetryService,
    override val converter: NotificationConverter<HmppsDomainEvent>,
    private val detailService: DomainEventDetailService,
    private val documentService: DocumentService,
) : NotificationHandler<HmppsDomainEvent> {
    @Publish(
        messages = [
            Message(name = PRE_SENTENCE_REPORT_CREATED, payload = Schema(HmppsDomainEvent::class)),
            Message(name = PRE_SENTENCE_REPORT_COMPLETED, payload = Schema(HmppsDomainEvent::class)),
            Message(name = PRE_SENTENCE_REPORT_LOCKED, payload = Schema(HmppsDomainEvent::class))
        ]
    )
    override fun handle(notification: Notification<HmppsDomainEvent>) {
        telemetryService.notificationReceived(notification)
        val file by lazy { detailService.getDetail<ByteArray>(notification.message) }
        when (notification.eventType) {
            PRE_SENTENCE_REPORT_CREATED -> {
                documentService.uploadDocument(notification.message, file, "Y", "N", false)
                telemetryService.trackEvent("DocumentUploaded", notification.message.telemetry())
            }

            PRE_SENTENCE_REPORT_COMPLETED -> {
                documentService.uploadDocument(notification.message, file, "N", "N", false)
                telemetryService.trackEvent("DocumentMarkedAsCompleted", notification.message.telemetry())
            }

            PRE_SENTENCE_REPORT_LOCKED -> {
                documentService.uploadDocument(notification.message, file, "Y", "N", true)
                telemetryService.trackEvent("DocumentLocked", notification.message.telemetry())
            }

            else -> {
                telemetryService.trackEvent("UnknownEventType", notification.message.telemetry())
            }
        }
    }

    companion object {
        const val PRE_SENTENCE_REPORT_CREATED = "pre-sentence.report.created"
        const val PRE_SENTENCE_REPORT_COMPLETED = "pre-sentence.report.completed"
        const val PRE_SENTENCE_REPORT_LOCKED = "pre-sentence.report.locked"
    }
}

val HmppsDomainEvent.psrId
    get() = checkNotNull(additionalInformation["psrId"]).toString()
val HmppsDomainEvent.username
    get() = checkNotNull(additionalInformation["username"]).toString()

fun HmppsDomainEvent.telemetry() = mapOf(
    "crn" to personReference.findCrn(),
    "psrId" to psrId,
    "username" to username,
)
