package uk.gov.justice.digital.hmpps.model

import jakarta.validation.Valid
import java.time.LocalDate
import java.time.LocalTime
import java.util.*

data class UpdateAppointmentRequest(
    val version: UUID,
    val outcome: Code?,
    val supervisor: Code,
    val supervisorTeam: Code?,
    val project: Code?,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val notes: String?,
    val hiVisWorn: Boolean?,
    val workedIntensively: Boolean?,
    val penaltyMinutes: Long?,
    val minutesCredited: Long?,
    val workQuality: WorkQuality?,
    val behaviour: Behaviour?,
    val sensitive: Boolean?,
    val alertActive: Boolean?,
    val pickUp: CreateAppointmentPickUpData?,
)

data class UpdateAppointmentItem(
    val appointmentId: Long,
    val appointment: UpdateAppointmentRequest,
)

data class UpdateAppointmentsRequest(
    @field:Valid val appointments: List<UpdateAppointmentItem>
)

data class UpdateAppointmentExternalReferenceRequest(
    val reference: UUID
)