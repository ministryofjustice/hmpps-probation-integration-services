package uk.gov.justice.digital.hmpps.service

import org.springframework.data.domain.Pageable
import org.springframework.data.web.PagedModel
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.appointments.model.CreateAppointment
import uk.gov.justice.digital.hmpps.appointments.model.ReferencedEntities
import uk.gov.justice.digital.hmpps.appointments.service.AppointmentService
import uk.gov.justice.digital.hmpps.datetime.EuropeLondon
import uk.gov.justice.digital.hmpps.entity.*
import uk.gov.justice.digital.hmpps.entity.contact.ContactOutcomeRepository
import uk.gov.justice.digital.hmpps.entity.contact.ContactRepository
import uk.gov.justice.digital.hmpps.entity.contact.ContactType
import uk.gov.justice.digital.hmpps.entity.contact.toCodeDescription
import uk.gov.justice.digital.hmpps.entity.sentence.EventRepository
import uk.gov.justice.digital.hmpps.entity.staff.OfficeLocationRepository
import uk.gov.justice.digital.hmpps.entity.staff.RequirementManagerRepository
import uk.gov.justice.digital.hmpps.entity.staff.StaffRepository
import uk.gov.justice.digital.hmpps.entity.staff.TeamRepository
import uk.gov.justice.digital.hmpps.entity.staff.toModel
import uk.gov.justice.digital.hmpps.entity.staff.toSupervisor
import uk.gov.justice.digital.hmpps.entity.unpaidwork.*
import uk.gov.justice.digital.hmpps.entity.unpaidwork.UnpaidWorkDetails
import uk.gov.justice.digital.hmpps.exception.ConflictException
import uk.gov.justice.digital.hmpps.exception.NotFoundException
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy
import uk.gov.justice.digital.hmpps.model.*
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.*

