package uk.gov.justice.digital.hmpps.messaging

import com.asyncapi.kotlinasyncapi.annotation.channel.Channel
import com.asyncapi.kotlinasyncapi.annotation.channel.Message
import com.asyncapi.kotlinasyncapi.annotation.channel.Publish
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.converter.NotificationConverter
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.Notification
import uk.gov.justice.digital.hmpps.service.AddressService
import uk.gov.justice.digital.hmpps.telemetry.TelemetryMessagingExtensions.notificationReceived
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import java.util.*

@Component
@Channel("core-person-record-and-delius-queue")
class Handler(
    override val converter: NotificationConverter<HmppsDomainEvent>,
    private val addressService: AddressService,
    private val telemetryService: TelemetryService,
    private val notifier: Notifier,
) : NotificationHandler<HmppsDomainEvent> {
    @Publish(
        messages = [
            Message(title = ADDRESS_CREATED),
            Message(title = ADDRESS_UPDATED),
            Message(title = ADDRESS_DELETED)
        ]
    )
    override fun handle(notification: Notification<HmppsDomainEvent>) = with(notification.message) {
        telemetryService.notificationReceived(notification)
        when (notification.eventType) {
            DELIUS_ADDRESS_CREATED ->
                addressService.linkAddress(crn, deliusId)

            ADDRESS_CREATED -> if (notification.isNotSourcedFromDelius)
                addressService.createAddress(crn, cprId)
                    ?.also { notifier.addressCreated(crn, cprId, it) }

            ADDRESS_UPDATED -> if (notification.isNotSourcedFromDelius)
                addressService.updateAddress(crn, cprId)
                    .also { notifier.addressUpdated(crn, cprId, it) }

            ADDRESS_DELETED -> if (notification.isNotSourcedFromDelius)
                addressService.deleteAddress(crn, cprId)
                    ?.also { notifier.addressDeleted(crn, cprId, it) }
        }
    }

    private val HmppsDomainEvent.crn get() = requireNotNull(personReference.findCrn()) { "Missing CRN" }
    private val HmppsDomainEvent.cprId get() = UUID.fromString(requireNotNull(additionalInformation["cprAddressId"]) { "Missing CPR ID" } as String)
    private val HmppsDomainEvent.deliusId
        get() = requireNotNull(additionalInformation["addressId"]?.let {
            (it as? Number)?.toLong() ?: (it as? String)?.toLong()
        }) { "Missing Delius ID" }
    private val Notification<HmppsDomainEvent>.eventSource get() = requireNotNull(attributes["eventSource"]?.value) { "Missing eventSource" }
    private val Notification<HmppsDomainEvent>.isNotSourcedFromDelius get() = eventSource != "delius"

    companion object {
        const val DELIUS_ADDRESS_CREATED = "probation-case.address.created"
        const val ADDRESS_CREATED = "core-person-record.probation.address.created"
        const val ADDRESS_UPDATED = "core-person-record.probation.address.updated"
        const val ADDRESS_DELETED = "core-person-record.probation.address.deleted"
    }
}
