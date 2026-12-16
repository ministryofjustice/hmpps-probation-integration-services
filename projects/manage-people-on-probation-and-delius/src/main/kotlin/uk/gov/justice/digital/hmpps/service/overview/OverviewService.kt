package uk.gov.justice.digital.hmpps.service.overview

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.entity.overview.Registration.Registration
import uk.gov.justice.digital.hmpps.entity.overview.contact.Contact
import uk.gov.justice.digital.hmpps.entity.overview.event.Disposal
import uk.gov.justice.digital.hmpps.entity.overview.event.Event
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy
import uk.gov.justice.digital.hmpps.model.response.Overview
import uk.gov.justice.digital.hmpps.model.response.OverviewActivity
import uk.gov.justice.digital.hmpps.model.response.OverviewCompliance
import uk.gov.justice.digital.hmpps.model.response.OverviewMappa
import uk.gov.justice.digital.hmpps.model.response.OverviewNextAppointment
import uk.gov.justice.digital.hmpps.model.response.OverviewOrder
import uk.gov.justice.digital.hmpps.model.response.OverviewPreviousOrders
import uk.gov.justice.digital.hmpps.model.response.OverviewSentence
import uk.gov.justice.digital.hmpps.model.shared.CodeDescription
import uk.gov.justice.digital.hmpps.model.shared.RarDays
import uk.gov.justice.digital.hmpps.repository.overview.EventRepository
import uk.gov.justice.digital.hmpps.repository.overview.NsiRepository
import uk.gov.justice.digital.hmpps.repository.overview.OverviewContactRepository
import uk.gov.justice.digital.hmpps.repository.overview.RegistrationRepository
import uk.gov.justice.digital.hmpps.repository.overview.RequirementRepository
import uk.gov.justice.digital.hmpps.repository.shared.PersonRepository

@Service
class OverviewService(
    private val personRepository: PersonRepository,
    private val eventRepository: EventRepository,
    private val requirementRepository: RequirementRepository,
    private val contactRepository: OverviewContactRepository,
    private val nsiRepository: NsiRepository,
    private val registrationRepository: RegistrationRepository,
) {
    companion object {
        val RESCHEDULED_CODES = setOf("RSSR", "RSSL", "RSOF")
    }

    fun getOverview(crn: String): Overview? {
        val person = personRepository.findByCrn(crn).orNotFoundBy("CRN", crn)
        val events = eventRepository.findByPerson_Id(person.id)
        val disposalIds = events.mapNotNull { it.disposal?.id }
        val rarDays = disposalIds.mapNotNull { disposalId ->
            if (requirementRepository.hasRarRequirement(disposalId)) {
                RarDays(
                    disposalId,
                    requirementRepository.countRarDaysScheduled(disposalId, "F").toInt(),
                    requirementRepository.countRarDaysCompleted(disposalId, "F").toInt()
                )
            } else {
                null
            }
        }
        val nextUpcomingAppointment = contactRepository.findUpcomingAppointments(
            person.id
        ).firstOrNull()
        val previousOrderIds = events.filter { !it.activeFlag || it.disposal?.activeFlag == false }.map { it.id }
        val breachCounts = nsiRepository.getBreachCountsByPersonId(person.id)
        val previousOrderBreaches = nsiRepository.countPreviousOrderBreaches(person.id)
        val registrations = registrationRepository.findByPersonId(person.id)

        return Overview(
            sentences = events.map { event ->
                val rar = rarDays.firstOrNull { it.id == event.disposal?.id }
                event.toOverviewSentence(rar?.let { "${it.completed} of ${it.scheduled} RAR days completed" })
            },
            nextAppointment = nextUpcomingAppointment?.toOverviewNextAppointment(),
            previousOrders = OverviewPreviousOrders(
                count = previousOrderIds.size,
                breaches = previousOrderBreaches
            ),
            compliance = OverviewCompliance(
                breachStarted = (breachCounts.active.toInt() > 0).toString(),
                breachesOnCurrentOrderCount = breachCounts.active.toInt(),
                priorBreachesOnCurrentOrderCount = breachCounts.inactive.toInt(),
            ),
            activity = getActivity(person.id),
            registrations = registrations.map {
                CodeDescription(
                    it.type.code,
                    it.type.description
                )
            },
            mappa = getMappa(registrations)
        )
    }

    private fun Event.toOverviewSentence(rarDescription: String?) =
        OverviewSentence(
            eventNumber = this.number,
            order = this.disposal?.toOverViewOrder(),
            mainOffenceDescription = this.mainOffence?.offence?.description,
            additionalOffences = this.additionalOffences.map { it.offence.description },
            rarDescription = rarDescription
        )

    private fun Contact.toOverviewNextAppointment() = OverviewNextAppointment(
        date = date,
        description = description ?: type.description,
    )

    private fun Disposal.toOverViewOrder() = OverviewOrder(
        description = this.type.description,
        startDate = this.date,
        endDate = this.enteredNotionalEndDate ?: this.notionalEndDate,
        length = this.length?.toString()
    )

    private fun Contact.isReschedule() = this.outcome?.code in RESCHEDULED_CODES

    private fun getActivity(personId: Long): OverviewActivity {
        val previousAppointments = contactRepository.findPreviousAppointments(personId)

        return OverviewActivity(
            nationalStandardAppointmentCount = previousAppointments.count { it.type.nationalStandardsContact },
            outcomeNotRecordedCount = previousAppointments.count { it.type.outcomeFlag == true && it.outcome == null },
            compliedAppointmentsCount = previousAppointments.count { it.complied == true },
            acceptableAbsenceCount = previousAppointments.count { it.outcome?.attendance == false && it.outcome.compliantAcceptable == true },
            rescheduledCount = previousAppointments.count { it.isReschedule() }
        )
    }

    private fun getMappa(registrations: List<Registration>): OverviewMappa {
        //get the most recent MAPPA registration and return the level, category and last updated date
        val currentMappa = registrations
            .filter { it.type.code == "MAPP" }
            .maxByOrNull { it.lastUpdated }
        return OverviewMappa(
            level = MappaLevel.toCommunityLevel(currentMappa?.level?.code ?: "M0"),
            category = MappaCategory.toCommunityCategory(currentMappa?.category?.code ?: "X9"),
            lastUpdated = currentMappa?.lastUpdated?.toLocalDate()
        )
    }

    enum class MappaLevel(val communityValue: String, val deliusValue: String) {
        NOMINAL("0", "M0"),
        ONE("1", "M1"),
        TWO("2", "M2"),
        THREE("3", "M3");

        companion object {
            fun toCommunityLevel(deliusLevel: String): String {
                return entries.firstOrNull { level: MappaLevel -> level.deliusValue == deliusLevel }?.communityValue
                    ?: NOMINAL.communityValue
            }
        }
    }

    enum class MappaCategory(val communityValue: String, val deliusValue: String) {
        NOMINAL("0", "X9"),
        ONE("1", "M1"),
        TWO("2", "M2"),
        THREE("3", "M3"),
        FOUR("4", "M4");

        companion object {
            fun toCommunityCategory(deliusCategory: String): String {
                return entries.firstOrNull { category: MappaCategory -> category.deliusValue == deliusCategory }?.communityValue
                    ?: NOMINAL.communityValue
            }
        }
    }
}