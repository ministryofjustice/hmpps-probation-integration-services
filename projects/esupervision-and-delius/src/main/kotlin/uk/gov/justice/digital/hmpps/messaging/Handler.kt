package uk.gov.justice.digital.hmpps.messaging

import com.asyncapi.kotlinasyncapi.annotation.channel.Channel
import com.asyncapi.kotlinasyncapi.annotation.channel.Message
import com.asyncapi.kotlinasyncapi.annotation.channel.Publish
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.converter.NotificationConverter
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.ACCREDITED_PROGRAMME
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.DECEASED
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.DEVICE_RESTRICTION
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.EARLY_ENGAGEMENT
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.FINAL_THIRD
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.INELIGIBLE_TIER
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.IN_RESET
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.MANUAL_STOP
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.NO_ACTIVE_EVENTS
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.NO_PRACTITIONER_ALLOCATED
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.NO_SUPERVISION_PACKAGE
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.RECALLED
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.SETUP_REMOVED
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.TIER_MISSING
import uk.gov.justice.digital.hmpps.entity.ContactOutcome.Companion.YOUTH_SENTENCE
import uk.gov.justice.digital.hmpps.exception.IgnorableMessageException
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.Notification
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.CHECK_IN_CANCELLED
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.CHECK_IN_EXPIRED
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.CHECK_IN_LINK_DELIVERED
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.CHECK_IN_LINK_NOT_DELIVERED
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.CHECK_IN_RECEIVED
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.CHECK_IN_REVIEWED
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.CHECK_IN_SCHEDULED
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.CHECK_IN_UPDATED
import uk.gov.justice.digital.hmpps.service.CheckInService
import uk.gov.justice.digital.hmpps.telemetry.TelemetryMessagingExtensions.notificationReceived
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService

@Component
@Channel("esupervision-and-delius-queue")
class Handler(
    override val converter: NotificationConverter<HmppsDomainEvent>,
    val checkInService: CheckInService,
    val telemetryService: TelemetryService,
) : NotificationHandler<HmppsDomainEvent> {
    @Publish(
        messages = [
            Message(title = CHECK_IN_RECEIVED),
            Message(title = CHECK_IN_EXPIRED),
            Message(title = CHECK_IN_REVIEWED),
            Message(title = CHECK_IN_UPDATED),
            Message(title = CHECK_IN_SCHEDULED),
            Message(title = CHECK_IN_CANCELLED),
            Message(title = CHECK_IN_LINK_DELIVERED),
            Message(title = CHECK_IN_LINK_NOT_DELIVERED),
            Message(title = SETUP_COMPLETED),
            Message(title = SETUP_REMOVED),
        ]
    )
    override fun handle(notification: Notification<HmppsDomainEvent>) {
        telemetryService.notificationReceived(notification)
        try {
            when (notification.eventType) {
                CHECK_IN_RECEIVED, CHECK_IN_EXPIRED -> {
                    checkInService.receiveCheckIn(notification.message)
                    telemetryService.trackEvent("CheckInEventReceived", notification.telemetry())
                }

                CHECK_IN_REVIEWED, CHECK_IN_UPDATED -> {
                    checkInService.updateCheckIn(notification.message)
                    telemetryService.trackEvent("CheckInEventUpdated", notification.telemetry())
                }

                CHECK_IN_SCHEDULED -> {
                    checkInService.checkInScheduled(notification.message)
                    telemetryService.trackEvent("CheckInScheduled", notification.telemetry())
                }

                CHECK_IN_CANCELLED -> {
                    checkInService.checkInUpdateNotes(notification.message)
                    telemetryService.trackEvent("CheckInCancelled", notification.telemetry())
                }

                CHECK_IN_LINK_DELIVERED -> {
                    checkInService.checkInUpdateNotes(notification.message)
                    telemetryService.trackEvent("CheckInLinkDelivered", notification.telemetry())
                }

                CHECK_IN_LINK_NOT_DELIVERED -> {
                    checkInService.checkInUpdateNotes(notification.message)
                    telemetryService.trackEvent("CheckInLinkNotDelivered", notification.telemetry())
                }

                SETUP_COMPLETED -> {
                    checkInService.completeSetup(notification.message)
                    telemetryService.trackEvent("CheckInSetupCompleted", notification.telemetry())
                }

                SETUP_REMOVED -> {
                    checkInService.removeSetup(notification.message)
                    telemetryService.trackEvent("CheckInSetupRemoved", notification.telemetry())
                }

                else -> throw IllegalArgumentException("Unexpected event type: ${notification.eventType}")
            }
        } catch (e: IgnorableMessageException) {
            telemetryService.trackEvent(
                "CheckInEventIgnored",
                mapOf("reason" to e.message) + e.additionalProperties + notification.telemetry()
            )
        }
    }

    companion object {
        const val CHECK_IN_RECEIVED = "esupervision.check-in.received"
        const val CHECK_IN_EXPIRED = "esupervision.check-in.expired"
        const val CHECK_IN_REVIEWED = "esupervision.check-in.reviewed"
        const val CHECK_IN_UPDATED = "esupervision.check-in.updated"
        const val CHECK_IN_SCHEDULED = "esupervision.check-in.scheduled"
        const val CHECK_IN_LINK_DELIVERED = "esupervision.check-in.link.delivered"
        const val CHECK_IN_LINK_NOT_DELIVERED = "esupervision.check-in.link.not_delivered"
        const val CHECK_IN_CANCELLED = "esupervision.check-in.cancelled"
        const val SETUP_COMPLETED = "esupervision.setup.completed"
        const val SETUP_REMOVED = "esupervision.setup.removed"
    }
}

