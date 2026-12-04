package uk.gov.justice.digital.hmpps.client

import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.service.annotation.GetExchange

interface CalculateReleaseDatesClient {
    @GetExchange("/has-offences-excluded-from-progression-model/{prisonerId}")
    fun hasOffencesExcludedFromProgressionModel(@PathVariable prisonerId: String): ProgressionModelExclusion
}

data class ProgressionModelExclusion(
    val containsOffenceExcludedFromProgressionModel: Boolean,
)
