package uk.gov.justice.digital.hmpps.controller

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.model.User
import uk.gov.justice.digital.hmpps.service.UserService

@RestController
@PreAuthorize("hasRole('PROBATION_API__KNOWLEDGE_BASE__RO')")
class UserController(private val userService: UserService) {
    @GetMapping("/user/{username}")
    fun getUser(@PathVariable username: String): User = userService.getUser(username)
}
