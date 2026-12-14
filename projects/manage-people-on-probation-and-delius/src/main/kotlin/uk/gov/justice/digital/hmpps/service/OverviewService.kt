package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.entity.overview.Registration.Registration
import uk.gov.justice.digital.hmpps.entity.overview.contact.Contact
import uk.gov.justice.digital.hmpps.entity.overview.event.AdditionalOffence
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
import uk.gov.justice.digital.hmpps.repository.overview.AdditionalOffenceRepository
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
    private val additionalOffenceRepository: AdditionalOffenceRepository,
    private val requirementRepository: RequirementRepository,
    private val contactRepository: OverviewContactRepository,
    private val nsiRepository: NsiRepository,
    private val registrationRepository: RegistrationRepository,
) {
    fun getOverview(crn: String): Overview? {
        val person = personRepository.findByCrn(crn).orNotFoundBy("CRN", crn)
        val events = eventRepository.findByPersonId(person.id)
        val eventIds = events.map { it.id }
        val disposalIds = events.mapNotNull { it.disposal?.id }
        val offencesByEvent = if (eventIds.isEmpty()) emptyMap() else
            additionalOffenceRepository.findByEvent_IdIn(eventIds).groupBy { it.event.id }
        val rarRequirementsByDisposal = if (disposalIds.isEmpty()) emptyMap() else
            requirementRepository.findByDisposal_IdInAndMainCategoryType_Code(disposalIds, "F")
                .groupBy { it.disposal.id }
        val nextUpcomingAppointment = contactRepository.findUpcomingAppointments(
            personId = person.id
        ).firstOrNull()
        val previousOrderIds = events.filter { !it.activeFlag || it.disposal?.activeFlag == false }.map { it.id }
        val breachCounts = nsiRepository.getBreachCountsByPersonId(person.id)
        val previousOrderBreaches = if (previousOrderIds.isEmpty()) 0L else
            nsiRepository.countByPersonIdAndTypeCodeAndEventIdInAndSoftDeletedFalse(
                person.id, "BRE", previousOrderIds
            )
        val registrations = registrationRepository.findByPersonId(person.id)

        return Overview(
            sentences = events.map {
                it.toOverviewSentence(
                    offencesByEvent.get(it.id), rarRequirementsByDisposal.get(it.disposal?.id)
                        ?.firstOrNull()?.mainCategoryType?.description
                )
            },
            nextAppointment = nextUpcomingAppointment?.toOverviewNextAppointment(),
            previousOrders = OverviewPreviousOrders(
                count = previousOrderIds.size,
                breaches = previousOrderBreaches.toInt()
            ),
            compliance = OverviewCompliance(
                breachStarted = (breachCounts.active.toInt() > 0).toString(),
                breachesOnCurrentOrderCount = breachCounts.active.toInt(),
                priorBreachesOnCurrentOrderCount = breachCounts.inactive.toInt(),
            ),
            activity = getActivity(person.id),
            registrations = registrations.map { it.type.description },
            mappa = getMappa(registrations)
        )
    }

    fun Event.toOverviewSentence(additionalOffences: List<AdditionalOffence>?, rarDescription: String?) =
        OverviewSentence(
            eventNumber = this.eventNumber,
            order = this.disposal?.toOverViewOrder(),
            mainOffenceDescription = this.mainOffence?.offence?.description,
            additionalOffences = additionalOffences?.map { it.offence.description },
            rarDescription = rarDescription
        )

    fun Contact.toOverviewNextAppointment() = OverviewNextAppointment(
        date = contactDate,
        description = description ?: contactType.description,
    )

    fun Disposal.toOverViewOrder() = OverviewOrder(
        description = this.disposalType.description,
        startDate = this.disposalDate,
        endDate = this.enteredNotionalEndDate ?: this.notionalEndDate,
        length = this.length?.toString()
    )

    fun getActivity(personId: Long): OverviewActivity {
        val previousAppointments = contactRepository.findPreviousAppointments(personId)

        return OverviewActivity(
            nationalStandardAppointmentCount = previousAppointments.count { it.contactType.nationalStandardsContact },
            outcomeNotRecordedCount = previousAppointments.count { it.contactType.contactOutcomeFlag && it.contactOutcome == null },
            compliedAppointmentsCount = previousAppointments.count { it.complied == true },
            acceptableAbsenceCount = previousAppointments.count { it.contactOutcome?.outcomeAttendance == false && it.contactOutcome.outcomeCompliantAcceptable == true },
            rescheduledCount = previousAppointments.count { it.contactOutcome?.code in setOf("RSSR", "RSSL", "RSOF") }
        )
    }

    fun getMappa(registrations: List<Registration>): OverviewMappa {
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