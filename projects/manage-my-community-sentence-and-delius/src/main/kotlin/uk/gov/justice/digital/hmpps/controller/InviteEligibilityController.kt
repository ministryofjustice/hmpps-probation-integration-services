package uk.gov.justice.digital.hmpps.controller

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.service.InviteEligibilityService

@RestController
@PreAuthorize("hasRole('PROBATION_API__MANAGE_MY_COMMUNITY_SENTENCE__PERSONAL_DETAILS')")
class InviteEligibilityController(private val inviteEligibilityService: InviteEligibilityService) {
    @GetMapping("/case/{crn}/invite-eligibility")
    fun getInviteEligibility(@PathVariable crn: String) = inviteEligibilityService.getEligibility(crn)
}
