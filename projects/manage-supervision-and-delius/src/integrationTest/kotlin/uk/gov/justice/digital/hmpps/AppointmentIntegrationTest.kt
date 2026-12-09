package uk.gov.justice.digital.hmpps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.test.web.servlet.get
import uk.gov.justice.digital.hmpps.api.model.appointment.*
import uk.gov.justice.digital.hmpps.api.model.sentence.*
import uk.gov.justice.digital.hmpps.api.model.user.Team
import uk.gov.justice.digital.hmpps.api.model.user.TeamResponse
import uk.gov.justice.digital.hmpps.data.generator.AppointmentGenerator.APPOINTMENT_TYPES
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.APPT_CT_3
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.DEFAULT_PROVIDER
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.DEFAULT_TEAM
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LC_WITHOUT_NOTES
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LC_WITH_1500_CHAR_NOTE
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LC_WITH_NOTES
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LC_WITH_NOTES_WITHOUT_ADDED_BY
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LIC_COND_MAIN_CAT
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LIC_COND_SUB_CAT
import uk.gov.justice.digital.hmpps.data.generator.OffenderManagerGenerator
import uk.gov.justice.digital.hmpps.data.generator.OffenderManagerGenerator.DEFAULT_LOCATION
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.ACTIVE_ORDER
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.EVENT_1
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.EVENT_2
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.REQUIREMENT
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.REQUIREMENT_UNPAID_WORK
import uk.gov.justice.digital.hmpps.data.generator.personalDetails.PersonDetailsGenerator
import uk.gov.justice.digital.hmpps.service.toAppointmentType
import uk.gov.justice.digital.hmpps.service.toLocationDetails
import uk.gov.justice.digital.hmpps.service.toSummary
import uk.gov.justice.digital.hmpps.service.toUser
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.contentAsJson
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken

class AppointmentIntegrationTest : IntegrationTestBase() {

