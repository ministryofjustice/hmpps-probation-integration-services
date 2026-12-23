package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.client.CalculateReleaseDatesClient
import uk.gov.justice.digital.hmpps.client.RestClientUtils.nullIfNotFound
import uk.gov.justice.digital.hmpps.entity.registration.RegisterType.Companion.PROGRESSION_MODEL_EXCLUDED
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.messaging.Handler.Companion.nomisId
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService

@Service
class ProgressionModelExclusionService(
    private val calculateReleaseDatesClient: CalculateReleaseDatesClient,
    private val registrationService: RegistrationService,
    private val telemetryService: TelemetryService,
) {
    fun checkAndApplyExclusion(event: HmppsDomainEvent) {
        (val nomisId, val occurredAt) = event
        val envelope = nullIfNotFound { calculateReleaseDatesClient.getEnvelope(nomisId) } ?: run {
            event.track("ProgressionModelExclusionEnvelopeNotFound")
            return
        }
        envelope.containsOffenceExcludedFromProgressionModel?.let { excluded ->
            if (excluded) {
                val result = registrationService.addRegistration(nomisId, PROGRESSION_MODEL_EXCLUDED, occurredAt)
                event.track("ProgressionModelExclusion${result.name}")
            } else if (registrationService.hasRegistration(nomisId, PROGRESSION_MODEL_EXCLUDED)) {
                event.track("ProgressionModelExclusionMismatch")
            }
        } ?: event.track("ProgressionModelExclusionUnknown")
    }

    fun HmppsDomainEvent.track(eventName: String) = telemetryService.trackEvent(
        eventName, mapOf("nomisId" to nomisId, "occurredAt" to occurredAt.toString())
    )
}
