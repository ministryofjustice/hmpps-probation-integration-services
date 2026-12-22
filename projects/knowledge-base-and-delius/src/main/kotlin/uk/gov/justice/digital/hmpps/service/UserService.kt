package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.entity.staff.LocalAdminUnit
import uk.gov.justice.digital.hmpps.entity.staff.ProbationDeliveryUnit
import uk.gov.justice.digital.hmpps.entity.staff.Staff
import uk.gov.justice.digital.hmpps.entity.staff.Team
import uk.gov.justice.digital.hmpps.entity.staff.User
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy
import uk.gov.justice.digital.hmpps.model.*
import uk.gov.justice.digital.hmpps.repository.UserRepository
import kotlin.String
import kotlin.collections.map

@Service
class UserService(private val userRepository: UserRepository) {
    fun getUser(username: String) = userRepository.getByUsername(username).toResponse()

    private fun User.toResponse() = User(staff.orNotFoundBy("username", username).toResponse())
    private fun Staff.toResponse() = Staff(code, teams.map { it.toResponse() })
    private fun Team.toResponse() = Team(code, description, localAdminUnit.toResponse())
    private fun LocalAdminUnit.toResponse() = LocalAdminUnit(code, description, probationDeliveryUnit.toResponse())
    private fun ProbationDeliveryUnit.toResponse() =
        ProbationDeliveryUnit(code, description, Provider(provider.code, provider.description))
}
