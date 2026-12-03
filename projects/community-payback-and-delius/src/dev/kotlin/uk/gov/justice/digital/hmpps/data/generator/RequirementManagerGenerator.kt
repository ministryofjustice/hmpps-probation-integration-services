package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.entity.sentence.Requirement
import uk.gov.justice.digital.hmpps.entity.staff.RequirementManager
import uk.gov.justice.digital.hmpps.entity.staff.Staff
import java.time.LocalDate

object RequirementManagerGenerator {
    val EVENT_WITHOUT_UPW_DETAILS = UPWGenerator.generateEvent(
        eventNumber = "11",
        person = PersonGenerator.PERSON_2,
        disposal = null,
        referralDate = LocalDate.of(2026, 1, 1),
        convictionDate = null,
    )
    val DISPOSAL_WITHOUT_UPW_DETAILS = UPWGenerator.generateDisposal(
        disposalType = ReferenceDataGenerator.DEFAULT_DISPOSAL_TYPE,
        date = LocalDate.of(2026, 1, 1),
        length = 10,
        event = EVENT_WITHOUT_UPW_DETAILS,
    )
    val REQUIREMENT_WITHOUT_UPW_DETAILS = UPWGenerator.generateRequirement(
        length = 10,
        disposal = DISPOSAL_WITHOUT_UPW_DETAILS,
    )
    val MANAGER_WITHOUT_UPW_DETAILS = generateManager(REQUIREMENT_WITHOUT_UPW_DETAILS, StaffGenerator.MANAGER_STAFF)

    val DELETED_REQUIREMENT = UPWGenerator.generateRequirement(
        length = 10,
        disposal = UPWGenerator.DISPOSAL_1,
        softDeleted = true,
    )

    val DEFAULT_MANAGER = generateManager(UPWGenerator.DEFAULT_RQMNT, StaffGenerator.MANAGER_STAFF)
    val SECOND_MANAGER = generateManager(UPWGenerator.SECOND_RQMNT, StaffGenerator.DEFAULT_STAFF)
    val INACTIVE_MANAGER = generateManager(UPWGenerator.THIRD_RQMNT, StaffGenerator.SECOND_STAFF, active = false)
    val DELETED_MANAGER = generateManager(UPWGenerator.FOURTH_RQMNT, StaffGenerator.SECOND_STAFF, softDeleted = true)
    val DELETED_REQUIREMENT_MANAGER = generateManager(DELETED_REQUIREMENT, StaffGenerator.SECOND_STAFF)

    private fun generateManager(
        requirement: Requirement,
        staff: Staff,
        active: Boolean = true,
        softDeleted: Boolean = false,
    ) = RequirementManager(
        id = IdGenerator.getAndIncrement(),
        requirement = requirement,
        staff = staff,
        activeFlag = active,
        softDeleted = softDeleted,
    )
}