@Service
@Transactional
class CommunityPaybackAppointmentsService(
    private val unpaidWorkProjectRepository: UnpaidWorkProjectRepository,
    private val unpaidWorkAppointmentRepository: UnpaidWorkAppointmentRepository,
    private val createUnpaidWorkAppointmentRepository: CreateUnpaidWorkAppointmentRepository,
    private val contactOutcomeRepository: ContactOutcomeRepository,
    private val referenceDataRepository: ReferenceDataRepository,
    private val staffRepository: StaffRepository,
    private val userAccessService: UserAccessService,
    private val appointmentService: AppointmentService,
    private val eventRepository: EventRepository,
    private val upwDetailsRepository: UpwDetailsRepository,
    private val officeLocationRepository: OfficeLocationRepository,
    private val teamRepository: TeamRepository,
    private val requirementManagerRepository: RequirementManagerRepository,
    private val contactRepository: ContactRepository,
) {
    fun getAppointment(projectCode: String, appointmentId: Long, username: String): AppointmentResponse {
        val project = unpaidWorkProjectRepository.getByCode(projectCode)
        val appointment = unpaidWorkAppointmentRepository.getAppointment(appointmentId)
        val limitedAccess = userAccessService.caseAccessFor(username, appointment.person.crn)
        val requirementManagers = requirementManagersByDisposal(listOf(appointment))
        val case = appointment.toAppointmentResponseCase(limitedAccess, requirementManagers)

        return AppointmentResponse(
            id = appointmentId,
            reference = appointment.contact.reference(),
            version = UUID(appointment.rowVersion, appointment.contact.rowVersion),
            project = Project(project),
            projectType = CodeName(
                project.projectType.description,
                project.projectType.code
            ),
            case = case,
            event = EventResponse(number = appointment.details.disposal.event.number.toInt()),
            supervisor = appointment.staff.toSupervisor(),
            team = CodeName(
                appointment.team.description,
                appointment.team.code
            ),
            provider = CodeName(
                appointment.team.provider.description,
                appointment.team.provider.code
            ),
            pickUpData = PickUp(
                location = appointment.pickUpLocation?.toPickUpLocation(),
                time = appointment.pickUpTime
            ),
            date = appointment.date,
            startTime = appointment.startTime,
            endTime = appointment.endTime,
            penaltyHours = penaltyTimeToHHmm(appointment.penaltyMinutes),
            minutesCredited = appointment.minutesCredited,
            outcome = appointment.contact.outcome?.toCodeDescription(),
            enforcementAction = appointment.contact.enforcement?.let { enforcement ->
                AppointmentResponseEnforcementAction(
                    code = enforcement.action.code,
                    description = enforcement.action.description,
                    respondBy = enforcement.responseDate,
                )
            },
            hiVisWorn = appointment.hiVisWorn,
            workedIntensively = appointment.workedIntensively,
            workQuality = appointment.workQuality?.let { WorkQuality.of(it.code) },
            behaviour = appointment.behaviour?.let { Behaviour.of(it.code) },
            notes = appointment.contact.notes,
            updatedAt = appointment.lastUpdatedDatetime,
            lastUpdatedBy = appointment.lastUpdatedByUser.username,
            alertActive = appointment.contact.alertActive,
            sensitive = appointment.contact.sensitive,
        )
    }

    fun getAppointments(
        username: String,
        crn: String?,
        eventNumber: String?,
        fromDate: LocalDate?,
        toDate: LocalDate?,
        projectCodes: List<String>?,
        projectTypeCodes: List<String>?,
        outcomeCodes: List<String>?,
        appointmentIds: List<Long>?,
        references: List<String>?,
        pageable: Pageable
    ): PagedModel<AppointmentsResponse> {
        val appointments = unpaidWorkAppointmentRepository.findAppointments(
            crn, eventNumber, fromDate, toDate, projectCodes, projectTypeCodes, outcomeCodes,
            appointmentIds, references?.map { "$REFERENCE_PREFIX$it" }, pageable
        )
        val upwDetailsIds = appointments.map { it.details.id }.distinct()
        val crns = appointments.map { it.person.crn }.distinct()
        val minutes = unpaidWorkAppointmentRepository.getUpwRequiredAndCompletedMinutes(upwDetailsIds)
            .associateBy { it.id }.mapValues { (_, v) -> v.toModel() }
        val limitedAccess = userAccessService.userAccessFor(username, crns).access.associateBy { it.crn }
        val requirementManagers = requirementManagersByDisposal(appointments.content)
        return PagedModel(appointments.map {
            val limitedAccess = limitedAccess.getValue(it.person.crn)
            val outcome = it.contact.outcome
            val daysOverdue = if (outcome == null || it.date < LocalDate.now()) {
                ChronoUnit.DAYS.between(it.date, LocalDate.now())
            } else null
            val projectSummary = ProjectSummary(
                it.project.code,
                it.project.name,
                CodeDescription(it.project.projectType.code, it.project.projectType.description)
            )
            AppointmentsResponse(
                id = it.id,
                date = it.date,
                startTime = it.startTime,
                endTime = it.endTime,
                minutesCredited = it.minutesCredited,
                daysOverdue = daysOverdue,
                case = it.toAppointmentResponseCase(limitedAccess, requirementManagers),
                eventNumber = it.details.disposal.event.number.toInt(),
                project = projectSummary,
                requirementProgress = checkNotNull(minutes[it.details.id]),
                outcome = outcome?.toCodeDescription(),
                notes = it.contact.notes,
                externalReference = it.contact.externalReference?.removePrefix(REFERENCE_PREFIX),
                lastUpdatedBy = it.lastUpdatedByUser.username,
            )
        })
    }

    fun getSession(projectCode: String, date: LocalDate, username: String): SessionResponse {
        val project = unpaidWorkProjectRepository.getByCode(projectCode)
        val appointments =
            unpaidWorkAppointmentRepository.findByDateAndProjectCodeAndDetailsSoftDeletedFalse(date, project.code)
        val upwDetailsIds = appointments.map { it.details.id }.distinct()
        val minutes = unpaidWorkAppointmentRepository.getUpwRequiredAndCompletedMinutes(upwDetailsIds)
            .associateBy { it.id }.mapValues { (_, v) -> v.toModel() }
        val requirementManagers = requirementManagersByDisposal(appointments)

        val appointmentSummaries = appointments.map {
            val limitedAccess = userAccessService.caseAccessFor(username, it.person.crn)

            SessionResponseAppointmentSummary(
                id = it.id,
                case = it.toAppointmentResponseCase(limitedAccess, requirementManagers),
                outcome = it.contact.outcome?.toCodeDescription(),
                requirementProgress = checkNotNull(minutes[it.details.id]),
                lastUpdatedBy = it.lastUpdatedByUser.username
            )
        }

        return SessionResponse(
            project = Project(project),
            appointmentSummaries = appointmentSummaries
        )
    }

    fun createAppointments(
        projectCode: String,
        requests: CreateAppointmentsRequest
    ): List<CreatedAppointment> = with(requests.appointments) {
        val defaultProject = unpaidWorkProjectRepository.getByCode(projectCode)
        val eventIds = eventRepository.getEventIds(map { it.crn to it.eventNumber })
        val upwDetails = upwDetailsRepository.getByEventIdIn(eventIds.values)
        val staff = staffRepository.getByCodeIn(mapNotNull { it.supervisor?.code })
        val teams = teamRepository.getByCodeIn(mapNotNull { it.supervisorTeam?.code })
        val locations = officeLocationRepository.getByCodeIn(mapNotNull { it.pickUp?.location?.code })
        val outcomes = contactOutcomeRepository.getByCodeIn(mapNotNull { it.outcome?.code })
        val workQuality = referenceDataRepository.findByDatasetCode(Dataset.UPW_WORK_QUALITY).associateBy { it.code }
        val behaviour = referenceDataRepository.findByDatasetCode(Dataset.UPW_BEHAVIOUR).associateBy { it.code }
        val projects = unpaidWorkProjectRepository.getByCodeIn(mapNotNull { it.project?.code })
        appointmentService
            .bulkCreate(map { request ->
                val updatedProject =
                    request.project?.let { projects[it.code].orNotFoundBy("code", it.code) } ?: defaultProject
                CreateAppointment(
                    reference = "$REFERENCE_PREFIX${request.reference}",
                    typeCode = ContactType.Code.UNPAID_WORK_APPOINTMENT.value,
                    relatedTo = ReferencedEntities(
                        crn = request.crn,
                        eventId = eventIds[request.crn to request.eventNumber]
                            ?: throw NotFoundException("Event ${request.eventNumber} not found for ${request.crn}")
                    ),
                    date = request.date,
                    startTime = request.startTime,
                    endTime = request.endTime,
                    staffCode = request.supervisor?.code ?: updatedProject.team.unallocatedStaff().code,
                    teamCode = request.supervisorTeam?.code ?: updatedProject.team.code,
                    outcomeCode = request.outcome?.code,
                    notes = request.notes,
                    alert = request.alertActive,
                    sensitive = request.sensitive,
                    allowConflicts = true
                )
            })
            .associateBy { appointment -> single { "$REFERENCE_PREFIX${it.reference}" == appointment.reference } }
            .map { (request, appointment) ->
                val updatedProject =
                    request.project?.let { projects[it.code].orNotFoundBy("code", it.code) } ?: defaultProject
                CreateUnpaidWorkAppointment(
                    contactId = appointment.id,
                    personId = appointment.relatedTo.personId!!,
                    details = appointment.relatedTo.eventId!!.let { upwDetails[it].orNotFoundBy("Event ID", it) },
                    date = request.date,
                    startTime = request.startTime,
                    endTime = request.endTime,
                    pickUpLocation = request.pickUp?.location?.code
                        ?.let { code -> locations[code].orNotFoundBy("code", code) },
                    pickUpTime = request.pickUp?.time,
                    staff = request.supervisor?.code?.let { staff[it].orNotFoundBy("code", it) }
                        ?: updatedProject.team.unallocatedStaff(),
                    team = request.supervisorTeam?.code?.let { teams[it].orNotFoundBy("code", it) }
                        ?: updatedProject.team,
                    project = updatedProject.requireAvailabilityOnDate(request.date),
                    minutesOffered = request.minutesOffered
                        ?: ChronoUnit.MINUTES.between(request.startTime, request.endTime),
                    minutesCredited = request.minutesCredited,
                    penaltyMinutes = request.penaltyMinutes,
                    hiVisWorn = request.hiVisWorn,
                    workedIntensively = request.workedIntensively,
                    workQuality = request.workQuality?.let { workQuality[it.code].orNotFoundBy("code", it.code) },
                    behaviour = request.behaviour?.let { behaviour[it.code].orNotFoundBy("code", it.code) },
                    outcomeId = request.outcome?.let { outcomes[it.code].orNotFoundBy("code", it.code).id },
                    attended = appointment.attended,
                    complied = appointment.complied,
                    allocationId = request.allocationId,
                    notes = appointment.notes,
                    reference = request.reference
                ).requireDateAfterSentenceDate()
            }
            .also(createUnpaidWorkAppointmentRepository::saveAll)
            .also { upwDetails.values.onEach { updateStatus(it, allowOverCompletion = true) } }
            .map { CreatedAppointment(id = it.id!!, reference = it.reference!!) }
    }

    fun updateAppointment(
        projectCode: String,
        appointmentId: Long,
        request: UpdateAppointmentRequest
    ) {
        val unpaidWorkAppointment = unpaidWorkAppointmentRepository.getAppointment(appointmentId)
            .requireUnchangedDateAfterOutcome(request.date)
            .validateVersion(request.version)

        require(projectCode == unpaidWorkAppointment.project.code) {
            "Appointment is not for the provided project"
        }

        val updatedProject =
            request.project?.let { unpaidWorkProjectRepository.getByCode(it.code) } ?: unpaidWorkAppointment.project

        val appointment = appointmentService.update(request) {
            id = { unpaidWorkAppointment.contact.id }
            amendDateTime = {
                copy(
                    date = it.date,
                    startTime = it.startTime,
                    endTime = it.endTime,
                    allowConflicts = true,
                    allowRescheduleWithOutcome = true
                )
            }
            applyOutcome = { copy(outcomeCode = it.outcome?.code, allowChanges = true) }
            reassign = { copy(staffCode = it.supervisor.code, teamCode = it.supervisorTeam?.code ?: teamCode) }
            flagAs = { copy(alert = it.alertActive, sensitive = it.sensitive) }
            appendNotes = { it.notes }
        }

        val outcome = request.outcome?.let { contactOutcomeRepository.getByCode(it.code) }
        val updatedTeam =
            request.supervisorTeam?.let { teamRepository.getByCode(it.code) } ?: unpaidWorkAppointment.team
        unpaidWorkAppointment.apply {
            date = request.date
            startTime = request.startTime
            endTime = request.endTime
            staff = staffRepository.getByCode(request.supervisor.code)
            team = updatedTeam
            project = updatedProject.requireAvailabilityOnDate(request.date)
            hiVisWorn = request.hiVisWorn
            workedIntensively = request.workedIntensively
            minutesCredited = request.minutesCredited
            penaltyMinutes = request.penaltyMinutes
            workQuality = request.workQuality?.let { referenceDataRepository.getWorkQuality(it.code) }
            behaviour = request.behaviour?.let { referenceDataRepository.getBehaviour(it.code) }
            outcomeId = outcome?.id
            attended = outcome?.attended
            complied = outcome?.complied
            notes = appointment.notes
            pickUpTime = request.pickUp?.time
            pickUpLocation = request.pickUp?.location?.code?.let { code -> officeLocationRepository.getByCode(code) }
            updateStatus(details, true)
        }.requireDateAfterSentenceDate()
    }

    fun updateAppointments(projectCode: String, requests: UpdateAppointmentsRequest) = with(requests.appointments) {
        require(map { it.appointmentId }.distinct().size == size) { "Duplicate appointment IDs in request" }

        val upwById = unpaidWorkAppointmentRepository.findByIdIn(map { it.appointmentId }).associateBy { it.id }
        val targets = map { item ->
            val upw = upwById[item.appointmentId]
                ?: throw NotFoundException("Unpaid Work Appointment", "id", item.appointmentId)
            require(projectCode == upw.project.code) {
                "Appointment ${item.appointmentId} is not for the provided project"
            }
            upw.requireUnchangedDateAfterOutcome(item.appointment.date)
                .validateVersion(item.appointment.version)
            item to upw
        }

        val projectsByCode = unpaidWorkProjectRepository.getByCodeIn(mapNotNull { it.appointment.project?.code })
        val staffByCode = staffRepository.getByCodeIn(map { it.appointment.supervisor.code })
        val teamsByCode = teamRepository.getByCodeIn(mapNotNull { it.appointment.supervisorTeam?.code })
        val outcomesByCode = contactOutcomeRepository.getByCodeIn(mapNotNull { it.appointment.outcome?.code })
        val locationsByCode = officeLocationRepository.getByCodeIn(mapNotNull { it.appointment.pickUp?.location?.code })
        val workQualityByCode = referenceDataRepository
            .findByDatasetCodeAndCodeIn(Dataset.UPW_WORK_QUALITY, mapNotNull { it.appointment.workQuality?.code })
            .associateBy { it.code }
        val behaviourByCode = referenceDataRepository
            .findByDatasetCodeAndCodeIn(Dataset.UPW_BEHAVIOUR, mapNotNull { it.appointment.behaviour?.code })
            .associateBy { it.code }

        val updatedById = appointmentService.bulkUpdate(this) {
            id = { upwById.getValue(it.appointmentId).contact.id }
            amendDateTime = {
                copy(
                    date = it.appointment.date,
                    startTime = it.appointment.startTime,
                    endTime = it.appointment.endTime,
                    allowConflicts = true,
                    allowRescheduleWithOutcome = true
                )
            }
            applyOutcome = { copy(outcomeCode = it.appointment.outcome?.code, allowChanges = true) }
            reassign = {
                copy(
                    staffCode = it.appointment.supervisor.code,
                    teamCode = it.appointment.supervisorTeam?.code ?: teamCode
                )
            }
            flagAs = { copy(alert = it.appointment.alertActive, sensitive = it.appointment.sensitive) }
            appendNotes = { it.appointment.notes }
        }.associateBy { it.id }

        targets.forEach { (item, upw) ->
            val request = item.appointment
            val outcome = request.outcome?.let { outcomesByCode[it.code].orNotFoundBy("code", it.code) }
            val updatedProject = request.project?.let { projectsByCode[it.code].orNotFoundBy("code", it.code) }
                ?: upw.project
            upw.apply {
                date = request.date
                startTime = request.startTime
                endTime = request.endTime
                staff = staffByCode[request.supervisor.code].orNotFoundBy("code", request.supervisor.code)
                team = request.supervisorTeam?.code?.let { teamsByCode[it].orNotFoundBy("code", it) } ?: team
                project = updatedProject.requireAvailabilityOnDate(request.date)
                hiVisWorn = request.hiVisWorn
                workedIntensively = request.workedIntensively
                minutesCredited = request.minutesCredited
                penaltyMinutes = request.penaltyMinutes
                workQuality = request.workQuality?.let { workQualityByCode[it.code].orNotFoundBy("code", it.code) }
                behaviour = request.behaviour?.let { behaviourByCode[it.code].orNotFoundBy("code", it.code) }
                outcomeId = outcome?.id
                attended = outcome?.attended
                complied = outcome?.complied
                notes = updatedById.getValue(contact.id).notes
                pickUpTime = request.pickUp?.time
                pickUpLocation = request.pickUp?.location?.code
                    ?.let { code -> locationsByCode[code].orNotFoundBy("code", code) }
            }.requireDateAfterSentenceDate()
        }

        targets.map { (_, upw) -> upw.details }.distinct().forEach { updateStatus(it, allowOverCompletion = true) }
    }

    fun updateStatus(details: UnpaidWorkDetails, allowOverCompletion: Boolean = false) {
        val upwMinutesDtos = unpaidWorkAppointmentRepository
            .getUpwRequiredAndCompletedMinutes(listOf(details.id))
        val progress = RequirementProgress(
            requiredMinutes = upwMinutesDtos.sumOf { it.requiredMinutes },
            completedMinutes = upwMinutesDtos.sumOf { it.completedMinutes },
            adjustments = upwMinutesDtos.sumOf { it.positiveAdjustments - it.negativeAdjustments }
        )
        val remainingMinutes = progress.requiredMinutes + progress.adjustments - progress.completedMinutes

        require(remainingMinutes >= 0 || allowOverCompletion) {

            "Adjustment/Appointment would result in negative remaining unpaid work minutes. ($remainingMinutes)"
        }

        val currentStatus = details.status?.code
        /*
        if remaining minutes are 0 or less, then add the completed status 'HC'
        if the current status is null or 'UN' (unallocated) then add the status 'WK' (work in progress)
        else if the status is any other value then keep the status as is
         */
        val statusCode = when {
            remainingMinutes <= 0L && currentStatus != "HC" -> "HC"
            remainingMinutes > 0L && currentStatus == "HC" -> "WK"
            currentStatus == null -> "WK"
            currentStatus == "UN" -> "WK"
            else -> return
        }
        upwDetailsRepository.save(details.apply {
            status = referenceDataRepository.getStatus(statusCode)
            statusDate = ZonedDateTime.now()
        })
    }

    private fun requirementManagersByDisposal(
        appointments: Collection<UnpaidWorkAppointment>
    ): Map<Long, List<RequirementManagerModel>> {
        val disposalIds = appointments.map { it.details.disposal.id }.distinct()
        return disposalIds.chunked(500).flatMap { requirementManagerRepository.findForDisposals(it) }
            .groupBy({ it.disposalId }, { it.toModel() })
    }

    private fun UnpaidWorkAppointment.toAppointmentResponseCase(
        limitedAccess: CaseAccess,
        requirementManagers: Map<Long, List<RequirementManagerModel>>,
    ) = Case(
        crn = person.crn,
        name = PersonName(
            forename = person.forename,
            surname = person.surname,
            middleNames = listOfNotNull(person.secondName, person.thirdName)
        ),
        dateOfBirth = person.dateOfBirth,
        currentExclusion = limitedAccess.userExcluded,
        exclusionMessage = limitedAccess.exclusionMessage,
        currentRestriction = limitedAccess.userRestricted,
        restrictionMessage = limitedAccess.restrictionMessage,
        personManager = person.personManager.toModel(),
        requirementManagers = requirementManagers[details.disposal.id].orEmpty()
    )

    private fun penaltyTimeToHHmm(minutes: Long?): String {
        if (minutes == null || minutes == 0L) return "00:00"

        val hours = minutes / 60
        val mins = minutes % 60
        return String.format("%02d:%02d", hours, mins)
    }

    private fun UnpaidWorkAppointment.requireUnchangedDateAfterOutcome(date: LocalDate) = apply {
        require(contact.outcome == null || date == this.date) {
            "Appointment date cannot be changed when an outcome has been recorded"
        }
    }

    private fun UnpaidWorkAppointment.requireDateAfterSentenceDate() = apply {
        require(date >= details.disposal.date) { "Appointment date must be on or after sentence date ($date < ${details.disposal.date})" }
    }

    private fun CreateUnpaidWorkAppointment.requireDateAfterSentenceDate() = apply {
        require(date >= details.disposal.date) { "Appointment date must be on or after sentence date ($date < ${details.disposal.date})" }
    }

    private fun UnpaidWorkAppointment.validateVersion(version: UUID) = validateVersion(version.mostSignificantBits)
        .also { contact.validateVersion(version.leastSignificantBits) }

    private fun <T : Versioned> T.validateVersion(version: Long) = apply {
        if (rowVersion != version) {
            throw ObjectOptimisticLockingFailureException(this::class.java, id!!)
        }
    }

    fun deleteAppointment(reference: UUID) {
        val appt =
            unpaidWorkAppointmentRepository.findByContactExternalReferenceAndContactOutcomeIsNull("$REFERENCE_PREFIX$reference")
        appt?.takeIf { appt -> !appt.contact.softDeleted }
            ?.also {
                require(
                    appt.date.atTime(appt.endTime)
                        .atZone(EuropeLondon)
                        .isAfter(ZonedDateTime.now(EuropeLondon))
                ) { "Cannot delete past-dated appointment" }
            }
            ?.let { appointment ->
                appointmentService.delete("$REFERENCE_PREFIX$reference")
                unpaidWorkAppointmentRepository.deleteById(appointment.id)
                updateStatus(appointment.details, allowOverCompletion = true)
            } ?: throw NotFoundException("Appointment with reference $reference not found")
    }

    fun setAppointmentReference(projectCode: String, id: Long, reference: UUID) {
        val appointment = unpaidWorkAppointmentRepository.getAppointment(id)
        require(projectCode == appointment.project.code) {
            "Appointment is not for the provided project"
        }
        val contact = appointment.contact

        if (contact.externalReference != null) {
            throw ConflictException("Appointment ${appointment.id} already has an external reference set")
        }

        val urn = "$REFERENCE_PREFIX$reference"
        if (unpaidWorkAppointmentRepository.existsByContactExternalReference(urn)) {
            throw ConflictException("Appointment reference $reference is already in use")
        }

        contact.externalReference = urn
        contactRepository.save(contact)
    }

    companion object {
        const val REFERENCE_PREFIX = "urn:uk:gov:hmpps:community-payback:appointment:"
    }
}