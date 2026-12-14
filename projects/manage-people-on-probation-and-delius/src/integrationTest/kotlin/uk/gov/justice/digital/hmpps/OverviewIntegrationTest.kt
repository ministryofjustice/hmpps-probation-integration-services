package uk.gov.justice.digital.hmpps

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import uk.gov.justice.digital.hmpps.data.generator.OverviewGenerator
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = RANDOM_PORT)
internal class OverviewIntegrationTest @Autowired constructor(private val mockMvc: MockMvc) {
    @MockitoBean
    lateinit var telemetryService: TelemetryService

    @Test
    fun `overview includes sentences, appointments, breaches, activity and latest MAPPA`() {
        mockMvc.get("/overview/${PersonGenerator.OVERVIEW.crn}") { withToken() }
            .andExpect {
                status { isOk() }
                jsonPath("$.sentences.length()") { value(4) }
                jsonPath("$.sentences[?(@.eventNumber == '1')].order.description") { value("Community order") }
                jsonPath("$.sentences[?(@.eventNumber == '1')].mainOffenceDescription") { value("Main offence") }
                jsonPath("$.sentences[?(@.eventNumber == '1')].additionalOffences[0]") { value("Additional offence") }
                jsonPath("$.sentences[?(@.eventNumber == '1')].rarDescription") { value("Rehabilitation activity") }
                jsonPath("$.sentences[?(@.eventNumber == '2')].rarDescription") { isEmpty() }
                jsonPath("$.sentences[?(@.eventNumber == '3')].order") { isEmpty() }
                jsonPath("$.nextAppointment.description") { value("Next appointment") }
                jsonPath("$.nextAppointment.date") { value(OverviewGenerator.upcoming.contactDate.toString()) }
                jsonPath("$.previousOrders.count") { value(2) }
                jsonPath("$.previousOrders.breaches") { value(3) }
                jsonPath("$.compliance.breachStarted") { value("true") }
                jsonPath("$.compliance.breachesOnCurrentOrderCount") { value(5) }
                jsonPath("$.compliance.priorBreachesOnCurrentOrderCount") { value(5) }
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
