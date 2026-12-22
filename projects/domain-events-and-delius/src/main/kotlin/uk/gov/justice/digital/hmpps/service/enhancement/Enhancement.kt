package uk.gov.justice.digital.hmpps.service.enhancement

import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.Notification

interface Enhancement {
    val eventType: EnhancedEventType
    fun enhance(notification: Notification<HmppsDomainEvent>): Notification<HmppsDomainEvent>
}

sealed interface EnhancedEventType {
    val value: String

    data object ProbationCaseEngagementCreated : EnhancedEventType {
        override val value = "probation-case.engagement.created"
    }

    data object ProbationCaseAddressCreated : EnhancedEventType {
        override val value = "probation-case.address.created"
    }

    data object ProbationCaseAddressUpdated : EnhancedEventType {
        override val value = "probation-case.address.updated"
    }

    data object ProbationCaseAddressDeleted : EnhancedEventType {
        override val value = "probation-case.address.deleted"
    }

    private data class NoEnhancement(override val value: String) : EnhancedEventType

    companion object {
        private val types = listOf(
            ProbationCaseEngagementCreated,
            ProbationCaseAddressCreated,
            ProbationCaseAddressUpdated,
            ProbationCaseAddressDeleted,
        ).associateBy { it.value }

        fun of(value: String): EnhancedEventType = types[value] ?: NoEnhancement(value)
    }
}
