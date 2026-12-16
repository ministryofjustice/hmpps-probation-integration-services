package uk.gov.justice.digital.hmpps.messaging

import com.asyncapi.kotlinasyncapi.annotation.Schema
import com.asyncapi.kotlinasyncapi.annotation.channel.Channel
import com.asyncapi.kotlinasyncapi.annotation.channel.Message
import com.asyncapi.kotlinasyncapi.annotation.channel.Subscribe
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.message.*
import uk.gov.justice.digital.hmpps.publisher.NotificationPublisher
import uk.gov.justice.digital.hmpps.repository.PersonRepository

@Service
@Channel("calculate-release-dates-and-delius-queue")
class Notifier(
    private val personRepository: PersonRepository,
    @Qualifier("queuePublisher") private val queuePublisher: NotificationPublisher,
) {
    @Subscribe(messages = [Message(title = BULK_UPDATE_REQUESTED, payload = Schema(HmppsDomainEvent::class))])
    fun requestBulkUpdate() {
        personRepository.findNomisIdsWithActiveCustody().onEach { nomisId ->
            queuePublisher.publish(
                Notification(
                    message = HmppsDomainEvent(
                        eventType = BULK_UPDATE_REQUESTED,
                        description = "Progression model exclusion check requested",
                        personReference = PersonReference(listOf(PersonIdentifier("NOMS", nomisId))),
                    ),
                    attributes = MessageAttributes(BULK_UPDATE_REQUESTED),
                )
            )
        }.also { nomisIds ->
            log.info("Queued {} progression model exclusion checks", nomisIds.size)
        }
    }

    companion object {
        const val BULK_UPDATE_REQUESTED = "calculate-release-dates.internal.bulk-update"
        private val log = LoggerFactory.getLogger(Notifier::class.java)
    }
}