fun Notification<HmppsDomainEvent>.telemetry() = mapOf(
    "eventType" to eventType,
    "crn" to message.crn,
    "eventNumber" to message.eventNumber,
    "checkInUrl" to message.checkInUrl,
    "setupId" to message.setupId,
)

fun HmppsDomainEvent.description() = when (eventType) {
    CHECK_IN_SCHEDULED -> "Online check in scheduled"
    CHECK_IN_LINK_DELIVERED -> "Online check in link sent"
    CHECK_IN_LINK_NOT_DELIVERED -> "Online check in link not sent"
    CHECK_IN_CANCELLED -> "Online check in cancelled"
    CHECK_IN_RECEIVED -> "Online check in completed"
    CHECK_IN_EXPIRED -> "Online check in missed"
    CHECK_IN_REVIEWED -> "Online check in reviewed"
    CHECK_IN_UPDATED -> "Online check in scheduled"
    else -> throw IllegalArgumentException("Unexpected event type: $eventType")
}

val HmppsDomainEvent.crn get() = requireNotNull(personReference.findCrn())
val HmppsDomainEvent.checkInUrl get() = additionalInformation["checkInUrl"]?.toString()
val HmppsDomainEvent.eventNumber get() = additionalInformation["eventNumber"]?.toString()
val HmppsDomainEvent.setupId get() = additionalInformation["setupId"]?.toString()
val HmppsDomainEvent.outcomeCode
    get() = requireNotNull(additionalInformation["outcomeCode"]).toString().also {
        require(
            it in listOf(
                SETUP_REMOVED,
                MANUAL_STOP,
                NO_ACTIVE_EVENTS,
                IN_RESET,
                NO_SUPERVISION_PACKAGE,
                RECALLED,
                TIER_MISSING,
                INELIGIBLE_TIER,
                FINAL_THIRD,
                NO_PRACTITIONER_ALLOCATED,
                DEVICE_RESTRICTION,
                YOUTH_SENTENCE,
                EARLY_ENGAGEMENT,
                ACCREDITED_PROGRAMME,
                DECEASED,
            )
        ) { "Unexpected outcome code: $it" }
    }
