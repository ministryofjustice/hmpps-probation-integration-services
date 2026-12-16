package uk.gov.justice.digital.hmpps.client

import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.service.annotation.GetExchange
import java.time.LocalDate

interface CalculateReleaseDatesClient {
    @GetExchange("/operative-sentence-envelope/{prisonerId}")
    fun getEnvelope(@PathVariable prisonerId: String): OperativeSentenceEnvelope
}

data class OperativeSentenceEnvelope(
    val bookingId: Long,
    val sentenceEnvelopeLengthInDays: Long,
    val earliestSentenceStartDate: LocalDate,
    val isPostRecallSentenceEnvelope: Boolean?,
    val containsAnSDSPlusSentence: Boolean?,
    val containsOffenceExcludedFromProgressionModel: Boolean?,
)