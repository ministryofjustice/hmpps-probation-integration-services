package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.entity.PersonManager
import uk.gov.justice.digital.hmpps.entity.staff.Officer
import java.time.LocalDate

object OffenderManagerGenerator {
    val OFFICER = Officer(
        trustProviderFlag = true,
        staffEmployeeId = 900001,
        surname = "Manager",
        forename = "Case",
        middleName = "Test",
        staffGrade = ReferenceDataGenerator.STAFF_GRADE,
        startDate = LocalDate.now().minusDays(1),
    )

    val PERSON_2_OFFENDER_MANAGER = PersonManager(
        id = IdGenerator.getAndIncrement(),
        personId = PersonGenerator.PERSON_2.id,
        staff = StaffGenerator.DEFAULT_STAFF,
        team = TeamGenerator.DEFAULT_UPW_TEAM,
        softDeleted = false,
        active = true,
        trustProviderFlag = OFFICER.trustProviderFlag,
        staffEmployeeId = OFFICER.staffEmployeeId,
    )
}
