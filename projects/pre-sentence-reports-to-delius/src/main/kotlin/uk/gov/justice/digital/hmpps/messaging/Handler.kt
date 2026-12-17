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
            Message(name = PRE_SENTENCE_REPORT_REOPENED, payload = Schema(HmppsDomainEvent::class)),
        ]
    )
    override fun handle(notification: Notification<HmppsDomainEvent>) {
        telemetryService.notificationReceived(notification)
        val file by lazy { detailService.getDetail<ByteArray>(notification.message) }
        when (notification.eventType) {
            PRE_SENTENCE_REPORT_CREATED -> {
                documentService.uploadDocument(notification.message, file, "Y", "N", null)
                telemetryService.trackEvent("DocumentUploaded", notification.message.telemetry())
            }

            PRE_SENTENCE_REPORT_COMPLETED -> {
                documentService.uploadDocument(notification.message, file, "N", "N", EXTERNAL_STATUS_COMPLETED)
                telemetryService.trackEvent("DocumentMarkedAsCompleted", notification.message.telemetry())
            }

            PRE_SENTENCE_REPORT_REOPENED -> {
                documentService.uploadDocument(notification.message, file, "N", "Y", EXTERNAL_STATUS_IN_PROGRESS)
                telemetryService.trackEvent("DocumentReopened", notification.message.telemetry())
            }

            else -> {
                telemetryService.trackEvent("UnknownEventType", notification.message.telemetry())
            }
        }
    }

    companion object {
        const val PRE_SENTENCE_REPORT_CREATED = "pre-sentence.report.created"
        const val PRE_SENTENCE_REPORT_COMPLETED = "pre-sentence.report.completed"
        const val PRE_SENTENCE_REPORT_REOPENED = "pre-sentence.report.reopened"
        const val EXTERNAL_STATUS_COMPLETED = "COMPLETED"
        const val EXTERNAL_STATUS_IN_PROGRESS = "IN_PROGRESS"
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
