package uk.gov.justice.digital.hmpps.messaging

import com.asyncapi.kotlinasyncapi.annotation.Schema
import com.asyncapi.kotlinasyncapi.annotation.channel.Channel
import com.asyncapi.kotlinasyncapi.annotation.channel.Message
import com.asyncapi.kotlinasyncapi.annotation.channel.Publish
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.converter.NotificationConverter
import uk.gov.justice.digital.hmpps.detail.DomainEventDetailService
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.Notification
import uk.gov.justice.digital.hmpps.model.MissedAppointmentMessageDetail
import uk.gov.justice.digital.hmpps.service.DocumentService
import uk.gov.justice.digital.hmpps.telemetry.TelemetryMessagingExtensions.notificationReceived
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService

@Component
@Channel("manage-my-community-sentence-and-delius-queue")
class Handler(
    override val converter: NotificationConverter<HmppsDomainEvent>,
    private val detailService: DomainEventDetailService,
    private val telemetryService: TelemetryService,
    private val documentService: DocumentService,
) : NotificationHandler<HmppsDomainEvent> {
    @Publish(
        messages = [
            Message(
                name = "probation.accounts.missed-appointment.evidence-upload",
                payload = Schema(HmppsDomainEvent::class)
            ),
        ]
    )
    override fun handle(notification: Notification<HmppsDomainEvent>) {
        telemetryService.notificationReceived(notification)
        when (notification.eventType) {
            "probation.accounts.missed-appointment.evidence-upload" -> {
                notification.message.personReference.findCrn().orNotFoundBy("id", notification.id)
                val details = detailService.getDetail<MissedAppointmentMessageDetail>(notification.message)
                documentService.uploadDocument(details)
                telemetryService.trackEvent("MissedAppointmentContactCreated", notification.message.telemetry())
            }
        }
    }
}

val HmppsDomainEvent.id get() = additionalInformation["applicationId"] as? String

fun HmppsDomainEvent.telemetry() = mapOf(
    "crn" to personReference.findCrn(),
)