package uk.gov.justice.digital.hmpps.api.controller

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import uk.gov.justice.digital.hmpps.api.model.Name
import uk.gov.justice.digital.hmpps.api.model.user.*
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.USER
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.CASELOAD_PERSON_1
import uk.gov.justice.digital.hmpps.service.UserService

@ExtendWith(MockitoExtension::class)
internal class CaseloadControllerTest {

    @Mock
    lateinit var userService: UserService

    @InjectMocks
    lateinit var controller: CaseloadController

    @Test
    fun `calls get user case load function `() {
        val username = "username"
        val expectedResponse = StaffCaseload(
            totalPages = 1,
            totalElements = 1,
            provider = USER.staff?.provider?.description,
            caseload = listOf(
                StaffCase(
                    caseName = CASELOAD_PERSON_1.staff.name(),
                    crn = CASELOAD_PERSON_1.person.crn,
                    dob = CASELOAD_PERSON_1.person.dateOfBirth,
                    limitedAccess = false
                )
            ),
            staff = USER.staff!!.name()
        )
        whenever(userService.getUserCaseload(username, PageRequest.of(0, 10))).thenReturn(expectedResponse)
        val res = controller.getUserCaseload(username, 0, 10)
        assertThat(res, equalTo(expectedResponse))
    }

    @ParameterizedTest
    @CsvSource(
        "nextContact, next_appointment_date_time",
        "lastContact, prev_appointment_date_time",
        "sentence, latest_sentence_type_description",
        "surname, surname",
        "nameOrCrn, surname",
        "dob, date_of_birth"
    )
    fun `caseload search appends offender ID ascending to the requested sort`(sortBy: String, column: String) {
        val filter = UserSearchFilter(nameOrCrn = "Bloggs")
        val expectedResponse = StaffCaseload(
            totalPages = 0,
            totalElements = 0,
            provider = USER.staff?.provider?.description,
            caseload = emptyList(),
            staff = USER.staff!!.name()
        )

        Sort.Direction.entries.forEach { direction ->
            val requestedSort = "$sortBy.${direction.name.lowercase()}"
            val pageable = PageRequest.of(
                2, 10, Sort.by(Sort.Order(direction, column), Sort.Order.asc("offender_id"))
            )
            whenever(userService.searchUserCaseload(USER.username, filter, pageable, requestedSort))
                .thenReturn(expectedResponse)

            val response = controller.searchUserCaseload(USER.username, 2, 10, requestedSort, filter)

            assertThat(response, equalTo(expectedResponse))
            verify(userService).searchUserCaseload(USER.username, filter, pageable, requestedSort)
        }
    }

    @Test
    fun `calls get user teams function `() {
        val username = "username"
        val expectedResponse = UserTeam(
            provider = USER.staff?.provider?.description,
            teams = listOf(Team(description = "desc", code = "code"))
        )
        whenever(userService.getUserTeams(username)).thenReturn(expectedResponse)
        val res = controller.getUserTeams(username)
        assertThat(res, equalTo(expectedResponse))
    }

    @Test
    fun `calls get team caseload function `() {
        val teamCode = "teamCode"
        val expectedResponse = TeamCaseload(
            totalPages = 1,
            totalElements = 1,
            provider = USER.staff?.provider?.description,
            caseload = listOf(),
            team = Team(description = "desc", code = "code")
        )
        whenever(userService.getTeamCaseload(teamCode, PageRequest.of(0, 10))).thenReturn(expectedResponse)
        val res = controller.getTeamCaseload(teamCode, 0, 10)
        assertThat(res, equalTo(expectedResponse))
    }

    @Test
    fun `calls get staff in teams function `() {
        val teamCode = "teamCode"
        val expectedResponse = TeamStaff(
            provider = USER.staff?.provider?.description,
            staff = listOf(Staff(code = "code", name = Name(forename = "forename", surname = "surname")))
        )
        whenever(userService.getTeamStaff(teamCode)).thenReturn(expectedResponse)
        val res = controller.getTeamStaff(teamCode)
        assertThat(res, equalTo(expectedResponse))
    }
}