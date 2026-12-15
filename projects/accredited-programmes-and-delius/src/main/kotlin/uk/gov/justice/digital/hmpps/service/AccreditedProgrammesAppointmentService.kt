package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.appointments.model.Appointment
import uk.gov.justice.digital.hmpps.appointments.model.CreateAppointment
import uk.gov.justice.digital.hmpps.appointments.model.ReferencedEntities
import uk.gov.justice.digital.hmpps.appointments.model.UpdateAppointment.*
import uk.gov.justice.digital.hmpps.appointments.service.AppointmentService
import uk.gov.justice.digital.hmpps.entity.contact.Contact
import uk.gov.justice.digital.hmpps.entity.contact.ContactType
import uk.gov.justice.digital.hmpps.model.*
import uk.gov.justice.digital.hmpps.repository.ContactRepository
import uk.gov.justice.digital.hmpps.repository.LicenceConditionRepository
import uk.gov.justice.digital.hmpps.repository.RequirementRepository
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService

@Transactional
@Service
class AccreditedProgrammesAppointmentService(
    private val licenceConditionRepository: LicenceConditionRepository,
    private val requirementRepository: RequirementRepository,
    private val contactRepository: ContactRepository,
    private val appointmentService: AppointmentService,
    private val telemetryService: TelemetryService,
) {
    fun getAppointments(request: GetAppointmentsRequest) = with(request) {
        require(toDate == null || fromDate == null || toDate >= fromDate) { "toDate cannot be before fromDate" }
        require(requirementIds.isNotEmpty() || licenceConditionIds.isNotEmpty()) {
            "at least one requirementId or licenceConditionId must be provided"
        }

        GetAppointmentsResponse(
            contactRepository.findAllByComponentIdInDateRange(requirementIds, licenceConditionIds, fromDate, toDate)
                .map { it.asAppointment() }
                .sortedWith(compareBy({ it.crn }, { it.date }, { it.startTime?.toLocalTime() }))
                .groupBy { it.crn }
        )
    }

    fun create(request: CreateAppointmentsRequest) {
        val (threeWay, others) = request.appointments.partition { it.type.code == ContactType.THREE_WAY_MEETING }
        val requirements =
            requirementRepository.getAllByIdIn(others.mapNotNull { it.requirementId }) +
                requirementRepository.getAllByIdInIncludingTerminated(threeWay.mapNotNull { it.requirementId })
        val licenceConditions =
            licenceConditionRepository.getAllByIdIn(others.mapNotNull { it.licenceConditionId }) +
                licenceConditionRepository.getAllByIdInIncludingTerminated(threeWay.mapNotNull { it.licenceConditionId })
        with(request.appointments) {
            val requirements = requirementRepository.getAllByIdIn(mapNotNull { it.requirementId })
            val licenceConditions = licenceConditionRepository.getAllByIdIn(mapNotNull { it.licenceConditionId })

            appointmentService.bulkCreate(map { request ->
                val component = requireNotNull(
                    requirements[request.requirementId] ?: licenceConditions[request.licenceConditionId]
                ) { "Either requirementId or licenceConditionId must be provided" }

                CreateAppointment(
                    reference = "${Contact.REFERENCE_PREFIX}${request.reference}",
                    typeCode = request.type.code,
                    relatedTo = ReferencedEntities(
                        crn = component.disposal.event.person.crn,
                        personId = component.disposal.event.person.id,
                        eventId = component.disposal.event.id,
                        requirementId = request.requirementId,
                        licenceConditionId = request.licenceConditionId
                    ),
                    date = request.date,
                    startTime = request.startTime,
                    endTime = request.endTime,
                    outcomeCode = request.outcome?.code,
                    locationCode = request.location?.code,
                    staffCode = request.staff.code,
                    teamCode = request.team.code,
                    notes = request.notes,
                    sensitive = request.sensitive,
                    description = request.description,
                    allowConflicts = true,
                    allowMissingOutcomeInThePast = true,
                )
            }).onEach { telemetryService.trackEvent("AppointmentCreated", it.telemetry()) }
        }
    }

    fun update(request: UpdateAppointmentsRequest) {
        appointmentService.bulkUpdate(request.appointments) {
            reference = { "${Contact.REFERENCE_PREFIX}${it.reference}" }
            amendDateTime = {
                Schedule(
                    it.date, it.startTime, it.endTime,
                    allowConflicts = true,
                    allowRescheduleWithOutcome = true
                )
            }
            reassign = { Assignee(it.staff.code, it.team.code, it.location?.code) }
            applyOutcome = { Outcome(it.outcome?.code, allowMissingOutcomeInThePast = true, allowChanges = true) }
            appendNotes = { it.notes }
            updateDescription = { it.description }
            flagAs = { copy(sensitive = it.sensitive) }
        }.onEach { telemetryService.trackEvent("AppointmentUpdated", it.telemetry()) }
    }

    fun delete(request: DeleteAppointmentsRequest) =
        appointmentService.bulkDelete(request.appointments.map { "${Contact.REFERENCE_PREFIX}${it.reference}" })
            .onEach { telemetryService.trackEvent("AppointmentDeleted", it.telemetry()) }

    private fun Contact.asAppointment() = AppointmentResponse(
        id = id,
        reference = externalReference?.removePrefix(Contact.REFERENCE_PREFIX),
        crn = person.crn,
        requirementId = requirement?.id,
        licenceConditionId = licenceCondition?.id,
        date = date,
        startTime = startTime,
        endTime = endTime,
        createdAt = createdDatetime,
        updatedAt = lastUpdatedDatetime,
        type = CodedValue(type.code, type.description),
        outcome = outcome?.let { AppointmentOutcome(it.code, it.description, it.attended, it.complied) },
        location = location?.let { CodedValue(it.code, it.description) },
        staff = staff.toProbationPractitioner { null },
        team = team.toCodedValue(),
        notes = notes,
        sensitive = sensitive
    )

    private fun Appointment.telemetry() = mapOf(
        "crn" to relatedTo.crn,
        "type" to if (relatedTo.requirementId == null) "LicenceCondition" else "Requirement",
        "contactId" to id.toString(),
        "componentId" to (relatedTo.requirementId ?: relatedTo.licenceConditionId).toString(),
        "typeCode" to typeCode,
        "outcomeCode" to outcomeCode,
    )
}

inline fun <reified T> Map<String, T>.reportMissing(codes: Set<String>) = also {
    val missing = codes - keys
    require(missing.isEmpty()) { "Invalid ${T::class.simpleName} codes: $missing" }
}

inline fun <reified T> Map<Long, T>.reportMissingIds(ids: Set<Long>) = also {
    val missing = ids - keys
    require(missing.isEmpty()) { "Invalid ${T::class.simpleName} IDs: $missing" }
}