    @ParameterizedTest
    @ValueSource(strings = ["D123456/contact-type/abc", "types"])
    fun `unauthorized status returned`(path: String) {
        mockMvc.get("/appointment/$path")
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `no person records associated with contact type`() {
        val code = CreateAppointment.Type.PlannedDoorstepContactNS.code
        val expected = ContactTypeAssociation(
            PersonDetailsGenerator.PERSONAL_DETAILS.toSummary(),
            code,
            true
        )
        val response = mockMvc
            .get("/appointment/${PersonDetailsGenerator.PERSONAL_DETAILS.crn}/contact-type/${code}") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<ContactTypeAssociation>()

        assertEquals(expected, response)
    }

    @Test
    fun `person records associated with contact type`() {
        val code = CreateAppointment.Type.HomeVisitToCaseNS.code
        val expected = ContactTypeAssociation(
            personSummary = PersonGenerator.OVERVIEW.toSummary(),
            contactTypeCode = code,
            associatedWithPerson = false,
            emptyList(),
            listOf(
                MinimalSentence(
                    EVENT_2.id,
                    EVENT_2.eventNumber,
                    MinimalOrder("Pre-Sentence", SentenceType.PRE_SENTENCE)
                ),
                MinimalSentence(
                    id = EVENT_1.id,
                    eventNumber = EVENT_1.eventNumber,
                    order = MinimalOrder(
                        ACTIVE_ORDER.type.description + " (12 Months)",
                        SentenceType.COMMUNITY, ACTIVE_ORDER.date,
                        pss = true
                    ),
                    nsis = listOf(
                        MinimalNsi(PersonGenerator.BREACH_ON_ACTIVE_ORDER.id, "BRE description"),
                        MinimalNsi(PersonGenerator.RECALL_NSI.id, "REC description"),
                        MinimalNsi(PersonGenerator.OPD_NSI.id, "OPD1 description (OPD1 subtype)")
                    ),
                    licenceConditions = listOf(
                        MinimalLicenceCondition(
                            LC_WITHOUT_NOTES.id,
                            LIC_COND_MAIN_CAT.code,
                            null,
                            LIC_COND_MAIN_CAT.description,
                            true
                        ),
                        MinimalLicenceCondition(
                            LC_WITH_NOTES.id,
                            LIC_COND_MAIN_CAT.code,
                            LIC_COND_SUB_CAT.code,
                            LIC_COND_MAIN_CAT.description,
                            true
                        ),
                        MinimalLicenceCondition(
                            LC_WITH_NOTES_WITHOUT_ADDED_BY.id,
                            LIC_COND_MAIN_CAT.code,
                            LIC_COND_SUB_CAT.code,
                            LIC_COND_MAIN_CAT.description,
                            true
                        ),
                        MinimalLicenceCondition(
                            LC_WITH_1500_CHAR_NOTE.id,
                            LIC_COND_MAIN_CAT.code,
                            LIC_COND_SUB_CAT.code,
                            LIC_COND_MAIN_CAT.description,
                            true
                        )
                    ),
                    requirements = listOf(
                        MinimalRequirement(
                            REQUIREMENT_UNPAID_WORK.id,
                            "W",
                            PersonGenerator.MAIN_CAT_W_TYPE.code,
                            "Unpaid Work - Intensive",
                            true
                        ),
                        MinimalRequirement(
                            REQUIREMENT.id,
                            "F",
                            PersonGenerator.MAIN_CAT_F_TYPE.code,
                            "2 of 12 RAR days completed",
                            true
                        ),
                    )
                )
            )
        )
        val response = mockMvc.get("/appointment/${PersonGenerator.OVERVIEW.crn}/contact-type/${code}") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<ContactTypeAssociation>()

        assertEquals(expected, response)
    }

    @Test
    fun `return mpop contact types`() {
        val response = mockMvc.get("/appointment/types") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<AppointmentTypeResponse>()

        val types = mutableListOf<AppointmentType>()
        types.addAll(APPOINTMENT_TYPES.map { it.toAppointmentType() })
        types.add(7, APPT_CT_3.toAppointmentType())

        val expected = AppointmentTypeResponse(types)
        assertEquals(expected, response)
        assertEquals(listOf("CODC"), response.appointmentTypes.filter { it.isSparksAllowed }.map { it.code })
        assertEquals(true, response.appointmentTypes.single { it.code == "CODC" }.isSupervisionPackage)
    }

    @Test
    fun `return teams by provider`() {
        val response = mockMvc.get("/appointment/teams/provider/${DEFAULT_PROVIDER.code}") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<TeamResponse>()

        val expected = TeamResponse(
            listOf(
                Team(code = DEFAULT_TEAM.code, description = DEFAULT_TEAM.description),
                Team(code = OffenderManagerGenerator.TEAM.code, description = OffenderManagerGenerator.TEAM.description)
            )
        )
        assertEquals(expected, response)
    }

    @Test
    fun `return location by provider and team`() {
        val response = mockMvc
            .get("/appointment/location/provider/${DEFAULT_PROVIDER.code}/team/${OffenderManagerGenerator.TEAM.code}") {
                withToken()
            }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<ProviderOfficeLocation>()

        val expected = ProviderOfficeLocation(listOf(DEFAULT_LOCATION.toLocationDetails()))

        assertEquals(expected, response)
    }

    @Test
    fun `get staff by team`() {
        val response = mockMvc.get("/appointment/staff/team/${OffenderManagerGenerator.TEAM.code}") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<StaffTeam>()

        val expected = StaffTeam(
            listOf(
                OffenderManagerGenerator.STAFF_USER_1.toUser().copy(email = "peter.parker@moj.gov.uk"),
                unallocatedUser,
                OffenderManagerGenerator.STAFF_USER_2.toUser().copy(email = "bruce.wayne@moj.gov.uk"),
            )
        )

        assertEquals(expected, response)
    }

    @Test
    fun `get staff for unknown team code`() {
        val response = mockMvc.get("/appointment/staff/team/12345") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<StaffTeam>()

        val expected = StaffTeam(
            listOf(
                unallocatedUser,
            )
        )
        assertEquals(expected, response)
    }

    @Test
    fun `get staff for team with no members`() {
        val response = mockMvc.get("/appointment/staff/team/${OffenderManagerGenerator.TEAM_2.code}") { withToken() }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<StaffTeam>()

        val expected = StaffTeam(
            listOf(
                unallocatedUser,
            )
        )
        assertEquals(expected, response)
    }
}