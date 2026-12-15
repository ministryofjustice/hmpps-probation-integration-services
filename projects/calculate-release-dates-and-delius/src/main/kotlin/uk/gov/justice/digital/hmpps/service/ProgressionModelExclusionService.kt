package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.client.CalculateReleaseDatesClient
import uk.gov.justice.digital.hmpps.entity.registration.RegisterType.Companion.PROGRESSION_MODEL_EXCLUDED
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import java.time.ZonedDateTime

@Service
class ProgressionModelExclusionService(
    private val calculateReleaseDatesClient: CalculateReleaseDatesClient,
    private val registrationService: RegistrationService,
    private val telemetryService: TelemetryService,
) {
    fun checkAndApplyExclusion(nomisId: String, occurredAt: ZonedDateTime) {
        val (containsOffenceExcludedFromProgressionModel) =
            calculateReleaseDatesClient.hasOffencesExcludedFromProgressionModel(nomisId)
        if (containsOffenceExcludedFromProgressionModel) {
            val result = registrationService.addRegistration(nomisId, PROGRESSION_MODEL_EXCLUDED, occurredAt)
            telemetryService.trackEvent(
                "ProgressionModelExclusion" + result.name,
                mapOf("nomisId" to nomisId, "occurredAt" to occurredAt.toString())
            )
        } else if (registrationService.hasRegistration(nomisId, PROGRESSION_MODEL_EXCLUDED)) {
            telemetryService.trackEvent(
                "ProgressionModelExclusionMismatch",
                mapOf("nomisId" to nomisId, "occurredAt" to occurredAt.toString())
            )
        }
    }
}
