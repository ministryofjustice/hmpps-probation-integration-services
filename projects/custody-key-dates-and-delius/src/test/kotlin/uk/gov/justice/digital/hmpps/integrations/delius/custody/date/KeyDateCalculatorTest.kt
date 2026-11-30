package uk.gov.justice.digital.hmpps.integrations.delius.custody.date

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator.KEY_DATE_TYPES
import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator.generateKeyDateType
import uk.gov.justice.digital.hmpps.data.generator.SentenceGenerator.generateCustodialSentence
import uk.gov.justice.digital.hmpps.data.generator.SentenceGenerator.generateDisposal
import uk.gov.justice.digital.hmpps.data.generator.SentenceGenerator.generateDisposalType
import uk.gov.justice.digital.hmpps.data.generator.SentenceGenerator.generateEvent
import uk.gov.justice.digital.hmpps.integrations.crds.OperativeSentenceEnvelope
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.CustodyDateType.AUTOMATIC_CONDITIONAL_RELEASE_DATE
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.CustodyDateType.SENTENCE_EXPIRY_DATE
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.KeyDateCalculator.electronicMonitoringEndDate
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.KeyDateCalculator.finalThirdDate
import uk.gov.justice.digital.hmpps.integrations.delius.custody.date.KeyDateCalculator.suspensionDateIfReset
import uk.gov.justice.digital.hmpps.integrations.delius.person.Person
import uk.gov.justice.digital.hmpps.integrations.delius.person.registration.RegisterType
import uk.gov.justice.digital.hmpps.integrations.delius.person.registration.Registration
import uk.gov.justice.digital.hmpps.integrations.prison.SentenceDetail
import java.time.LocalDate

internal class KeyDateCalculatorTest {

    @ParameterizedTest
    @MethodSource("suspensionDateCases")
    fun `check two-thirds point`(
        conditionalReleaseDate: LocalDate?, sentenceExpiryDate: LocalDate?, expected: LocalDate?
    ) {
        val custody = generateCustodialSentence(
            disposal = generateDisposal(generateEvent()), bookingRef = "ABC"
        )
        val result = SentenceDetail(
            conditionalReleaseDate = conditionalReleaseDate, sentenceExpiryDate = sentenceExpiryDate
        ).suspensionDateIfReset(custody)
        assertThat(result, equalTo(expected))
    }

    @Test
    fun `suspension date falls back to existing SED when sentence expiry date is missing`() {
        val custody = generateCustodialSentence(
            disposal = generateDisposal(generateEvent(firstReleaseDate = LocalDate.of(2025, 1, 1))),
            bookingRef = "ABC"
        )
        custody.keyDates += KeyDate(custody, generateKeyDateType("SED"), LocalDate.of(2025, 1, 4))

        assertThat(SentenceDetail().suspensionDateIfReset(custody), equalTo(LocalDate.of(2025, 1, 3)))
        assertThat(
            SentenceDetail(sentenceExpiryDate = LocalDate.of(2025, 1, 7)).suspensionDateIfReset(custody),
            equalTo(LocalDate.of(2025, 1, 5))
        )
    }

    @ParameterizedTest
    @MethodSource("emedCases")
    fun `calculate em end date from CRD plus rounded down percentage of CRDS sentence length`(
        conditionalReleaseDate: LocalDate?, sentenceLength: Long, sdsPlus: Boolean, expected: LocalDate?
    ) {
        val result = SentenceDetail(
            conditionalReleaseDate = conditionalReleaseDate,
            sentenceExpiryDate = LocalDate.of(2026, 1, 1)
        ).electronicMonitoringEndDate(
            OperativeSentenceEnvelope(
                bookingId = 1L,
                containsAnSDSPlusSentence = sdsPlus,
                sentenceEnvelopeLengthInDays = sentenceLength
            )
        )
        assertThat(result, equalTo(expected))
    }

    @Test
    fun `em end date falls back to regular SDS calculation when sds plus flag is null`() {
        val result = SentenceDetail(
            conditionalReleaseDate = LocalDate.of(2025, 1, 1),
            sentenceExpiryDate = LocalDate.of(2026, 1, 1)
        ).electronicMonitoringEndDate(
            OperativeSentenceEnvelope(
                bookingId = 1L,
                containsAnSDSPlusSentence = null,
                sentenceEnvelopeLengthInDays = 50L
            )
        )
        assertThat(result, equalTo(LocalDate.of(2025, 1, 4)))
    }

