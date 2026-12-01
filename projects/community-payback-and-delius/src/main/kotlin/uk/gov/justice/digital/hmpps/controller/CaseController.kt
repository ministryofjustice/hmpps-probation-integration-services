package uk.gov.justice.digital.hmpps.controller

import io.swagger.v3.oas.annotations.Parameter
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.service.CaseScheduleService
import uk.gov.justice.digital.hmpps.service.CaseSummaryService
import uk.gov.justice.digital.hmpps.service.RegistrationService

@RestController
@RequestMapping("/case")
@PreAuthorize("hasRole('PROBATION_API__COMMUNITY_PAYBACK__CASE_DETAIL')")
class CaseController(
    private val caseScheduleService: CaseScheduleService,
    private val caseSummaryService: CaseSummaryService,
    private val registrationService: RegistrationService,
) {
    @GetMapping("/{crn}/event/{eventNumber}/appointments/schedule")
    fun getSchedule(
        @PathVariable crn: String,
        @PathVariable eventNumber: String
    ) = caseScheduleService.getSchedule(crn, eventNumber)

    @GetMapping("/{crn}/summary")
    fun getSummary(
        @PathVariable crn: String,
        @Parameter(description = "If username isn't provided the LAO status cannot be determined and currentExclusion/currentRestriction will always be returned as true")
        @RequestParam username: String?
    ) = caseSummaryService.getSummaryForCase(crn, username)

    @GetMapping("/{crn}/registrations")
    fun getRegistrations(
        @PathVariable crn: String,
    ) = registrationService.getRegistrations(crn)

    @GetMapping("/{crn}/personal-circumstances")
    fun getPersonalCircumstances(
        @PathVariable crn: String,
        @RequestParam(required = false, defaultValue = "false") activeOnly: Boolean
    ) = caseSummaryService.getPersonalCircumstances(crn, activeOnly)

    @GetMapping("/{crn}/disabilities")
    fun getDisabilities(
        @PathVariable crn: String,
    ) = caseSummaryService.getDisabilities(crn)
}
