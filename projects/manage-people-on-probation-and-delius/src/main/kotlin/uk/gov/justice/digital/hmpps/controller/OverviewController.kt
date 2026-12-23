package uk.gov.justice.digital.hmpps.controller

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.service.overview.OverviewService

@RestController
@PreAuthorize("hasAnyRole('PROBATION_API__MANAGE_A_SUPERVISION__CASE_DETAIL','PROBATION_API__MPOP__CASE_DETAIL')")
class OverviewController(
    private val overviewService: OverviewService,
) {
    @GetMapping("/case/{crn}/overview")
    fun getOverview(@PathVariable crn: String) = overviewService.getOverview(crn)
}