    @Test
    fun `CRDS key dates are not calculated without a sentence envelope`() {
        val sentenceDetail = SentenceDetail(
            conditionalReleaseDate = LocalDate.of(2025, 1, 1),
            sentenceExpiryDate = LocalDate.of(2026, 1, 1)
        )

        assertThat(sentenceDetail.electronicMonitoringEndDate(null), equalTo(null))
        assertThat(sentenceDetail.finalThirdDate(null), equalTo(null))
    }

    @ParameterizedTest
    @MethodSource("finalThirdCases")
    fun `calculate final third date`(sentenceExpiryDate: LocalDate?, sentenceLength: Long, expected: LocalDate?) {
        val result = SentenceDetail(sentenceExpiryDate = sentenceExpiryDate).finalThirdDate(
            OperativeSentenceEnvelope(
                bookingId = 1L,
                containsAnSDSPlusSentence = false,
                sentenceEnvelopeLengthInDays = sentenceLength
            )
        )
        assertThat(result, equalTo(expected))
    }

    @ParameterizedTest
    @MethodSource("deliusEmedCases")
    fun `calculate em end date from CRD plus percentage of Delius sentence length`(
        sentenceExpiryDate: LocalDate?,
        conditionalReleaseDate: LocalDate?,
        sentenceLengthInDays: Long?,
        sdsPlus: Boolean?,
        expected: LocalDate?
    ) {
        val result = generateCustodialSentence(
            disposal = generateDisposal(
                generateEvent(),
                sdsPlus = sdsPlus,
                lengthInDays = sentenceLengthInDays
            ),
            bookingRef = "ABC"
        ).also {
            sentenceExpiryDate?.let { date ->
                it.keyDates += KeyDate(it, KEY_DATE_TYPES[SENTENCE_EXPIRY_DATE.code]!!, date)
            }
            conditionalReleaseDate?.let { date ->
                it.keyDates += KeyDate(it, KEY_DATE_TYPES[AUTOMATIC_CONDITIONAL_RELEASE_DATE.code]!!, date)
            }
        }.electronicMonitoringEndDate()
        assertThat(result, equalTo(expected))
    }

    @Test
    fun `em end date is not calculated for a person with a progression model exclusion`() {
        val registrations = mutableListOf<Registration>()
        val person = Person(id(), "T000001", "T0001AA", progressionModelExclusionRegistrations = registrations)
        val custody = generateCustodialSentence(
            disposal = generateDisposal(generateEvent(person), sdsPlus = false, lengthInDays = 50),
            bookingRef = "ABC"
        )
        custody.keyDates += KeyDate(custody, KEY_DATE_TYPES[SENTENCE_EXPIRY_DATE.code]!!, LocalDate.of(2028, 1, 1))
        custody.keyDates += KeyDate(
            custody, KEY_DATE_TYPES[AUTOMATIC_CONDITIONAL_RELEASE_DATE.code]!!, LocalDate.of(2027, 1, 1)
        )

        assertThat(custody.electronicMonitoringEndDate(), equalTo(LocalDate.of(2027, 1, 4)))

        registrations += Registration(id(), person, RegisterType(id(), "PMEX"))
        assertThat(custody.electronicMonitoringEndDate(), equalTo(null))
    }

    @Test
    fun `em end date is not calculated when CRD is before 1 October 2026`() {
        val custody = generateCustodialSentence(
            disposal = generateDisposal(generateEvent(), sdsPlus = false, lengthInDays = 30),
            bookingRef = "ABC"
        )
        custody.keyDates += KeyDate(
            custody, KEY_DATE_TYPES[AUTOMATIC_CONDITIONAL_RELEASE_DATE.code]!!, LocalDate.of(2026, 9, 30)
        )
        custody.keyDates += KeyDate(
            custody, KEY_DATE_TYPES[SENTENCE_EXPIRY_DATE.code]!!, LocalDate.of(2026, 12, 18)
        )

        assertThat(custody.electronicMonitoringEndDate(), equalTo(null))
    }

    @Test
    fun `EMED is calculated when CRD is on the cut off date`() {
        val custody = generateCustodialSentence(
            disposal = generateDisposal(generateEvent(), sdsPlus = false, lengthInDays = 30),
            bookingRef = "ABC"
        )
        custody.keyDates += KeyDate(
            custody, KEY_DATE_TYPES[AUTOMATIC_CONDITIONAL_RELEASE_DATE.code]!!, LocalDate.of(2026, 10, 1)
        )
        custody.keyDates += KeyDate(
            custody, KEY_DATE_TYPES[SENTENCE_EXPIRY_DATE.code]!!, LocalDate.of(2026, 10, 18)
        )

        assertThat(custody.electronicMonitoringEndDate(), equalTo(LocalDate.of(2026, 10, 3)))
    }

