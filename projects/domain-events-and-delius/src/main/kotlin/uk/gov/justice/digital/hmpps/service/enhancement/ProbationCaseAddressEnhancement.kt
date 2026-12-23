package uk.gov.justice.digital.hmpps.service.enhancement

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.Notification

@Component
class ProbationCaseAddressCreatedEnhancement : Enhancement {
    override val eventType = EnhancedEventType.ProbationCaseAddressCreated
    override fun enhance(notification: Notification<HmppsDomainEvent>) =
        notification.copy(message = notification.message.withCorePersonAddressId())
}

@Component
class ProbationCaseAddressUpdatedEnhancement : Enhancement {
    override val eventType = EnhancedEventType.ProbationCaseAddressUpdated
    override fun enhance(notification: Notification<HmppsDomainEvent>) =
        notification.copy(message = notification.message.withCorePersonAddressId())
}

@Component
class ProbationCaseAddressDeletedEnhancement : Enhancement {
    override val eventType = EnhancedEventType.ProbationCaseAddressDeleted
    override fun enhance(notification: Notification<HmppsDomainEvent>) =
        notification.copy(message = notification.message.withCorePersonAddressId())
}

fun HmppsDomainEvent.withCorePersonAddressId() = copy(
    additionalInformation = additionalInformation + ((additionalInformation["externalReference"] as String?)?.let { externalReference ->
        mapOf("corePersonAddressId" to externalReference.removePrefix("urn:uk:gov:hmpps:person:address:"))
    } ?: emptyMap())
)
