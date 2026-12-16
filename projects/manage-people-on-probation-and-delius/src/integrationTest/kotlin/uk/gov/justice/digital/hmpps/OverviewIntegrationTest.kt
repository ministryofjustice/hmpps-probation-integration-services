package uk.gov.justice.digital.hmpps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import uk.gov.justice.digital.hmpps.data.generator.HomepageGenerator
import uk.gov.justice.digital.hmpps.data.generator.OverviewGenerator
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator
import uk.gov.justice.digital.hmpps.data.generator.SharedGenerator
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = RANDOM_PORT)
internal class OverviewIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val jdbcTemplate: JdbcTemplate,
) {
    @MockitoBean
    lateinit var telemetryService: TelemetryService

    @Test
    fun `shared reference fixtures use one row per code across endpoints`() {
        assertEquals(
            1,
            jdbcTemplate.queryForObject(
                "select count(*) from r_rqmnt_type_main_category where code = 'F'",
                Int::class.java
            )
        )
        assertEquals(
            1,
            jdbcTemplate.queryForObject(
                "select count(*) from r_contact_outcome_type where code = 'ATTC'",
                Int::class.java
            )
        )
        for (requirementId in listOf(HomepageGenerator.Requirement.RAR.id, OverviewGenerator.RAR.id)) {
            assertEquals(
                SharedGenerator.Category.RAR.id,
                jdbcTemplate.queryForObject(
                    "select rqmnt_type_main_category_id from rqmnt where rqmnt_id = ?",
                    Long::class.java,
                    requirementId
                )
            )
        }
        val contactIds =
            listOf(HomepageGenerator.Contact.WITH_OUTCOME.first().id, OverviewGenerator.PREVIOUS_COMPLIED.id)
        for (contactId in contactIds) {
            assertEquals(
                SharedGenerator.Contact.Outcome.COMPLIED.id,
                jdbcTemplate.queryForObject(
                    "select contact_outcome_type_id from contact where contact_id = ?",
                    Long::class.java,
                    contactId
                )
            )
        }
    }

    @Test
    fun `overview includes sentences, appointments, breaches, activity and latest MAPPA`() {
        mockMvc.get("/overview/${PersonGenerator.OVERVIEW.crn}") { withToken() }
            .andExpect {
                status { isOk() }
                jsonPath("$.sentences.length()") { value(4) }
                jsonPath("$.sentences[?(@.eventNumber == '1')].order.description") { value("Community order") }
                jsonPath("$.sentences[?(@.eventNumber == '1')].mainOffenceDescription") { value("Main offence") }
                jsonPath("$.sentences[?(@.eventNumber == '1')].additionalOffences[0]") { value("Additional offence") }
                jsonPath("$.sentences[?(@.eventNumber == '1')].rarDescription") { value("1 of 1 RAR days completed") }
                jsonPath("$.sentences[?(@.eventNumber == '2')].rarDescription") { doesNotExist() }
                jsonPath("$.sentences[?(@.eventNumber == '5')].rarDescription") { value("0 of 0 RAR days completed") }
                jsonPath("$.sentences[?(@.eventNumber == '3')].rarDescription") { doesNotExist() }
                jsonPath("$.sentences[?(@.eventNumber == '3')].order") { isEmpty() }
                jsonPath("$.nextAppointment.description") { value("Next appointment") }
                jsonPath("$.nextAppointment.date") { value(OverviewGenerator.UPCOMING.date.toString()) }
                jsonPath("$.previousOrders.count") { value(2) }
                jsonPath("$.previousOrders.breaches") { value(3) }
                jsonPath("$.compliance.breachStarted") { value("true") }
                jsonPath("$.compliance.breachesOnCurrentOrderCount") { value(3) }
                jsonPath("$.compliance.priorBreachesOnCurrentOrderCount") { value(2) }
                jsonPath("$.activity.nationalStandardAppointmentCount") { value(4) }
                jsonPath("$.activity.outcomeNotRecordedCount") { value(1) }
                jsonPath("$.activity.compliedAppointmentsCount") { value(1) }
                jsonPath("$.activity.acceptableAbsenceCount") { value(1) }
                jsonPath("$.activity.rescheduledCount") { value(1) }
                jsonPath("$.registrations.length()") { value(3) }
                jsonPath("$.mappa.level") { value("2") }
                jsonPath("$.mappa.category") { value("2") }
                jsonPath("$.mappa.lastUpdated") { value("2025-01-01") }
            }
    }

    @Test
    fun `breaches on a current order are not counted against previous orders`() {
        mockMvc.get("/overview/${PersonGenerator.CURRENT_ORDER_ONLY.crn}") { withToken() }
            .andExpect {
                status { isOk() }
                jsonPath("$.sentences[?(@.eventNumber == '1')].rarDescription") { doesNotExist() }
                jsonPath("$.previousOrders.count") { value(0) }
                jsonPath("$.previousOrders.breaches") { value(0) }
                jsonPath("$.compliance.breachesOnCurrentOrderCount") { value(1) }
            }
    }

    @Test
    fun `person without overview records receives empty counts`() {
        mockMvc.get("/overview/${PersonGenerator.EMPTY_OVERVIEW.crn}") { withToken() }
            .andExpect {
                status { isOk() }
                jsonPath("$.sentences.length()") { value(0) }
                jsonPath("$.nextAppointment") { doesNotExist() }
                jsonPath("$.previousOrders.count") { value(0) }
                jsonPath("$.previousOrders.breaches") { value(0) }
                jsonPath("$.compliance.breachStarted") { value("false") }
                jsonPath("$.compliance.breachesOnCurrentOrderCount") { value(0) }
                jsonPath("$.compliance.priorBreachesOnCurrentOrderCount") { value(0) }
                jsonPath("$.activity.nationalStandardAppointmentCount") { value(0) }
                jsonPath("$.registrations.length()") { value(0) }
                jsonPath("$.mappa.level") { value("0") }
                jsonPath("$.mappa.category") { value("0") }
                jsonPath("$.mappa.lastUpdated") { doesNotExist() }
            }
    }

    @Test
    fun `unknown person returns not found`() {
        mockMvc.get("/overview/X999999") { withToken() }
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `overview requires authentication`() {
        mockMvc.get("/overview/${PersonGenerator.OVERVIEW.crn}")
            .andExpect { status { isUnauthorized() } }
    }
}
