package uk.gov.justice.digital.hmpps.model

import uk.gov.justice.digital.hmpps.entity.staff.RequirementManager
import java.time.LocalDate

data class Case(
    val crn: String,
    val name: PersonName,
    val dateOfBirth: LocalDate,
    val currentExclusion: Boolean,
    val exclusionMessage: String?,
    val currentRestriction: Boolean,
    val restrictionMessage: String?,
    val personManager: PersonManagerModel,
    val requirementManagers: List<RequirementManagerModel> = emptyList(),
)

data class PersonManagerModel(
    val name: StaffName,
    val grade: CodeDescription?
)

data class RequirementManagerModel(
    val requirementId: Long?,
    val name: StaffName,
    val grade: CodeDescription?
)
