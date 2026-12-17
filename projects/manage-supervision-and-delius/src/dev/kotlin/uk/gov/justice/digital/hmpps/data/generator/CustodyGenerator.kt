package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.ACTIVE_ORDER
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.CUSTODY_DISPOSAL
import uk.gov.justice.digital.hmpps.integrations.delius.referencedata.entity.ReferenceData
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.Custody
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.KeyDate
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.Release
import java.time.LocalDate
import java.time.ZonedDateTime

object CustodyGenerator {
    val CUSTODY_1 = Custody(
        id = IdGenerator.getAndIncrement(),
        disposalId = ACTIVE_ORDER.id,
        disposal = ACTIVE_ORDER,
        softDeleted = false
    )
    val SENTENCE_EXPIRY_DATE_TYPE = ReferenceData(IdGenerator.getAndIncrement(), "SED", "Sentence Expiry Date")
    val CUSTODY_2 = Custody(
        id = IdGenerator.getAndIncrement(),
        disposalId = CUSTODY_DISPOSAL.id,
        disposal = CUSTODY_DISPOSAL,
        softDeleted = false
    )
    val SENTENCE_EXPIRY_KEY_DATE = KeyDate(
        id = IdGenerator.getAndIncrement(),
        custody = CUSTODY_2,
        type = SENTENCE_EXPIRY_DATE_TYPE,
        date = LocalDate.of(2030, 1, 1),
    )

    val RELEASE_1 = Release(
        IdGenerator.getAndIncrement(),
        CUSTODY_1,
        ZonedDateTime.now().minusDays(21),
        ZonedDateTime.now().minusDays(28),
        false
    )

    val RELEASE_2 = Release(
        IdGenerator.getAndIncrement(),
        CUSTODY_1,
        ZonedDateTime.now().minusDays(14),
        ZonedDateTime.now().minusDays(21),
        false
    )

    val RELEASE_3 = Release(
        IdGenerator.getAndIncrement(),
        CUSTODY_1,
        ZonedDateTime.now().minusDays(7),
        ZonedDateTime.now().minusDays(14),
        false
    )
}