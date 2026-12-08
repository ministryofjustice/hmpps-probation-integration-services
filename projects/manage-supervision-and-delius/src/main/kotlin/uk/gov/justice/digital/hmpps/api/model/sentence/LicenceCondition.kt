package uk.gov.justice.digital.hmpps.api.model.sentence

import uk.gov.justice.digital.hmpps.api.model.PersonSummary
import java.time.LocalDate

data class LicenceCondition(
    val id: Long,
    val code: String,
    val mainDescription: String,
    val subTypeDescription: String? = null,
    val imposedReleasedDate: LocalDate,
    val actualStartDate: LocalDate? = null,
    val licenceConditionNotes: List<NoteDetail>? = null,
    val licenceConditionNote: NoteDetail? = null,
    val active: Boolean,
    val subcode: String? = null,
)

data class LicenceConditionNoteDetail(
    val personSummary: PersonSummary,
    val licenceCondition: LicenceCondition? = null
)

data class MinimalLicenceCondition(
    val id: Long,
    val code: String,
    val subcode: String? = null,
    val mainDescription: String,
    val active: Boolean,
)