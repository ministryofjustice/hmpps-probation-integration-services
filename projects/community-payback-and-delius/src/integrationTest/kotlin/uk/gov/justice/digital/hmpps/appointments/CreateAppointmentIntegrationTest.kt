package uk.gov.justice.digital.hmpps.appointments

import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.advice.ErrorResponse
import uk.gov.justice.digital.hmpps.data.entity.ContactAlertRepository
import uk.gov.justice.digital.hmpps.data.entity.EnforcementRepository
import uk.gov.justice.digital.hmpps.data.generator.*
import uk.gov.justice.digital.hmpps.data.generator.UPWGenerator.UPW_PROJECT_3
import uk.gov.justice.digital.hmpps.entity.sentence.EventRepository
import uk.gov.justice.digital.hmpps.entity.unpaidwork.UnpaidWorkAppointmentRepository
import uk.gov.justice.digital.hmpps.model.*
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.contentAsJson
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.json
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken
import uk.gov.justice.digital.hmpps.test.TestData
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.*

@Transactional
@SpringBootTest
@AutoConfigureMockMvc
class CreateAppointmentIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val unpaidWorkAppointmentRepository: UnpaidWorkAppointmentRepository,
    private val contactAlertRepository: ContactAlertRepository,
    private val eventRepository: EventRepository,
    private val enforcementRepository: EnforcementRepository,
    private val entityManager: EntityManager,
) {
    companion object {
        val PROJECT = UPW_PROJECT_3.code
    }

    @Test
    fun `can create appointment with expired pickup location`() {
        val location = UPWGenerator.EXPIRED_OFFICE_LOCATION
        val pickUp = CreateAppointmentPickUpData(LocalTime.of(8, 0), Code(location.code))
        val request = TestData.createAppointment().copy(pickUp = pickUp)
        val created = mockMvc.post("/projects/$PROJECT/appointments") {
            withToken()
            json = CreateAppointmentsRequest(listOf(request))
        }.andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().single()

        val appointment = unpaidWorkAppointmentRepository.findById(created.id).orElseThrow()
        assertThat(appointment.pickUpLocation?.code).isEqualTo(pickUp.location?.code)
        assertThat(appointment.pickUpTime).isEqualTo(pickUp.time)
    }

    @Test
    fun `can create appointment with null pickup location`() {
        val pickUp = CreateAppointmentPickUpData(LocalTime.of(8, 0), null)
        val request = TestData.createAppointment().copy(pickUp = pickUp)
        val created = mockMvc.post("/projects/$PROJECT/appointments") {
            withToken()
            json = CreateAppointmentsRequest(listOf(request))
        }.andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().single()

        val appointment = unpaidWorkAppointmentRepository.findById(created.id).orElseThrow()
        assertThat(appointment.pickUpLocation?.code).isEqualTo(pickUp.location?.code)
        assertThat(appointment.pickUpTime).isEqualTo(pickUp.time)
    }

    @Test
    fun `can create appointment with null pickup`() {
        val request = TestData.createAppointment().copy(pickUp = null)
        val created = mockMvc.post("/projects/$PROJECT/appointments") {
            withToken()
            json = CreateAppointmentsRequest(listOf(request))
        }.andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().single()

        val appointment = unpaidWorkAppointmentRepository.findById(created.id).orElseThrow()
        assertThat(appointment.pickUpLocation?.code).isNull()
        assertThat(appointment.pickUpTime).isNull()
    }

    @Test
    fun `attempt to create appointment with invalid project code`() {
        mockMvc
            .post("/projects/DOESNOTEXIST/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(TestData.createAppointment()))
            }
            .andExpect { status { isNotFound() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("UnpaidWorkProject with code of DOESNOTEXIST not found")
            }
    }

    @Test
    fun `attempt to create appointment with invalid CRN`() {
        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(TestData.createAppointment().copy(crn = "INVALID")))
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Validation failure")
                assertThat(it.fields!![0].field).isEqualTo("appointments[0].crn")
            }
    }

    @Test
    fun `attempt to create appointment with invalid event number`() {
        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(TestData.createAppointment().copy(eventNumber = -1)))
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Validation failure")
                assertThat(it.fields!![0].field).isEqualTo("appointments[0].eventNumber")
            }
    }

    @Test
    fun `attempt to create appointment with incorrect event number`() {
        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(TestData.createAppointment().copy(eventNumber = 99)))
            }
            .andExpect { status { isNotFound() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Event 99 not found for Z000001")
            }
    }

    @Test
    fun `attempt to create appointment with invalid staff code`() {
        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(
                    listOf(
                        TestData.createAppointment(),
                        TestData.createAppointment().copy(supervisor = Code("INVALID1")),
                        TestData.createAppointment().copy(supervisor = Code("INVALID2")),
                    )
                )
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Invalid Staff: [INVALID1, INVALID2]")
            }
    }

    @Test
    fun `attempt to create appointment with invalid location code`() {
        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(
                    listOf(
                        TestData.createAppointment()
                            .copy(pickUp = CreateAppointmentPickUpData(LocalTime.of(8, 0), Code("INVALID")))
                    )
                )
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Invalid OfficeLocation: [INVALID]")
            }
    }

    @Test
    fun `attempt to create appointment in the past without an outcome`() {
        val request = TestData.createAppointment().copy(date = LocalDate.now().minusDays(1))
        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Outcome must be provided when creating an appointment in the past")
            }
    }

    @Test
    fun `attempt to create appointment on an unavailable project day`() {
        val project = UPWGenerator.UPW_PROJECT_2 // project with availability on Mondays

        mockMvc
            .post("/projects/${project.code}/appointments") {
                withToken()
                json = CreateAppointmentsRequest(
                    listOf(
                        TestData.createAppointmentWithOutcome().copy(date = LocalDate.of(2026, 1, 1)) // Thursday
                    )
                )
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Project is not available on the following day: 2026-01-01 (THURSDAY). Available days: [MONDAY]")
            }
    }

    @Test
    fun `attempt to create appointment after project completion date`() {
        val project = UPWGenerator.COMPLETED_UPW_PROJECT

        mockMvc
            .post("/projects/${project.code}/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(TestData.createAppointment()))
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).contains("Appointment cannot be scheduled after the project completion date")
            }
    }

    @Test
    fun `attempt to create appointment before sentence date`() {
        val request = TestData.createAppointmentWithOutcome().copy(
            date = UPWGenerator.DISPOSAL_3.date.minusDays(1)
        )

        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).contains("Appointment date must be on or after sentence date")
            }
    }

    @Test
    fun `request-specific project must be available on appointment date`() {
        val invalidDate = LocalDate.of(2026, 1, 4) // SUNDAY
        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(
                    listOf(
                        TestData.createAppointmentWithOutcome().copy(
                            date = invalidDate,
                            project = Code(UPWGenerator.UPW_PROJECT_2.code)
                        )
                    )
                )
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Project is not available on the following day: 2026-01-04 (SUNDAY). Available days: [MONDAY]")
            }
    }

    @Test
    fun `create future appointments without an outcome`() {
        val request = CreateAppointmentsRequest(
            appointments = List(10) { TestData.createAppointment().copy(reference = UUID(0, it.toLong())) }
        )

        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = request
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(10) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().map { it.id }

        unpaidWorkAppointmentRepository.findById(created.first()).get().also {
            assertThat(it.date).isEqualTo(LocalDate.now().plusDays(1))
            assertThat(it.startTime).isEqualTo(LocalTime.of(12, 0))
            assertThat(it.endTime).isEqualTo(LocalTime.of(18, 0))
            assertThat(it.minutesOffered).isEqualTo(360)
            assertThat(it.project.code).isEqualTo(PROJECT)
            assertThat(it.allocation?.id).isEqualTo(UPWGenerator.DEFAULT_UPW_ALLOCATION.id)
            assertThat(it.notes).isEqualTo("testing")

            assertThat(it.contact.externalReference).isEqualTo("urn:uk:gov:hmpps:community-payback:appointment:00000000-0000-0000-0000-000000000000")
            assertThat(it.contact.date).isEqualTo(LocalDate.now().plusDays(1))
            assertThat(it.contact.startTime).isEqualTo(LocalTime.of(12, 0))
            assertThat(it.contact.endTime).isEqualTo(LocalTime.of(18, 0))
            assertThat(it.contact.staff.code).isEqualTo(StaffGenerator.DEFAULT_STAFF.code)
            assertThat(it.contact.team.code).isEqualTo(UPW_PROJECT_3.team.code)
            assertThat(it.contact.notes).isEqualTo("testing")
        }
    }

    @Test
    fun `creating an appointment in the past with an outcome is allowed`() {
        val request = TestData.createAppointmentWithOutcome().copy(
            date = LocalDate.now().minusDays(1),
            minutesCredited = 0L
        )

        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(1) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()

        assertThat(created.reference).isEqualTo(request.reference)

        unpaidWorkAppointmentRepository.findById(created.id).get().also {
            assertThat(it.date).isEqualTo(LocalDate.now().minusDays(1))
            assertThat(it.outcomeId).isEqualTo(ReferenceDataGenerator.ATTENDED_COMPLIED_CONTACT_OUTCOME.id)
            assertThat(it.workQuality?.code).isEqualTo(WorkQuality.SATISFACTORY.code)
            assertThat(it.behaviour?.code).isEqualTo(Behaviour.EXCELLENT.code)
            assertThat(it.hiVisWorn).isTrue
            assertThat(it.workedIntensively).isFalse
            assertThat(it.attended).isTrue
            assertThat(it.complied).isTrue

            assertThat(it.contact.externalReference).isEqualTo("urn:uk:gov:hmpps:community-payback:appointment:${request.reference}")
            assertThat(it.contact.date).isEqualTo(LocalDate.now().minusDays(1))
            assertThat(it.contact.outcome?.code).isEqualTo(ReferenceDataGenerator.ATTENDED_COMPLIED_CONTACT_OUTCOME.code)
            assertThat(it.contact.attended).isTrue
            assertThat(it.contact.complied).isTrue
        }
    }

    @Test
    fun `create an appointment in the past with a non-compliant outcome`() {
        val request = TestData.createAppointmentWithOutcome().copy(
            date = LocalDate.now().minusDays(1),
            outcome = Code(ReferenceDataGenerator.FAILED_TO_ATTEND_CONTACT_OUTCOME.code),
            minutesCredited = 0L
        )

        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(1) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()

        assertThat(created.reference).isEqualTo(request.reference)

        val contactId = unpaidWorkAppointmentRepository.findById(created.id).get().let {
            assertThat(it.outcomeId).isEqualTo(ReferenceDataGenerator.FAILED_TO_ATTEND_CONTACT_OUTCOME.id)
            assertThat(it.contact.outcome?.code).isEqualTo(ReferenceDataGenerator.FAILED_TO_ATTEND_CONTACT_OUTCOME.code)
            assertThat(it.contact.attended).isFalse
            assertThat(it.contact.complied).isFalse
            it.contact.id
        }
        enforcementRepository.findAll().single { it.contact.id == contactId }.also {
            assertThat(it.action.code).isEqualTo(ReferenceDataGenerator.ROM_ENFORCEMENT_ACTION.code)
        }
    }

    @Test
    fun `creating an appointment with the alert flag creates an alert contact`() {
        val request = TestData.createAppointment().copy(alertActive = true)

        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(1) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()

        assertThat(created.reference).isEqualTo(request.reference)

        val upwAppointment = unpaidWorkAppointmentRepository.findById(created.id).get()
        assertThat(upwAppointment.contact.alertActive).isTrue
        val alert = contactAlertRepository.findByContactId(upwAppointment.contact.id)
        assertThat(alert).isNotNull
        assertThat(alert!!.contactTypeId).isEqualTo(ReferenceDataGenerator.UPW_APPOINTMENT_TYPE.id)
        assertThat(alert.personId).isEqualTo(PersonGenerator.DEFAULT_PERSON.id)
        assertThat(alert.personManagerId).isEqualTo(PersonGenerator.DEFAULT_PERSON_MANAGER.id)
        assertThat(alert.staffId).isEqualTo(StaffGenerator.DEFAULT_STAFF.id)
        assertThat(alert.teamId).isEqualTo(TeamGenerator.DEFAULT_UPW_TEAM.id)
    }

    @Test
    fun `creating an appointment with a non-complied outcome increments the failure-to-comply count`() {
        eventRepository.getByPersonAndEventNumber(PersonGenerator.DEFAULT_PERSON.id, UPWGenerator.EVENT_3.number).also {
            assertThat(it.ftcCount).isEqualTo(0)
        }
        val request = TestData.createAppointmentWithOutcome().copy(
            outcome = Code(ReferenceDataGenerator.FAILED_TO_ATTEND_CONTACT_OUTCOME.code)
        )

        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(1) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>()

        entityManager.flush()
        entityManager.clear()

        eventRepository.getByPersonAndEventNumber(PersonGenerator.DEFAULT_PERSON.id, UPWGenerator.EVENT_3.number).also {
            assertThat(it.ftcCount).isEqualTo(1)
        }
    }

    @Test
    fun `creating an appointment with out a supervisor defaults to unallocated`() {
        val request = TestData.createAppointmentWithOutcome().copy(
            supervisor = null,
            minutesCredited = 0L
        )

        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(1) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()

        assertThat(created.reference).isEqualTo(request.reference)

        unpaidWorkAppointmentRepository.findById(created.id).get().also {
            assertThat(it.contact.staff.code).isEqualTo(StaffGenerator.UNALLOCATED_STAFF.code)
        }
    }

    @Test
    fun `creating appointment with a status code of 'WK' and hours all worked changes to 'HC'`() {
        val request = TestData.createAppointmentWithStatus()
        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()
        val actualStatus = unpaidWorkAppointmentRepository.findById(created.id).get().details.status?.code
        assertThat(actualStatus).isEqualTo("HC")
    }

    @Test
    fun `creating appointment with a null status code and hours all worked changes to 'HC'`() {
        val request = TestData.createAppointmentWithOutcome()
        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()
        val actualStatus = unpaidWorkAppointmentRepository.findById(created.id).get().details.status?.code
        assertThat(actualStatus).isEqualTo("HC")
    }

    @Test
    fun `creating appointment with a status code of 'Unallocated' and hours not all worked changes to 'WK'`() {
        val request = TestData.createAppointmentWithStatusUnallocated()
        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()
        val actualStatus = unpaidWorkAppointmentRepository.findById(created.id).get().details.status?.code
        assertThat(actualStatus).isEqualTo("WK")
    }

    @Test
    fun `creating an appointment with a supervisor team sets the team`() {
        val request = TestData.createAppointment().copy(
            supervisorTeam = Code(TeamGenerator.SECOND_UPW_TEAM.code)
        )

        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(1) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()

        unpaidWorkAppointmentRepository.findById(created.id).get().also {
            assertThat(it.team.code).isEqualTo(TeamGenerator.SECOND_UPW_TEAM.code)
            assertThat(it.contact.team.code).isEqualTo(TeamGenerator.SECOND_UPW_TEAM.code)
        }
    }

    @Test
    fun `creating an appointment without a supervisor team defaults to project team`() {
        val request = TestData.createAppointment().copy(supervisorTeam = null)

        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(1) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()

        unpaidWorkAppointmentRepository.findById(created.id).get().also {
            assertThat(it.team.code).isEqualTo(UPW_PROJECT_3.team.code)
            assertThat(it.contact.team.code).isEqualTo(UPW_PROJECT_3.team.code)
        }
    }

    @Test
    fun `creating an appointment with an invalid supervisor team returns an error`() {
        val request = TestData.createAppointment().copy(supervisorTeam = Code("INVALID"))

        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Invalid Team: [INVALID]")
            }
    }

    @Test
    fun `creating an appointment with a different project sets the project`() {
        val alternateProject = UPWGenerator.UPW_PROJECT_2
        val availableDate = generateSequence(LocalDate.now().plusDays(1)) { it.plusDays(1) }
            .first { it.dayOfWeek == DayOfWeek.MONDAY }

        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(
                    listOf(
                        TestData.createAppointment().copy(
                            date = availableDate,
                            project = Code(alternateProject.code)
                        )
                    )
                )
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(1) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()

        unpaidWorkAppointmentRepository.findById(created.id).get().also {
            assertThat(it.project.code).isEqualTo(alternateProject.code)
        }
    }

    @Test
    fun `creating an appointment without a project defaults to the url project`() {
        val request = TestData.createAppointment().copy(project = null)

        val created = mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isOk() } }
            .andExpect { content { jsonPath("size()") { value(1) } } }
            .andReturn().response.contentAsJson<List<CreatedAppointment>>().first()

        unpaidWorkAppointmentRepository.findById(created.id).get().also {
            assertThat(it.project.code).isEqualTo(PROJECT)
        }
    }

    @Test
    fun `creating an appointment with an invalid project code returns an error`() {
        val request = TestData.createAppointment().copy(project = Code("INVALID"))

        mockMvc
            .post("/projects/$PROJECT/appointments") {
                withToken()
                json = CreateAppointmentsRequest(listOf(request))
            }
            .andExpect { status { isBadRequest() } }
            .andReturn().response.contentAsJson<ErrorResponse>().also {
                assertThat(it.message).isEqualTo("Invalid UnpaidWorkProject: [INVALID]")
            }
    }
}