    @Test
    fun `em end date is not calculated for a non SC L1 case`() {
        val custody = generateCustodialSentence(
            disposal = generateDisposal(
                generateEvent(),
                type = generateDisposalType(requiredInformation = "LL", sentenceType = "NP"),
                lengthInDays = 365
            ),
            bookingRef = "ABC"
        )
        custody.keyDates += KeyDate(
            custody, KEY_DATE_TYPES[AUTOMATIC_CONDITIONAL_RELEASE_DATE.code]!!, LocalDate.of(2027, 1, 1)
        )

        assertThat(custody.electronicMonitoringEndDate(), equalTo(null))
    }

    @ParameterizedTest
    @MethodSource("deliusFinalThirdCases")
    fun `calculate final third date from delius`(
        sentenceEndDate: LocalDate?,
        sentenceLengthInDays: Long?,
        expected: LocalDate?
    ) {
        val result = generateCustodialSentence(
            disposal = generateDisposal(
                generateEvent(),
                lengthInDays = sentenceLengthInDays
            ),
            bookingRef = "ABC"
        ).also {
            sentenceEndDate?.let { date ->
                it.keyDates += KeyDate(it, KEY_DATE_TYPES[SENTENCE_EXPIRY_DATE.code]!!, date)
            }
        }.finalThirdDate()
        assertThat(result, equalTo(expected))
    }

    @Test
    fun `final third date prefers falls back to notional end date if no SED`() {
        val custody = generateCustodialSentence(
            disposal = generateDisposal(
                generateEvent(), lengthInDays = 50L, notionalEndDate = LocalDate.of(2026, 1, 1)
            ),
            bookingRef = "ABC"
        )
        assertThat(custody.finalThirdDate(), equalTo(LocalDate.of(2025, 12, 15)))

        custody.keyDates += KeyDate(custody, KEY_DATE_TYPES[SENTENCE_EXPIRY_DATE.code]!!, LocalDate.of(2025, 1, 1))

        assertThat(custody.finalThirdDate(), equalTo(LocalDate.of(2024, 12, 15)))
    }

