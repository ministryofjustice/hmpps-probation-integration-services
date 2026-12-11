package uk.gov.justice.digital.hmpps.controller

import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import uk.gov.justice.digital.hmpps.model.CreateAppointmentsRequest
import uk.gov.justice.digital.hmpps.model.CreateProjectsRequest
import uk.gov.justice.digital.hmpps.model.UpdateAppointmentRequest
import uk.gov.justice.digital.hmpps.model.UpdateAppointmentsRequest
import uk.gov.justice.digital.hmpps.service.CommunityPaybackAppointmentsService
import uk.gov.justice.digital.hmpps.service.ProjectService
import java.time.LocalDate
import uk.gov.justice.digital.hmpps.model.UpdateAppointmentExternalReferenceRequest

@Validated
@RestController
@RequestMapping("/projects")
@PreAuthorize("hasRole('PROBATION_API__COMMUNITY_PAYBACK__CASE_DETAIL')")
class ProjectsController(
    private val projectService: ProjectService,
    private val communityPaybackAppointmentsService: CommunityPaybackAppointmentsService,
) {
    @GetMapping(value = ["/{projectCode}"])
    fun getProject(@PathVariable projectCode: String) = projectService.getProject(projectCode)

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createProjects(@Valid @RequestBody request: CreateProjectsRequest) = projectService.createProjects(request)

    @GetMapping(value = ["/{projectCode}/appointments/{appointmentId}"])
    fun getAppointment(
        @PathVariable projectCode: String,
        @PathVariable appointmentId: Long,
        @RequestParam username: String
    ) = communityPaybackAppointmentsService.getAppointment(projectCode, appointmentId, username)

    @GetMapping(value = ["/{projectCode}/appointments"])
    fun getSession(
        @PathVariable projectCode: String,
        @RequestParam date: LocalDate,
        @RequestParam username: String
    ) = communityPaybackAppointmentsService.getSession(projectCode, date, username)

    @PutMapping(value = ["/{projectCode}/appointments/{appointmentId}"])
    fun updateAppointment(
        @PathVariable projectCode: String,
        @PathVariable appointmentId: Long,
        @RequestBody appointmentOutcome: UpdateAppointmentRequest
    ) = communityPaybackAppointmentsService.updateAppointment(projectCode, appointmentId, appointmentOutcome)

    @PutMapping(value = ["/{projectCode}/appointments"])
    fun updateAppointments(
        @PathVariable projectCode: String,
        @Valid @RequestBody request: UpdateAppointmentsRequest
    ) = communityPaybackAppointmentsService.updateAppointments(projectCode, request)

    @PostMapping(value = ["/{projectCode}/appointments"])
    fun createAppointments(
        @PathVariable projectCode: String,
        @Valid @RequestBody request: CreateAppointmentsRequest
    ) = communityPaybackAppointmentsService.createAppointments(projectCode, request)

    @PutMapping("/{projectCode}/appointments/{appointmentId}/reference")
    fun setAppointmentReference(
        @PathVariable projectCode: String,
        @PathVariable appointmentId: Long,
        @RequestBody appointmentRequest: UpdateAppointmentExternalReferenceRequest
    ) = communityPaybackAppointmentsService.setAppointmentReference(
        projectCode,
        appointmentId,
        appointmentRequest.reference
    )
}