package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.entity.sentence.Requirement
import uk.gov.justice.digital.hmpps.entity.staff.RequirementManager
import uk.gov.justice.digital.hmpps.entity.staff.Staff

object RequirementManagerGenerator {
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
