package uk.gov.justice.digital.hmpps.appointments

import org.assertj.core.api.Assertions.assertThat
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.put
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.data.generator.UPWGenerator
import uk.gov.justice.digital.hmpps.data.generator.UPWGenerator.UPW_PROJECT_2
import uk.gov.justice.digital.hmpps.entity.contact.ContactRepository
import uk.gov.justice.digital.hmpps.entity.unpaidwork.UnpaidWorkAppointmentRepository
import uk.gov.justice.digital.hmpps.entity.unpaidwork.getAppointment
import uk.gov.justice.digital.hmpps.service.CommunityPaybackAppointmentsService.Companion.REFERENCE_PREFIX
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.json
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken
import java.util.*

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SetAppointmentReferenceIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val unpaidWorkAppointmentRepository: UnpaidWorkAppointmentRepository,
    private val contactRepository: ContactRepository,
) {
    companion object {
        val PROJECT = UPW_PROJECT_2.code
    }

    private fun setExternalReference(appointmentId: Long, value: String?) {
        val contact = unpaidWorkAppointmentRepository.getAppointment(appointmentId).contact
        contact.externalReference = value
        contactRepository.saveAndFlush(contact)
    }

    @Test
    fun `set appointment external reference updates the URN when absent`() {
        val appointmentId = UPWGenerator.UPW_APPOINTMENT_TO_UPDATE[0].id
        setExternalReference(appointmentId, null)
        val newReference = UUID.randomUUID()

        mockMvc.put("/projects/$PROJECT/appointments/$appointmentId/reference") {
            withToken()
            json = mapOf("reference" to newReference)
        }.andExpect { status { isOk() } }

        val updated = unpaidWorkAppointmentRepository.getAppointment(appointmentId)
        assertThat(updated.contact.externalReference).isEqualTo("$REFERENCE_PREFIX$newReference")
    }

    @Test
    fun `set appointment external reference returns 404 when appointment not found`() {
        val missingId = Long.MAX_VALUE
        mockMvc.put("/projects/$PROJECT/appointment/$missingId") {
            withToken()
            json = mapOf("reference" to UUID.randomUUID())
        }.andExpect {
            status { isNotFound() }
            jsonPath("$.message") { containsString("with id of $missingId not found") }
        }
    }

    @Test
    fun `set appointment external reference returns 409 when external reference already set`() {
        val appointmentId = UPWGenerator.UPW_APPOINTMENT_TO_UPDATE[0].id
        setExternalReference(appointmentId, "$REFERENCE_PREFIX${UUID.randomUUID()}")

        mockMvc.put("/projects/$PROJECT/appointments/$appointmentId/reference") {
            withToken()
            json = mapOf("reference" to UUID.randomUUID())
        }.andExpect {
            status { isConflict() }
            jsonPath("$.message") { containsString("already has an external reference set") }
        }
    }

    @Test
    fun `set appointment external reference returns 409 when reference already in use`() {
        val inUseReference = UUID.randomUUID()
        val otherAppointmentId = UPWGenerator.UPW_APPOINTMENT_TO_UPDATE[1].id
        setExternalReference(otherAppointmentId, "$REFERENCE_PREFIX$inUseReference")

        val appointmentId = UPWGenerator.UPW_APPOINTMENT_TO_UPDATE[0].id
        setExternalReference(appointmentId, null)

        mockMvc.put("/projects/$PROJECT/appointments/$appointmentId/reference") {
            withToken()
            json = mapOf("reference" to inUseReference)
        }.andExpect {
            status { isConflict() }
            jsonPath("$.message") { containsString("already in use") }
        }
    }
}