    companion object {
        @JvmStatic
        fun suspensionDateCases() = listOf(
            arguments(null, LocalDate.of(2025, 1, 1), null),
            arguments(LocalDate.of(2025, 1, 1), null, null),
            arguments(LocalDate.of(2025, 1, 2), LocalDate.of(2025, 1, 1), null),
            arguments(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 1), null),
            arguments(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 2), LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 3), LocalDate.of(2025, 1, 2)),
            arguments(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 4), LocalDate.of(2025, 1, 3)),
            arguments(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1), LocalDate.of(2025, 9, 1)),
            arguments(LocalDate.of(2028, 2, 29), LocalDate.of(2028, 3, 30), LocalDate.of(2028, 3, 20)),
            arguments(LocalDate.of(2099, 6, 30), LocalDate.of(2120, 2, 29), LocalDate.of(2113, 4, 10)),
        )

        @JvmStatic
        fun emedCases() = listOf(
            // SDS
            arguments(null, 10L, false, null),
            arguments(LocalDate.of(2025, 1, 1), 0L, false, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 1L, false, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 2L, false, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 10L, false, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 12L, false, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 14L, false, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 15L, false, LocalDate.of(2025, 1, 2)),
            arguments(LocalDate.of(2025, 1, 1), 100L, false, LocalDate.of(2025, 1, 8)),
            arguments(LocalDate.of(2025, 1, 1), 365L, false, LocalDate.of(2025, 1, 26)),
            arguments(LocalDate.of(2025, 1, 1), 730L, false, LocalDate.of(2025, 2, 21)),

            // SDS+
            arguments(null, 10L, true, null),
            arguments(LocalDate.of(2025, 1, 1), 0L, true, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 1L, true, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 2L, true, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 5L, true, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 6L, true, LocalDate.of(2025, 1, 2)),
            arguments(LocalDate.of(2025, 1, 1), 50L, true, LocalDate.of(2025, 1, 9)),
            arguments(LocalDate.of(2025, 1, 1), 100L, true, LocalDate.of(2025, 1, 18)),
            arguments(LocalDate.of(2025, 1, 1), 365L, true, LocalDate.of(2025, 3, 4)),
            arguments(LocalDate.of(2025, 1, 1), 1000L, true, LocalDate.of(2025, 6, 20))
        )

        @JvmStatic
        fun finalThirdCases() = listOf(
            arguments(null, 10L, null),
            arguments(LocalDate.of(2025, 1, 1), 0L, LocalDate.of(2025, 1, 1)),
            arguments(LocalDate.of(2025, 1, 1), 1L, LocalDate.of(2024, 12, 31)),
            arguments(LocalDate.of(2025, 1, 1), 2L, LocalDate.of(2024, 12, 31)),
            arguments(LocalDate.of(2025, 1, 1), 10L, LocalDate.of(2024, 12, 28)),
            arguments(LocalDate.of(2025, 1, 1), 11L, LocalDate.of(2024, 12, 28)),
            arguments(LocalDate.of(2025, 1, 1), 12L, LocalDate.of(2024, 12, 28)),
            arguments(LocalDate.of(2025, 1, 1), 50L, LocalDate.of(2024, 12, 15)),
            arguments(LocalDate.of(2025, 1, 1), 365L, LocalDate.of(2024, 9, 1)),
            arguments(LocalDate.of(2025, 1, 1), 730L, LocalDate.of(2024, 5, 2)),
            arguments(LocalDate.of(2025, 1, 1), 1000L, LocalDate.of(2024, 2, 2))
        )

        @JvmStatic
        fun deliusEmedCases(): List<Arguments> {
            val sed = LocalDate.of(2028, 1, 1)
            val crd = LocalDate.of(2027, 1, 1)
            return listOf(
                arguments(sed, crd, 0L, false, crd),
                arguments(sed, crd, 1L, false, crd),
                arguments(sed, crd, 14L, false, crd),
                arguments(sed, crd, 15L, false, LocalDate.of(2027, 1, 2)),
                arguments(sed, crd, 50L, false, LocalDate.of(2027, 1, 4)),
                arguments(sed, crd, 100L, false, LocalDate.of(2027, 1, 8)),
                arguments(sed, crd, 365L, false, LocalDate.of(2027, 1, 26)),
                arguments(sed, crd, 366L, false, LocalDate.of(2027, 1, 26)),
                arguments(sed, crd, 730L, false, LocalDate.of(2027, 2, 21)),
                arguments(sed, crd, 0L, true, crd),
                arguments(sed, crd, 1L, true, crd),
                arguments(sed, crd, 5L, true, crd),
                arguments(sed, crd, 6L, true, LocalDate.of(2027, 1, 2)),
                arguments(sed, crd, 50L, true, LocalDate.of(2027, 1, 9)),
                arguments(sed, crd, 100L, true, LocalDate.of(2027, 1, 18)),
                arguments(sed, crd, 365L, true, LocalDate.of(2027, 3, 4)),
                arguments(sed, crd, 366L, true, LocalDate.of(2027, 3, 4)),
                arguments(sed, crd, 1000L, true, LocalDate.of(2027, 6, 20)),
                arguments(sed, crd, 50L, null, LocalDate.of(2027, 1, 4)),
                arguments(sed, null, 50L, false, null),
                arguments(sed, null, 50L, true, null),
                arguments(sed, null, 50L, null, null),
                arguments(null, crd, 50L, false, LocalDate.of(2027, 1, 4)),
                arguments(null, crd, 50L, true, LocalDate.of(2027, 1, 9)),
                arguments(null, null, 50L, false, null),
                arguments(sed, crd, null, false, null),
                arguments(sed, crd, null, true, null),
                arguments(sed, LocalDate.of(2026, 9, 30), 365L, false, null),
                arguments(sed, LocalDate.of(2026, 9, 30), 365L, true, null),
                arguments(null, LocalDate.of(2026, 10, 1), 0L, false, LocalDate.of(2026, 10, 1)),
                arguments(null, LocalDate.of(2026, 10, 1), 0L, true, LocalDate.of(2026, 10, 1)),
                arguments(null, LocalDate.of(2026, 10, 2), 365L, true, LocalDate.of(2026, 12, 3))
            )
        }

        @JvmStatic
        fun deliusFinalThirdCases() = listOf(
            arguments(null, 366L, null),
            arguments(LocalDate.of(2025, 1, 1), null, null),
            arguments(LocalDate.of(2025, 1, 1), 366L, LocalDate.of(2024, 9, 1)),
            arguments(LocalDate.of(2025, 1, 1), 9L, LocalDate.of(2024, 12, 29)),
            arguments(LocalDate.of(2027, 3, 12), 820L, LocalDate.of(2026, 6, 11)),
            arguments(LocalDate.of(2042, 10, 23), 7427L, LocalDate.of(2036, 1, 12))
        )
    }
}