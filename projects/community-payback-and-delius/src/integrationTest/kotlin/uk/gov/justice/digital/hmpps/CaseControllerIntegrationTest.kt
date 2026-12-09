package uk.gov.justice.digital.hmpps

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import uk.gov.justice.digital.hmpps.advice.ErrorResponse
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator
import uk.gov.justice.digital.hmpps.data.generator.PersonalCircumstancesGenerator
import uk.gov.justice.digital.hmpps.data.generator.RequirementManagerGenerator
import uk.gov.justice.digital.hmpps.data.generator.UPWGenerator
import uk.gov.justice.digital.hmpps.data.generator.UserGenerator
import uk.gov.justice.digital.hmpps.model.CodeDescription
import uk.gov.justice.digital.hmpps.model.Disability
import uk.gov.justice.digital.hmpps.model.PersonManagerModel
import uk.gov.justice.digital.hmpps.model.PersonalCircumstances
import uk.gov.justice.digital.hmpps.model.RequirementManagerModel
import uk.gov.justice.digital.hmpps.model.ScheduleResponse
import uk.gov.justice.digital.hmpps.model.StaffName
import uk.gov.justice.digital.hmpps.model.UnpaidWorkDetails
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.contentAsJson
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken
import java.time.LocalDate

@AutoConfigureMockMvc
@SpringBootTest
class CaseControllerIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
) {
    @Test
    fun `returns schedule with requirement progress, allocations and appointments`() {
        val response = mockMvc
            .get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/event/${UPWGenerator.EVENT_1.number}/appointments/schedule") {
                withToken()
            }
            .andExpect { status { is2xxSuccessful() } }
            .andReturn().response.contentAsJson<ScheduleResponse>()

        assertThat(response.requirementProgress).isNotNull
        assertThat(response.requirementProgress.requiredMinutes).isEqualTo(7200) // rqmnt length of 120 hours * 60
        assertThat(response.requirementProgress.completedMinutes).isEqualTo(870) // sum of minutesCredited on appointments

        assertThat(response.allocations).isNotEmpty
        val allocation = response.allocations.first()
        assertThat(allocation.id).isEqualTo(UPWGenerator.DEFAULT_UPW_ALLOCATION.id)
        assertThat(allocation.pickUp!!.time).isEqualTo(UPWGenerator.DEFAULT_UPW_ALLOCATION.pickUpTime)
        assertThat(allocation.pickUp!!.location!!.code).isEqualTo(UPWGenerator.DEFAULT_OFFICE_LOCATION.code)
        assertThat(allocation.pickUp!!.location!!.description).isEqualTo(UPWGenerator.DEFAULT_OFFICE_LOCATION.description)
        assertThat(allocation.project.name).isEqualTo("Default UPW Project")
        assertThat(allocation.project.code).isEqualTo("N01P01")
        assertThat(allocation.project.expectedEndDateExclusive).isEqualTo(UPWGenerator.UPW_PROJECT_1.expectedEndDate)
        assertThat(allocation.dayOfWeek).isEqualTo("MONDAY")
        assertThat(allocation.frequency).isEqualTo("Weekly")
        assertThat(allocation.startTime.toString()).isEqualTo("09:00")
        assertThat(allocation.endTime.toString()).isEqualTo("16:00")

        assertThat(response.appointments).isNotEmpty
    }

    @Test
    fun `returns 404 when CRN does not exist`() {
        mockMvc.get("/case/X999999/event/1/appointments/schedule") { withToken() }
            .andExpect { status { isNotFound() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).contains("Person with crn of X999999 not found")
            }
    }

    @Test
    fun `returns 404 when event number does not exist for person`() {
        mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/event/999/appointments/schedule") { withToken() }
            .andExpect { status { isNotFound() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).contains("Event with event number of 999 not found")
            }
    }

    @Test
    fun `returns 200 when summary requested`() {
        val username = UserGenerator.DEFAULT_USER.username
        val response =
            mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/summary?username=${username}") { withToken() }
                .andExpect { status { isOk() } }
                .andReturn().response.contentAsJson<UnpaidWorkDetails>()

        assertThat(response.unpaidWorkDetails).hasSize(7)
        assertThat(response.unpaidWorkDetails.map { it.eventNumber.toInt() }).isEqualTo((1..7).toList())
        assertThat(response.unpaidWorkDetails[0].requiredMinutes).isEqualTo(7200)
        assertThat(response.unpaidWorkDetails[0].completedMinutes).isEqualTo(870)
        assertThat(response.unpaidWorkDetails[0].completedEteMinutes).isEqualTo(0)
        assertThat(response.unpaidWorkDetails[0].adjustments).isEqualTo(4)
        assertThat(response.unpaidWorkDetails[0].eventOutcome).isNotNull
        assertThat(response.unpaidWorkDetails[0].eventOutcome).isNotEmpty()
        assertThat(response.unpaidWorkDetails[0].eventOutcomeCode).isNotEmpty()
        assertThat(response.unpaidWorkDetails[0].unpaidWorkRequirements).isNotNull
        assertThat(response.unpaidWorkDetails[0].notes).isEqualTo(UPWGenerator.UPW_DETAILS_1.notes)
    }

    @Test
    fun `returns 200 with restricted and excluded case summary if username not provided`() {
        mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/summary") { withToken() }
            .andExpect {
                status { isOk() }
                jsonPath("$.case.currentExclusion") { value(true) }
                jsonPath("$.case.exclusionMessage") { value("username not provided so cannot determine exclusion") }
                jsonPath("$.case.currentRestriction") { value(true) }
                jsonPath("$.case.restrictionMessage") { value("username not provided so cannot determine restriction") }
            }
    }

    @Test
    fun `summary includes the current offender manager and grade`() {
        val response =
            mockMvc.get("/case/${PersonGenerator.PERSON_2.crn}/summary?username=${UserGenerator.DEFAULT_USER.username}") {
                withToken()
            }
                .andExpect {
                    status { isOk() }
                    jsonPath("$.case.personManager.name.middleName") { value("Test") }
                    jsonPath("$.case.personManager.name.middleNames") { doesNotExist() }
                }
                .andReturn().response.contentAsJson<UnpaidWorkDetails>()

        assertThat(response.case.personManager).isEqualTo(
            PersonManagerModel(
                name = StaffName(
                    forename = "Case",
                    middleName = "Test",
                    surname = "Manager"
                ),
                grade = CodeDescription(code = "PO", description = "Probation Officer")
            )
        )
    }

    @Test
    fun `summary includes only active managers of non-deleted unpaid work requirements`() {
        val response =
            mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/summary?username=${UserGenerator.DEFAULT_USER.username}") {
                withToken()
            }
                .andExpect { status { isOk() } }
                .andReturn().response.contentAsJson<UnpaidWorkDetails>()

        assertThat(response.case.requirementManagers).containsExactlyInAnyOrder(
            RequirementManagerModel(
                requirementId = UPWGenerator.DEFAULT_RQMNT.id,
                name = StaffName(forename = "Case", middleName = "Test", surname = "Manager"),
                grade = CodeDescription(code = "PO", description = "Probation Officer"),
            ),
            RequirementManagerModel(
                requirementId = UPWGenerator.SECOND_RQMNT.id,
                name = StaffName(forename = "Default", middleName = null, surname = "Staff"),
                grade = null,
            ),
        )
    }

    @Test
    fun `summary includes requirement manager when sentence has no unpaid work details`() {
        val response = mockMvc.get("/case/${PersonGenerator.PERSON_2.crn}/summary") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<UnpaidWorkDetails>()

        assertThat(response.unpaidWorkDetails).isEmpty()
        assertThat(response.case.requirementManagers).containsExactly(
            RequirementManagerModel(
                requirementId = RequirementManagerGenerator.REQUIREMENT_WITHOUT_UPW_DETAILS.id,
                name = StaffName(forename = "Case", middleName = "Test", surname = "Manager"),
                grade = CodeDescription(code = "PO", description = "Probation Officer"),
            )
        )
    }

    @Test
    fun `summary selects active non-deleted manager`() {
        mockMvc.get("/case/${PersonGenerator.PERSON_2.crn}/summary?username=${UserGenerator.DEFAULT_USER.username}") {
            withToken()
        }.andExpect {
            status { isOk() }
            jsonPath("$.case.personManager.name.forename") { value("Case") }
            jsonPath("$.case.personManager.name.surname") { value("Manager") }
        }
    }

    @Test
    fun `summary includes manager without middle name or grade`() {
        val response =
            mockMvc.get("/case/${PersonGenerator.SECOND_PERSON.crn}/summary?username=${UserGenerator.DEFAULT_USER.username}") {
                withToken()
            }
                .andExpect { status { isOk() } }
                .andReturn().response.contentAsJson<UnpaidWorkDetails>()

        assertThat(response.case.personManager).isEqualTo(
            PersonManagerModel(
                name = StaffName(forename = "Default", middleName = null, surname = "Staff"),
                grade = null,
            )
        )
        assertThat(response.case.requirementManagers).isEmpty()
    }

    @Test
    fun `summary includes eventOutcome with code and description`() {
        val username = UserGenerator.DEFAULT_USER.username
        val response =
            mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/summary?username=${username}") { withToken() }
                .andExpect { status { isOk() } }
                .andReturn().response.contentAsJson<UnpaidWorkDetails>()

        val firstDetail = response.unpaidWorkDetails[0]
        assertThat(firstDetail.eventOutcome).isNotNull
        assertThat(firstDetail.eventOutcome).isNotBlank()
        assertThat(firstDetail.eventOutcomeCode).isNotBlank()
    }

    @Test
    fun `summary includes unpaidWorkRequirements for events with requirements`() {
        val username = UserGenerator.DEFAULT_USER.username
        val response =
            mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/summary?username=${username}") { withToken() }
                .andExpect { status { isOk() } }
                .andReturn().response.contentAsJson<UnpaidWorkDetails>()

        val firstDetail = response.unpaidWorkDetails[0]
        assertThat(firstDetail.unpaidWorkRequirements).isNotNull
        assertThat(firstDetail.unpaidWorkRequirements).isNotEmpty
        val requirements = firstDetail.unpaidWorkRequirements
        assertThat(requirements.first().subType).isNotNull
        assertThat(requirements.first().subType?.code).isNotBlank
        assertThat(requirements.first().subType?.description).isNotBlank
        assertThat(requirements.sumOf { it.requiredMinutes }).isEqualTo(firstDetail.requiredMinutes)
    }

    @Test
    fun `returns 404 for unknown person`() {
        mockMvc.get("/case/X999999/summary?username=${UserGenerator.DEFAULT_USER.username}") { withToken() }
            .andExpect { status { isNotFound() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).contains("Person with crn of X999999 not found")
            }
    }

    @Test
    fun `returns registrations for crn`() {
        val expectedResponse =
            """{"registrations":[{"code":"RVLN","description":"Vulnerable person"},{"code":"SHRM","description":"Self harm"}]}"""
        mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/registrations") { withToken() }
            .andExpect {
                status { isOk() }
                content { json(expectedResponse, JsonCompareMode.STRICT) }
            }
    }

    @Test
    fun `crn with no registrations returns empty list`() {
        val expectedResponse = """{"registrations":[]}"""
        mockMvc.get("/case/${PersonGenerator.PERSON_2.crn}/registrations") { withToken() }
            .andExpect {
                status { isOk() }
                content { json(expectedResponse, JsonCompareMode.STRICT) }
            }
    }

    @Test
    fun `unknown crn throws 404 for registration endpoint`() {
        mockMvc.get("/case/X999999/registrations") { withToken() }
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `returns all personal circumstances sorted by start date by default`() {

        val response = mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/personal-circumstances") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<PersonalCircumstances>>()

        assertThat(response).hasSize(3)
        assertThat(response[0].type.code).isEqualTo(PersonalCircumstancesGenerator.TYPE3.code)
        assertThat(response[0].subType).isNull()
        assertThat(response[0].startDate).isEqualTo(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE3.startDate)
        assertThat(response[0].endDate).isEqualTo(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE3.endDate)
        assertThat(response[0].verified).isEqualTo(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE3.evidenced)
        assertThat(response[0].notes).isEqualTo(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE3.notes)

        assertThat(response[1].type.code).isEqualTo(PersonalCircumstancesGenerator.TYPE.code)
        assertThat(response[1].subType?.code).isEqualTo(PersonalCircumstancesGenerator.SUBTYPE.code)
        assertThat(response[2].type.code).isEqualTo(PersonalCircumstancesGenerator.TYPE2.code)
        assertThat(response[2].subType).isNull()
    }

    @Test
    fun `returns active personal circumstances only when requested`() {
        val response =
            mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/personal-circumstances?activeOnly=true") { withToken() }
                .andExpect { status { isOk() } }
                .andReturn().response.contentAsJson<List<PersonalCircumstances>>()

        assertThat(response).hasSize(2)
        assertThat(response[0].type.code).isEqualTo(PersonalCircumstancesGenerator.TYPE.code)
        assertThat(response[0].subType?.code).isEqualTo(PersonalCircumstancesGenerator.SUBTYPE.code)
        assertThat(response[0].startDate).isEqualTo(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE1.startDate)
        assertThat(response[0].endDate).isEqualTo(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE1.endDate)
        assertThat(response[0].verified).isEqualTo(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE1.evidenced)
        assertThat(response[0].notes).isEqualTo(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE1.notes)

        assertThat(response[1].type.code).isEqualTo(PersonalCircumstancesGenerator.TYPE2.code)
        assertThat(response[1].subType).isNull()
    }

    @Test
    fun `returns all personal circumstances when activeOnly is false`() {
        val response =
            mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/personal-circumstances?activeOnly=false") { withToken() }
                .andExpect { status { isOk() } }
                .andReturn().response.contentAsJson<List<PersonalCircumstances>>()

        assertThat(response).hasSize(3)
        assertThat(response.map { it.type.code }).containsExactly(
            PersonalCircumstancesGenerator.TYPE3.code,
            PersonalCircumstancesGenerator.TYPE.code,
            PersonalCircumstancesGenerator.TYPE2.code
        )
    }

    @Test
    fun `returns empty personal circumstances for known person with none`() {
        val response = mockMvc.get("/case/${PersonGenerator.PERSON_2.crn}/personal-circumstances") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<PersonalCircumstances>>()

        assertThat(response).isEmpty()
    }

    @Test
    fun `returns 404 for unknown person personal circumstances`() {
        mockMvc.get("/case/X999999/personal-circumstances") { withToken() }
            .andExpect { status { isNotFound() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).contains("Person with crn of X999999 not found")
            }
    }

    @Test
    fun `returns historic and current disabilities including missing fields but excludes deleted records`() {
        val response = mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/disabilities") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<Disability>>()

        assertThat(response).containsExactlyInAnyOrder(
            Disability(
                type = CodeDescription("D1", "Disability type"),
                condition = CodeDescription("C1", "Condition"),
                diagnosed = CodeDescription("Y", "Diagnosed"),
                startDate = LocalDate.of(2020, 1, 2),
                endDate = LocalDate.of(2021, 3, 4),
                notes = "Disability notes"
            ),
            Disability(
                type = CodeDescription("D1", "Disability type"),
                condition = null,
                diagnosed = null,
                startDate = null,
                endDate = null,
                notes = null
            ),
            Disability(
                type = null,
                condition = null,
                diagnosed = null,
                startDate = null,
                endDate = null,
                notes = "Type not recorded"
            )
        )
    }

    @Test
    fun `returns only disabilities belonging to the requested person`() {
        val response = mockMvc.get("/case/${PersonGenerator.SECOND_PERSON.crn}/disabilities") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<Disability>>()

        assertThat(response).containsExactly(
            Disability(
                type = CodeDescription("D1", "Disability type"),
                condition = CodeDescription("C1", "Condition"),
                diagnosed = CodeDescription("Y", "Diagnosed"),
                startDate = null,
                endDate = null,
                notes = null
            )
        )
    }

    @Test
    fun `returns empty disabilities for known person with none`() {
        mockMvc.get("/case/${PersonGenerator.PERSON_2.crn}/disabilities") { withToken() }
            .andExpect {
                status { isOk() }
                content { json("[]", JsonCompareMode.STRICT) }
            }
    }

    @Test
    fun `returns 404 for unknown person disabilities`() {
        mockMvc.get("/case/X999999/disabilities") { withToken() }
            .andExpect { status { isNotFound() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).contains("Person with crn of X999999 not found")
            }
    }

    @Test
    fun `requires authentication for disabilities`() {
        mockMvc.get("/case/${PersonGenerator.DEFAULT_PERSON.crn}/disabilities")
            .andExpect { status { isUnauthorized() } }
    }
}
