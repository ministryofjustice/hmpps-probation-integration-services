package uk.gov.justice.digital.hmpps.messaging

import com.asyncapi.kotlinasyncapi.annotation.Schema
import com.asyncapi.kotlinasyncapi.annotation.channel.Channel
import com.asyncapi.kotlinasyncapi.annotation.channel.Message
import com.asyncapi.kotlinasyncapi.annotation.channel.Publish
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.converter.NotificationConverter
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.Notification
import uk.gov.justice.digital.hmpps.messaging.Notifier.Companion.BULK_UPDATE_REQUESTED
import uk.gov.justice.digital.hmpps.service.ProgressionModelExclusionService
import uk.gov.justice.digital.hmpps.telemetry.TelemetryMessagingExtensions.notificationReceived
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService

@Component
@Channel("calculate-release-dates-and-delius-queue")
class Handler(
    override val converter: NotificationConverter<HmppsDomainEvent>,
    private val telemetryService: TelemetryService,
    private val progressionModelExclusionService: ProgressionModelExclusionService,
) : NotificationHandler<HmppsDomainEvent> {
    @Publish(
        messages = [
            Message(title = RELEASE_DATES_CHANGED, payload = Schema(HmppsDomainEvent::class)),
            Message(title = BULK_UPDATE_REQUESTED, payload = Schema(HmppsDomainEvent::class)),
        ]
    )
    override fun handle(notification: Notification<HmppsDomainEvent>) {
        telemetryService.notificationReceived(notification)
        val event = notification.message

        when (event.eventType) {
            RELEASE_DATES_CHANGED, BULK_UPDATE_REQUESTED -> progressionModelExclusionService.checkAndApplyExclusion(
                event
            )

            else -> error("Unexpected event type ${event.eventType}")
        }
    }

    companion object {
        const val RELEASE_DATES_CHANGED = "calculate-release-dates.prisoner.changed"
        val HmppsDomainEvent.nomisId: String get() = requireNotNull(personReference.findNomsNumber()) { "Missing NOMIS ID" }
    }
}
