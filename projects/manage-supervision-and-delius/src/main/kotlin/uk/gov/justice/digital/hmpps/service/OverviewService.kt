package uk.gov.justice.digital.hmpps.service

import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.api.model.name
import uk.gov.justice.digital.hmpps.api.model.overview.*
import uk.gov.justice.digital.hmpps.integrations.delius.compliance.NsiRepository
import uk.gov.justice.digital.hmpps.integrations.delius.compliance.getAllBreaches
import uk.gov.justice.digital.hmpps.integrations.delius.compliance.getAllRecalls
import uk.gov.justice.digital.hmpps.integrations.delius.overview.entity.*
import uk.gov.justice.digital.hmpps.integrations.delius.overview.entity.Disability
import uk.gov.justice.digital.hmpps.integrations.delius.overview.entity.PersonalCircumstance
import uk.gov.justice.digital.hmpps.integrations.delius.overview.entity.Provision
import uk.gov.justice.digital.hmpps.integrations.delius.risk.RiskFlagRepository

@Service
class OverviewService(
    private val personRepository: PersonRepository,
    private val contactRepository: ContactRepository,
    private val registrationRepository: RegistrationRepository,
    private val provisionRepository: ProvisionRepository,
    private val disabilityRepository: DisabilityRepository,
    private val personalCircumstanceRepository: PersonCircumstanceRepository,
    private val nsiRepository: NsiRepository,
    private val eventRepository: EventRepository,
    private val requirementService: RequirementService,
    private val riskFlagRepository: RiskFlagRepository
) {

    @Transactional
    fun returnOverview(crn: String): Overview {
        val person = personRepository.getPerson(crn)
        val provisions = provisionRepository.findByPersonId(person.id)
        val personalCircumstances = personalCircumstanceRepository.findCurrentCircumstances(person.id)
        val disabilities = disabilityRepository.findByPersonId(person.id)
        val personalDetails = person.toPersonalDetails(personalCircumstances, disabilities, provisions)
        val allContacts = contactRepository.findByPersonId(person.id)
        val previousAppointments = contactRepository.getPreviousAppointments(person.id)
        val previousAppointmentNoOutcome =
            previousAppointments.filter { it.outcome == null && it.type.contactOutcomeFlag == true }.size
        val absentWithoutEvidence = previousAppointments.filter { it.attended == false && it.outcome == null }.size
        val schedule = OverviewSchedule(contactRepository.firstAppointment(person.id)?.toNextAppointment())
        val events = eventRepository.findByPersonId(person.id)
        val activeEvents = events.filter { !it.isInactiveEvent() }
        val sentences = activeEvents.map { it.toSentence() }
        val allBreaches = nsiRepository.getAllBreaches(person.id)
        val allRecalls = nsiRepository.getAllRecalls(person.id)
        val previousOrders = events.filter { it.isInactiveEvent() }
        val previousOrdersBreached =
            allBreaches.filter { breach -> breach.eventId in previousOrders.map { it.id } }.size
        val compliance = toSentenceCompliance(
            activities = previousAppointments.map { it.toActivityOverview() },
            breaches = allBreaches,
            recalls = allRecalls
        )
        val registrations = registrationRepository.findByPersonId(person.id)
        val mappa = riskFlagRepository.findActiveMappaRegistrationByOffenderId(person.id, PageRequest.of(0, 1))
            .firstOrNull()


        return Overview(
            appointmentsWithoutOutcome = previousAppointmentNoOutcome,
            absencesWithoutEvidence = absentWithoutEvidence,
            personalDetails = personalDetails,
            schedule = schedule,
            previousOrders = PreviousOrders(previousOrdersBreached, previousOrders.size),
            sentences = sentences.mapNotNull { it },
            activity = toActivityCounts(allContacts.map { it.toActivityOverview() }),
            compliance = compliance,
            registrations = registrations.map { it.type.description },
            mappa = mappa?.toMappa()
        )
    }

    @Transactional
    fun returnOverviewSlim(crn: String): OverviewSlim {
        val person = personRepository.getPerson(crn)
        val provisions = provisionRepository.findByPersonId(person.id)
        val personalCircumstances = personalCircumstanceRepository.findCurrentCircumstances(person.id)
        val disabilities = disabilityRepository.findByPersonId(person.id)
        val personalDetails = person.toPersonalDetailsSlim(personalCircumstances, disabilities, provisions)
        val allContacts = contactRepository.findByPersonId(person.id)
        val previousAppointments = contactRepository.getPreviousAppointments(person.id)
        val previousAppointmentNoOutcome =
            previousAppointments.filter { it.outcome == null && it.type.contactOutcomeFlag == true }.size
        val absentWithoutEvidence = previousAppointments.filter { it.attended == false && it.outcome == null }.size
        val schedule = OverviewSchedule(contactRepository.firstAppointment(person.id)?.toNextAppointment())
        val events = eventRepository.findByPersonId(person.id)
        val activeEvents = events.filter { !it.isInactiveEvent() }
        val sentences = activeEvents.map { it.toSentenceSlim() }
        val allBreaches = nsiRepository.getAllBreaches(person.id)
        val allRecalls = nsiRepository.getAllRecalls(person.id)
        val previousOrders = events.filter { it.isInactiveEvent() }
        val previousOrdersBreached =
            allBreaches.filter { breach -> breach.eventId in previousOrders.map { it.id } }.size
        val compliance = toSentenceComplianceSlim(
            activities = previousAppointments.map { it.toActivityOverview() },
            breaches = allBreaches,
            recalls = allRecalls
        )
        val registrations = registrationRepository.findByPersonId(person.id)
        val mappa = riskFlagRepository.findActiveMappaRegistrationByOffenderId(person.id, PageRequest.of(0, 1))
            .firstOrNull()


        return OverviewSlim(
            appointmentsWithoutOutcome = previousAppointmentNoOutcome,
            absencesWithoutEvidence = absentWithoutEvidence,
            personalDetails = personalDetails,
            schedule = AppointmentSlim(schedule.nextAppointment?.date, schedule.nextAppointment?.description),
            sentences = sentences.mapNotNull { it },
            previousOrders = PreviousOrdersSlim(previousOrdersBreached, previousOrders.size),
            activity = toActivityCountsSlim(allContacts.map { it.toActivityOverview() }),
            compliance = compliance,
            registrations = registrations.map { it.type.description },
            mappa = mappa?.toMappaSlim()
        )
    }

    fun Disposal.toOrder() =
        Order(description = type.description, length = length, startDate = date, endDate = expectedEndDate())

    fun Event.toSentence() = mainOffence?.offence?.let { offence ->
        OverviewSentence(
            mainOffence = offence.toOffence(),
            eventNumber = eventNumber,
            additionalOffences = additionalOffences.map { it.offence.toOffence() },
            order = disposal?.toOrder(),
            rarDescription = disposal?.let {
                requirementService.getRarDescription(id, eventNumber, disposal.id)
            })
    }

        fun Event.toSentenceSlim() = mainOffence?.offence?.let { offence ->
            OverviewSentenceSlim(
                mainOffence = offence.description,
                eventNumber = eventNumber,
                additionalOffences = additionalOffences.map { it.offence.toOffence() },
                order = disposal?.toOrder()?.let { OrderSlim(it.description, it.length, it.endDate, it.startDate) },
                rarDescription = disposal?.let {
                    requirementService.getRarDescription(id, eventNumber, disposal.id)
                })
        }
    }

    fun Person.toPersonalDetails(
        personalCircumstances: List<PersonalCircumstance>,
        disabilities: List<Disability>,
        provisions: List<Provision>
    ) = OverviewPersonalDetails(
        name = name(),
        mobileNumber = mobileNumber,
        telephoneNumber = telephoneNumber,
        preferredGender = gender.description,
        preferredName = preferredName,
        personalCircumstances = personalCircumstances.map { it.toPersonalCircumstance() },
        disabilities = disabilities.map { it.toDisability() },
        dateOfBirth = dateOfBirth,
        provisions = provisions.map { it.toProvision() },
        allowSms = smsAllowed
    )

    fun Person.toPersonalDetailsSlim(
        personalCircumstances: List<PersonalCircumstance>,
        disabilities: List<Disability>,
        provisions: List<Provision>
    ) = OverviewPersonalDetailsSlim(
        name = name(),
        mobileNumber = mobileNumber,
        telephoneNumber = telephoneNumber,
        preferredGender = gender.description,
        preferredName = preferredName,
        personalCircumstances = personalCircumstances.map { it.toPersonalCircumstance() },
        disabilities = disabilities.map { it.toDisability() },
        dateOfBirth = dateOfBirth,
        provisions = provisions.map { it.toProvision() }
    )

    fun uk.gov.justice.digital.hmpps.integrations.delius.overview.entity.Offence.toOffence() =
        OverviewOffence(code = code, description = description)

    fun PersonalCircumstance.toPersonalCircumstance() =
        uk.gov.justice.digital.hmpps.api.model.overview.PersonalCircumstance(
            type = type.description,
            subType = subType.description
        )

    fun Disability.toDisability() =
        OverviewDisability(description = type.description)

    fun Provision.toProvision() =
        OverviewProvision(description = type.description)

    fun Contact.toNextAppointment() =
        OverviewNextAppointment(description = type.description, date = startDateTime())
