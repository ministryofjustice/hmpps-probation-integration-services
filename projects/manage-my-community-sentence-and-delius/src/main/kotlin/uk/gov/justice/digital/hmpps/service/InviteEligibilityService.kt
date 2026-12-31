package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.model.InviteEligibility
import uk.gov.justice.digital.hmpps.repository.EventRepository
import uk.gov.justice.digital.hmpps.repository.PersonRepository
import uk.gov.justice.digital.hmpps.repository.RegistrationRepository

@Service
class InviteEligibilityService(
    private val personRepository: PersonRepository,
    private val eventRepository: EventRepository,
    private val registrationRepository: RegistrationRepository,
) {
    @Transactional(readOnly = true)
    fun getEligibility(crn: String): InviteEligibility {
        val person = personRepository.getByCrn(crn)
        val activeEvents = eventRepository.findByPersonId(person.id)
        val registrationFlags =
            registrationRepository.findByPersonIdAndTypeCodeIn(person.id, FLAG_REGISTER_TYPE_CODES)
                .map { it.type.code }
        val disposalFlags = activeEvents
            .filter { it.disposal?.type?.code == VIOLENT_OFFENDER_EXT_SUPN_CODE }
            .map { VIOLENT_OFFENDER_FLAG }
        return InviteEligibility(
            crn = person.crn,
            // active = true when the person has at least one active event
            active = activeEvents.isNotEmpty(),
            regionCode = person.manager.team.provider.code,
            pduCode = person.manager.team.district.borough.code,
            deceasedDate = person.deceasedDate,
            flags = (registrationFlags + disposalFlags).distinct().sorted(),
        )
    }

    companion object {
        private val FLAG_REGISTER_TYPE_CODES = listOf("SHPO", "SPO", "RSTO")
        private const val VIOLENT_OFFENDER_EXT_SUPN_CODE = "317"
        private const val VIOLENT_OFFENDER_FLAG = "VO"
    }
}
