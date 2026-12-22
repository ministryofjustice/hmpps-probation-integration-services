package uk.gov.justice.digital.hmpps.repository

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.staff.User
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy

interface UserRepository : JpaRepository<User, Long> {
    @EntityGraph(attributePaths = ["staff.teams.localAdminUnit.probationDeliveryUnit.provider"])
    fun findByUsernameIgnoreCase(username: String): User?

    fun getByUsername(username: String): User = findByUsernameIgnoreCase(username).orNotFoundBy("username", username)
}
