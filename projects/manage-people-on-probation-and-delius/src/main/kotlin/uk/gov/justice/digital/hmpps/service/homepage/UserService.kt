package uk.gov.justice.digital.hmpps.service.homepage

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.entity.homepage.Contact
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy
import uk.gov.justice.digital.hmpps.model.response.Homepage
import uk.gov.justice.digital.hmpps.repository.homepage.HomepageContactRepository
import uk.gov.justice.digital.hmpps.repository.shared.UserRepository

@Service
class UserService(
    private val userRepository: UserRepository,
    private val homepageContactRepository: HomepageContactRepository
) {
    fun getHomepage(username: String): Homepage {
        val user = userRepository.findByUsername(username).orNotFoundBy("username", username)
        val staff = user.staff ?: return Homepage()
        val upcoming = homepageContactRepository.findNextFiveAppointments(staff.id)
        val requiringOutcome = homepageContactRepository.findLastFiveAppointmentsRequiringAnOutcome(staff.id)
        return Homepage(
            upcomingAppointments = upcoming.content.map { it.toSummary() },
            appointmentsRequiringOutcome = requiringOutcome.content.map { it.toSummary() },
            appointmentsRequiringOutcomeCount = requiringOutcome.totalElements.toInt()
        )
    }

    private fun Contact.toSummary() = Homepage.AppointmentSummary(
        id = id,
        crn = person.crn,
        name = person.name(),
        type = type.description,
        startDateTime = startDateTime(),
        endDateTime = endDateTime(),
        location = location?.description,
        deliusManaged = type.isDeliusManaged() || outcome?.compliantAcceptable == false || requirement?.isRar() == true,
    )
}
