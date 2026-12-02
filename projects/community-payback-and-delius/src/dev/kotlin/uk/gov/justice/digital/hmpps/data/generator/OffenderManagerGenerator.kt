package uk.gov.justice.digital.hmpps.data.generator

import java.time.LocalDate

object OffenderManagerGenerator {
    val MANAGER_STAFF = StaffGenerator.generateStaff(
        code = "N01M001",
        forename = "Case",
        surname = "Manager",
        middleName = "Test",
        grade = ReferenceDataGenerator.STAFF_GRADE,
    )

    val PERSON_2_OFFENDER_MANAGER = PersonManagerFixture(
        id = IdGenerator.getAndIncrement(),
        personId = PersonGenerator.PERSON_2.id,
        staff = MANAGER_STAFF,
        team = TeamGenerator.DEFAULT_UPW_TEAM,
        softDeleted = false,
        active = true,
        trustProviderFlag = true,
        staffEmployeeId = MANAGER_STAFF.id,
        endDate = LocalDate.of(2000, 1, 1),
    )

    val INACTIVE_PERSON_2_MANAGER = PERSON_2_OFFENDER_MANAGER.copy(
        id = IdGenerator.getAndIncrement(),
        staff = StaffGenerator.DEFAULT_STAFF,
        active = false,
    )

    val DELETED_PERSON_2_MANAGER = PERSON_2_OFFENDER_MANAGER.copy(
        id = IdGenerator.getAndIncrement(),
        staff = StaffGenerator.DEFAULT_STAFF,
        softDeleted = true,
    )
}
