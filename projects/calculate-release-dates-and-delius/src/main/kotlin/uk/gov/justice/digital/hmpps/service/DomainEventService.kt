package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import tools.jackson.databind.ObjectMapper
import uk.gov.justice.digital.hmpps.entity.DomainEvent
import uk.gov.justice.digital.hmpps.entity.registration.Deregistration
import uk.gov.justice.digital.hmpps.entity.registration.Registration
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.MessageAttributes
import uk.gov.justice.digital.hmpps.message.PersonIdentifier
import uk.gov.justice.digital.hmpps.message.PersonReference
import uk.gov.justice.digital.hmpps.repository.DomainEventRepository
import uk.gov.justice.digital.hmpps.repository.ReferenceDataRepository
import java.time.ZonedDateTime

@Service
class DomainEventService(
    private val objectMapper: ObjectMapper,
    private val referenceDataRepository: ReferenceDataRepository,
    private val domainEventRepository: DomainEventRepository,
) {
    fun publishRegistrationAdded(registration: Registration, occurredAt: ZonedDateTime) = publish(
        HmppsDomainEvent(
            eventType = "probation-case.registration.added",
            description = "A new registration has been added to the probation case",
            occurredAt = occurredAt,
            personReference = PersonReference(listOf(PersonIdentifier("CRN", registration.person.crn))),
            additionalInformation = mapOf(
                "registrationId" to registration.id,
                "registerTypeCode" to registration.type.code,
                "registerTypeDescription" to registration.type.description,
                "registrationDate" to registration.date,
                "createdDateAndTime" to registration.createdDatetime,
            ),
        )
    )

    fun publishDeregistration(deregistration: Deregistration, occurredAt: ZonedDateTime) = publish(
        HmppsDomainEvent(
            eventType = "probation-case.registration.deregistered",
            description = "A registration no longer applies to the probation case",
            occurredAt = occurredAt,
            personReference = PersonReference(listOf(PersonIdentifier("CRN", deregistration.registration.person.crn))),
            additionalInformation = mapOf(
                "deregistrationId" to deregistration.id,
                "deregistrationDate" to deregistration.date,
                "registerTypeCode" to deregistration.registration.type.code,
                "registerTypeDescription" to deregistration.registration.type.description,
                "createdDateAndTime" to deregistration.createdDatetime,
            ),
        )
    )

    private fun publish(event: HmppsDomainEvent) = domainEventRepository.save(
        DomainEvent(
            type = referenceDataRepository.getByCode(event.eventType, "DOMAIN EVENT TYPE"),
            messageBody = objectMapper.writeValueAsString(event),
            messageAttributes = objectMapper.writeValueAsString(MessageAttributes(event.eventType)),
        )
    )
}
