package uk.gov.justice.digital.hmpps

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import uk.gov.justice.digital.hmpps.api.model.overview.OverviewSlim
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.ADDITIONAL_OFFENCE_1
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.ADDITIONAL_OFFENCE_2
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.DISABILITIES
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.EVENT_1
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.MAIN_OFFENCE_1
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.OVERVIEW
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.PERSONAL_CIRCUMSTANCES
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.PROVISIONS
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.contentAsJson
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken

class OverviewControllerV2IntegrationTest : IntegrationTestBase() {

    @Test
    fun `v2 overview details are returned in slim shape`() {
        val person = OVERVIEW
        val response = mockMvc.get("/v2/overview/${person.crn}") { withToken() }
            .andExpect {
                status { isOk() }
                jsonPath("$.personalDetails.allowSms") { doesNotExist() }
                jsonPath("$.schedule.nextAppointment") { doesNotExist() }
                jsonPath("$.previousOrders.lastEndedDate") { doesNotExist() }
                jsonPath("$.previousOrders.orders") { doesNotExist() }
                jsonPath("$.compliance.currentBreaches") { doesNotExist() }
                jsonPath("$.compliance.priorRecallsOnCurrentOrderCount") { doesNotExist() }
                jsonPath("$.compliance.failureToComplyCount") { doesNotExist() }
                jsonPath("$.activity.acceptableAbsenceCount") { doesNotExist() }
                jsonPath("$.activity.attendedButDidNotComplyCount") { doesNotExist() }
                jsonPath("$.activity.waitingForEvidenceCount") { doesNotExist() }
                jsonPath("$.activity.absentCount") { doesNotExist() }
                jsonPath("$.activity.rescheduledByStaffCount") { doesNotExist() }
                jsonPath("$.activity.rescheduledByPersonOnProbationCount") { doesNotExist() }
                jsonPath("$.activity.lettersCount") { doesNotExist() }
                jsonPath("$.mappa.levelDescription") { doesNotExist() }
                jsonPath("$.mappa.categoryDescription") { doesNotExist() }
                jsonPath("$.mappa.startDate") { doesNotExist() }
                jsonPath("$.mappa.reviewDate") { doesNotExist() }
            }
            .andReturn().response.contentAsJson<OverviewSlim>()

        assertThat(response.personalDetails.name.forename, equalTo(person.forename))
        assertThat(response.personalDetails.disabilities[0].description, equalTo(DISABILITIES[0].type.description))
        assertThat(response.personalDetails.disabilities[1].description, equalTo(DISABILITIES[1].type.description))
        assertThat(response.personalDetails.provisions[0].description, equalTo(PROVISIONS[0].type.description))
        assertThat(response.personalDetails.provisions[1].description, equalTo(PROVISIONS[1].type.description))
        assertThat(
            response.personalDetails.personalCircumstances[0].type,
            equalTo(PERSONAL_CIRCUMSTANCES[0].type.description)
        )
        assertThat(
            response.personalDetails.personalCircumstances[1].type,
            equalTo(PERSONAL_CIRCUMSTANCES[1].type.description)
        )
        assertThat(response.schedule.description, equalTo(ContactGenerator.FIRST_APPT_CONTACT.type.description))
        assertThat(response.sentences.size, equalTo(2))
        assertThat(response.sentences[1].mainOffence, equalTo(MAIN_OFFENCE_1.offence.description))
        assertThat(
            response.sentences[1].additionalOffences[0].description,
            equalTo(ADDITIONAL_OFFENCE_1.offence.description)
        )
        assertThat(
            response.sentences[1].additionalOffences[1].description,
            equalTo(ADDITIONAL_OFFENCE_2.offence.description)
        )
        assertThat(response.previousOrders.count, equalTo(4))
        assertThat(response.previousOrders.breaches, equalTo(2))
        assertThat(response.compliance!!.priorBreachesOnCurrentOrderCount, equalTo(0))
        assertThat(response.sentences[1].eventNumber, equalTo(EVENT_1.eventNumber))
        assertThat(response.sentences[1].rarDescription, equalTo("2 of 12 RAR days completed"))
        assertThat(response.personalDetails.dateOfBirth, equalTo(OVERVIEW.dateOfBirth))
        assertThat(response.registrations, equalTo(listOf("Restraining Order", "Domestic Abuse Perpetrator", "Mappa")))
    }

    @Test
    fun `v2 overview returns not found status`() {
        mockMvc.get("/v2/overview/X123456") { withToken() }
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `v2 overview returns unauthorized status`() {
        mockMvc.get("/v2/overview/X123456")
            .andExpect { status { isUnauthorized() } }
    }
}
