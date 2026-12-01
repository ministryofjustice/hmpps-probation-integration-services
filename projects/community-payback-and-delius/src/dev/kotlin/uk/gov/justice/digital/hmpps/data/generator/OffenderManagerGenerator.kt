package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.entity.staff.Officer
import uk.gov.justice.digital.hmpps.entity.staff.OffenderManager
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

    val PERSON_2_OFFENDER_MANAGER = OffenderManager(
        id = IdGenerator.getAndIncrement(),
        endDate = null,
        softDeleted = false,
        activeFlag = true,
        person = PersonGenerator.PERSON_2,
        trustProviderFlag = OFFICER.trustProviderFlag,
        staffEmployeeId = OFFICER.staffEmployeeId,
        officer = OFFICER,
    )
}
