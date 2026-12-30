package uk.gov.justice.digital.hmpps

import com.github.tomakehurst.wiremock.WireMockServer
import jakarta.persistence.EntityManager
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers
import org.hamcrest.Matchers.*
import org.hamcrest.core.IsEqual.equalTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertNotNull
import org.junit.jupiter.api.assertNull
import org.mockito.ArgumentMatchers.anyMap
import org.mockito.kotlin.*
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.repository.findByIdOrNull
import org.springframework.test.annotation.DirtiesContext
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue
import uk.gov.justice.digital.hmpps.data.entity.IapsPersonRepository
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator
import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator
import uk.gov.justice.digital.hmpps.data.generator.RegistrationGenerator
import uk.gov.justice.digital.hmpps.datetime.DeliusDateFormatter
import uk.gov.justice.digital.hmpps.datetime.toDeliusDate
import uk.gov.justice.digital.hmpps.enum.RiskLevel
import uk.gov.justice.digital.hmpps.enum.RiskOfSeriousHarmType
import uk.gov.justice.digital.hmpps.enum.RiskType
import uk.gov.justice.digital.hmpps.integrations.delius.assessment.entity.OasysAssessmentRepository
import uk.gov.justice.digital.hmpps.integrations.delius.contact.entity.ContactRepository
import uk.gov.justice.digital.hmpps.integrations.delius.contact.entity.ContactType
import uk.gov.justice.digital.hmpps.integrations.delius.contact.entity.ContactType.Code.DEREGISTRATION
import uk.gov.justice.digital.hmpps.integrations.delius.domainevent.entity.DomainEventRepository
import uk.gov.justice.digital.hmpps.integrations.delius.person.entity.*
import uk.gov.justice.digital.hmpps.integrations.delius.referencedata.entity.ReferenceData
import uk.gov.justice.digital.hmpps.message.HmppsDomainEvent
import uk.gov.justice.digital.hmpps.message.Notification
import uk.gov.justice.digital.hmpps.message.PersonIdentifier
import uk.gov.justice.digital.hmpps.message.PersonReference
import uk.gov.justice.digital.hmpps.messaging.HmppsChannelManager
import uk.gov.justice.digital.hmpps.messaging.crn
import uk.gov.justice.digital.hmpps.resourceloader.ResourceLoader.notification
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

@SpringBootTest
@DirtiesContext
internal class IntegrationTest @Autowired constructor(
    private val wireMockServer: WireMockServer,
    private val channelManager: HmppsChannelManager,
    private val personRepository: PersonRepository,
    private val registrationRepository: RegistrationRepository,
    private val registrationHistoryRepository: RegistrationHistoryRepository,
    private val oasysAssessmentRepository: OasysAssessmentRepository,
    private val iapsPersonRepository: IapsPersonRepository,
    private val contactRepository: ContactRepository,
    private val transactionManager: PlatformTransactionManager,
    private val domainEventRepository: DomainEventRepository,
    private val objectMapper: ObjectMapper,
    private val entityManager: EntityManager,
    @Value($$"${messaging.consumer.queue}") private val queueName: String
) {

    @MockitoBean
    lateinit var telemetryService: TelemetryService

    lateinit var transactionTemplate: TransactionTemplate

    @BeforeEach
    fun setUp() {
        transactionTemplate = TransactionTemplate(transactionManager)
    }

    @Test
    fun `assessment with no risk information does not change registrations, but does add assessment and contact`() {
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(PersonGenerator.NO_ROSH.crn)
        val prevRegs =
            registrationRepository.findByPersonIdAndTypeFlagCode(
                PersonGenerator.NO_ROSH.id,
                ReferenceDataGenerator.ROSH_FLAG.code
            )
        assertThat(prevRegs.size, equalTo(2))
        val prevRiskColour = personRepository.getByCrn(PersonGenerator.NO_ROSH.crn).highestRiskColour
        assertThat(prevRiskColour, equalTo("Green"))

        channelManager.getChannel(queueName).publishAndWait(message)

        val person = personRepository.getByCrn(PersonGenerator.NO_ROSH.crn)
        assertThat(person.highestRiskColour, equalTo(prevRiskColour))

        val registrations =
            registrationRepository.findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code)
        assertThat(registrations.size, equalTo(2))
        assertThat(registrations.map { it.id }, equalTo(prevRegs.map { it.id }))

        val assessment = oasysAssessmentRepository.findAll().firstOrNull { it.person.id == person.id }
        assertThat(assessment?.court?.code, equalTo("CRT150"))
        assertThat(assessment?.offence?.code, equalTo("80400"))
        assertThat(assessment?.assessedBy, equalTo("John Smith"))
        assertThat(assessment?.date, equalTo(LocalDateTime.parse("2023-12-07T12:22:44")))
        assertThat(assessment?.totalScore, equalTo(76))
        assertThat(assessment?.initialSentencePlanDate, equalTo(LocalDate.of(2024, 2, 12)))
        assertThat(assessment?.sentencePlanReviewDate, equalTo(LocalDate.of(2024, 8, 12)))
        assertThat(assessment?.status?.code, equalTo("LI"))

        val contact = contactRepository.findAll()
            .single { it.person.id == person.id && it.type.code == ContactType.Code.OASYS_ASSESSMENT_LOCKED_INCOMPLETE.value }
        assertThat(contact.date, equalTo(assessment?.date?.toLocalDate()))
        assertThat(contact.externalReference, equalTo("urn:uk:gov:hmpps:oasys:assessment:${assessment?.oasysId}"))
        assertThat(contact.copyToVisor, equalTo(false))
        assertThat(contact.visorExported, equalTo(null))

        // domain event NOT raised for visor
        val domainEventForVisor = domainEventRepository.findAllForCrn(person.crn)
            .firstOrNull {
                (it.eventType == ReferenceData.Code.MAPPA_INFORMATION_CREATED.value) &&
                    (it.additionalInformation["contactId"].toString() == contact.id.toString())
            }
        assertNull(domainEventForVisor)
    }

    @Test
    fun `an existing assessment is replaced, a new registration is added, existing registrations are deregistered, and iaps is notified`() {
        val message =
            notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(PersonGenerator.LOW_ROSH.crn)
        val prevRegs =
            registrationRepository.findByPersonIdAndTypeFlagCode(
                PersonGenerator.LOW_ROSH.id,
                ReferenceDataGenerator.ROSH_FLAG.code
            )
        assertThat(prevRegs.size, equalTo(2))
        assertThat(
            prevRegs.map { it.type.code },
            equalTo(listOf(RiskOfSeriousHarmType.M.code, RiskOfSeriousHarmType.H.code))
        )

        val prevAssessment = oasysAssessmentRepository.findByOasysId(PersonGenerator.LOW_ROSH.oasysId())!!
        val prevAssessmentContact = prevAssessment.contact
        assertThat(
            prevAssessmentContact.externalReference,
            equalTo("urn:uk:gov:hmpps:oasys:assessment:${prevAssessment.oasysId}")
        )

        channelManager.getChannel(queueName).publishAndWait(message)

        val person = personRepository.getByCrn(PersonGenerator.LOW_ROSH.crn)
        assertThat(person.highestRiskColour, equalTo("Green"))

        val registrations =
            registrationRepository.findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code)
        assertThat(registrations.size, equalTo(1))
        val reg = registrations.first()
        assertThat(reg.type.code, equalTo(RiskOfSeriousHarmType.L.code))
        assertThat(reg.contact.type.code, equalTo(ContactType.Code.REGISTRATION.value))
        assertThat(reg.contact.description, equalTo("Registration of type Description of RLRH added"))

        val assessment = oasysAssessmentRepository.findByOasysId(PersonGenerator.LOW_ROSH.oasysId())!!
        assertThat(assessment.court?.code, equalTo("CRT150"))
        assertThat(assessment.offence?.code, equalTo("80400"))
        assertThat(assessment.assessedBy, equalTo("John Smith"))
        assertThat(assessment.date, equalTo(LocalDateTime.parse("2023-12-07T12:22:44")))
        assertThat(assessment.totalScore, equalTo(94))
        assertThat(assessment.status?.code, equalTo("C"))

        val contact = assessment.contact
        assertThat(contact.date, equalTo(assessment.date.toLocalDate()))
        assertThat(contact.type.code, equalTo(ContactType.Code.OASYS_ASSESSMENT_COMPLETE.value))
        assertThat(contact.externalReference, equalTo("urn:uk:gov:hmpps:oasys:assessment:${assessment.oasysId}"))
        assertThat(contact.copyToVisor, equalTo(true))
        assertThat(contact.visorExported, equalTo(false))

        val prevContact = contactRepository.findByIdOrNull(prevAssessmentContact.id!!)!!
        assertThat(prevContact.externalReference, equalTo(null))

        val scores = assessment.sectionScores.associate { it.id.level to it.score }
        assertThat(scores[3L], equalTo(1))
        assertThat(scores[4L], equalTo(2))
        assertThat(scores[6L], equalTo(3))
        assertThat(scores[7L], equalTo(4))
        assertThat(scores[8L], equalTo(5))
        assertThat(scores[9L], equalTo(6))
        assertThat(scores[11L], equalTo(7))
        assertThat(scores[12L], equalTo(8))

        val iaps = iapsPersonRepository.findAll().firstOrNull { it.personId == person.id }
        assertThat(iaps?.iapsFlag, equalTo(true))

        val deregContacts =
            contactRepository.findAll().filter { it.person.id == person.id && it.type.code == DEREGISTRATION.value }
        assertThat(
            deregContacts.map { it.description },
            containsInAnyOrder(
                "De-registration of type Description of RMRH",
                "De-registration of type Description of RHRH"
            )
        )
        // domain event raised for visor
        val domainEventForVisor = domainEventRepository.findAllForCrn(person.crn)
            .firstOrNull {
                (it.eventType == ReferenceData.Code.MAPPA_INFORMATION_CREATED.value) &&
                    (it.additionalInformation["contactId"].toString() == contact.id.toString())
            }
        assertNotNull(domainEventForVisor)
        assertThat(domainEventForVisor.description, equalTo("MAPPA information has been created in NDelius"))
        assertThat(domainEventForVisor.additionalInformation["mapps"], equalTo(mapOf("category" to 1)))
    }

    @Test
    fun `a new assessment is created with sentence plan objectives, needs and actions`() {
        val message =
            notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(PersonGenerator.MEDIUM_ROSH.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val person = personRepository.getByCrn(PersonGenerator.MEDIUM_ROSH.crn)
        assertThat(person.highestRiskColour, equalTo("Amber"))

        val registrations =
            registrationRepository.findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code)
        assertThat(registrations.size, equalTo(1))
        val reg = registrations.first()
        assertThat(reg.type.code, equalTo(RegistrationGenerator.TYPES[RiskOfSeriousHarmType.M.code]?.code))

        transactionTemplate.execute {
            val assessment = oasysAssessmentRepository.findByOasysId(PersonGenerator.MEDIUM_ROSH.oasysId())
            assertThat(assessment?.court?.code, equalTo("LVRPCC"))
            assertThat(assessment?.offence?.code, equalTo("00857"))
            assertThat(assessment?.assessedBy, equalTo("R. L. Name"))
            assertThat(assessment?.date, equalTo(LocalDateTime.parse("2023-12-15T08:34:44")))
            assertThat(assessment?.totalScore, equalTo(88))
            assertThat(assessment?.status?.code, equalTo("C"))

            val sentencePlans = assessment!!.sentencePlans
            assertThat(sentencePlans.size, equalTo(2))
            val first = sentencePlans.first()
            assertThat(
                first.objective,
                equalTo("Increased knowledge of physical/ psychological/ emotional self harm linked to drug use")
            )
            val needs = first.needs.sortedBy { it.id.level }
            assertThat(needs.first().need, equalTo("Risk to Public"))
            val actions = first.workSummaries.sortedBy { it.id.level }
            assertThat(actions.first().workSummary, equalTo("Drug counselling"))
            val texts = first.texts.sortedBy { it.id.level }
            assertThat(texts.first().text, equalTo("Frank will need to attend regularly"))
            assertThat(sentencePlans[1].objective, equalTo("Improve employment related skills"))
        }
    }

    @Test
    fun `a new assessment is created and an existing registration matches the current risk`() {
        val message =
            notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(PersonGenerator.HIGH_ROSH.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val person = personRepository.getByCrn(PersonGenerator.HIGH_ROSH.crn)
        assertThat(person.highestRiskColour, equalTo("Orange"))

        val registrations =
            registrationRepository.findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code)
        assertThat(registrations.size, equalTo(1))
        val reg = registrations.first()
        assertThat(reg.type.code, equalTo(RegistrationGenerator.TYPES[RiskOfSeriousHarmType.H.code]?.code))

        val assessment = oasysAssessmentRepository.findByOasysId(PersonGenerator.HIGH_ROSH.oasysId())!!
        assertThat(assessment.court?.code, equalTo("LVRPCC"))
        assertThat(assessment.offence?.code, equalTo("00857"))
        assertThat(assessment.assessedBy, equalTo("LevelTwo CentralSupport"))
        assertThat(assessment.date, equalTo(LocalDateTime.parse("2023-12-15T08:34:44")))
        assertThat(assessment.totalScore, equalTo(108))
        assertThat(assessment.status?.code, equalTo("C"))

        val contact = assessment.contact
        assertThat(contact.date, equalTo(assessment.date.toLocalDate()))
        assertThat(contact.type.code, equalTo(ContactType.Code.OASYS_ASSESSMENT_COMPLETE.value))
        assertThat(contact.externalReference, equalTo("urn:uk:gov:hmpps:oasys:assessment:${assessment.oasysId}"))
        assertThat(contact.copyToVisor, equalTo(true))
        assertThat(contact.visorExported, equalTo(false))

        val scores = assessment.sectionScores.associate { it.id.level to it.score }
        assertThat(scores[3L], equalTo(8))
        assertThat(scores[4L], equalTo(7))
        assertThat(scores[6L], equalTo(4))
        assertThat(scores[7L], equalTo(5))
        assertThat(scores[8L], equalTo(4))
        assertThat(scores[9L], equalTo(0))
        assertThat(scores[11L], equalTo(5))
        assertThat(scores[12L], equalTo(5))
    }

    @Test
    fun `highest risk colour is recalculated from existing registrations using risk flag ordering`() {
        val crn = PersonGenerator.HIGHEST_RISK_COLOUR.crn
        val message =
            notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(PersonGenerator.HIGHEST_RISK_COLOUR.crn)

        val before = personRepository.getByCrn(crn)
        assertThat(before.highestRiskColour, equalTo("Green"))

        channelManager.getChannel(queueName).publishAndWait(message)

        val updatedPerson = personRepository.getByCrn(crn)
        assertThat(updatedPerson.highestRiskColour, equalTo("Red"))
    }

    @Test
    fun `all null risk to registers creates a low ROSH registration`() {
        val person = personRepository.getByCrn(PersonGenerator.NULL_RISK_TO_VALUES.crn)
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(person.crn)

        assertThat(
            registrationRepository.findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code),
            empty()
        )

        channelManager.getChannel(queueName).publishAndWait(message)

        val roshRegistration = registrationRepository
            .findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code)
            .single()
        assertThat(roshRegistration.type.code, equalTo(RiskOfSeriousHarmType.L.code))
        assertThat(
            roshRegistration.notes,
            equalTo("An OASys assessment has been completed and no specific risks have been identified.")
        )
        RiskType.entries.forEach { riskType ->
            assertThat(registrationRepository.findByPersonIdAndTypeCode(person.id, riskType.code), empty())
        }
    }

    @Test
    fun `all null risk to registers except one medium creates a medium ROSH registration`() {
        val person = personRepository.getByCrn(PersonGenerator.ONE_MEDIUM_RISK_TO_VALUE.crn)
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(person.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val roshRegistration = registrationRepository
            .findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code)
            .single()
        assertThat(roshRegistration.type.code, equalTo(RiskOfSeriousHarmType.M.code))
    }

    @Test
    fun `an assessment with a cmsEventNumber that is soft deleted is logged and ignored`() {
        val message =
            notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(PersonGenerator.PERSON_SOFT_DELETED_EVENT.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        verify(telemetryService, timeout(5000)).trackEvent(
            eq("AssessmentSummaryFailureReport"),
            check {
                assertThat(it["reason"], Matchers.equalTo("Event with number of 1 not found"))
            },
            anyMap()
        )
    }

    @Test
    fun `an assessment with a crn that is not found is logged and ignored`() {
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn("Z999999")

        channelManager.getChannel(queueName).publishAndWait(message)

        verify(telemetryService, timeout(5000)).trackEvent(
            eq("AssessmentSummaryFailureReport"),
            check {
                assertThat(it["reason"], Matchers.equalTo("Person with crn of Z999999 not found"))
            },
            anyMap()
        )
    }

    @Test
    fun `an assessment that is not found is logged and ignored`() {
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn("Y999999")

        channelManager.getChannel(queueName).publishAndWait(message)

        verify(telemetryService, timeout(5000)).trackEvent(
            eq("AssessmentSummaryFailureReport"),
            check {
                assertThat(it["reason"], Matchers.equalTo("No assessment in OASys"))
            },
            anyMap()
        )
    }

    @Test
    fun `event number is inferred for prison assessments`() {
        val message =
            notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(PersonGenerator.PRISON_ASSESSMENT.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        verify(telemetryService, timeout(5000)).trackEvent(eq("AssessmentSummarySuccess"), anyMap(), anyMap())
        val assessment = oasysAssessmentRepository.findByOasysId(PersonGenerator.PRISON_ASSESSMENT.oasysId())
        assertThat(assessment?.eventNumber, equalTo("1"))
    }

    @Test
    fun `an assessment without a cmsEventNumber for a person without a matching event is logged and ignored`() {
        val message =
            notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(PersonGenerator.PERSON_NO_EVENT.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        verify(telemetryService, timeout(5000)).trackEvent(
            eq("AssessmentSummaryFailureReport"),
            check { assertThat(it["reason"], Matchers.equalTo("No single active custodial event")) },
            anyMap()
        )
    }

    @Test
    fun `an assessment with risks identified creates individual registrations`() {
        val person = personRepository.getByCrn(PersonGenerator.NO_EXISTING_RISKS.crn)
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(person.crn)
        val previousRegistrations = registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.CHILDREN.code)
        assertThat(previousRegistrations.size, equalTo(0))

        channelManager.getChannel(queueName).publishAndWait(message)

        val registrations = registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.CHILDREN.code)
        assertThat(registrations, hasSize(1))
        val registration = registrations.single()
        assertThat(registration.type.code, equalTo(RiskType.CHILDREN.code))
        assertThat(registration.level?.code, equalTo(RiskLevel.H.code))
        assertThat(
            registration.notes,
            equalTo(
                """
                    The OASys assessment of Review on 07/12/2023 identified the Risk to children to be H.
                    
                    *R10.1 Who is at risk*
                    Known adults - Joe Bloggs
                    
                    *R10.2 What is the nature of the risk*
                    Physical harm - Physical assault, shown willingness to use a weapon
                """.trimIndent()
            )
        )

        assertThat(registration.reviews, hasSize(1))
        val review = registration.reviews.single()
        assertThat(
            review.contact.notes?.trim(), equalTo(
                """
                    Type: Safeguarding - Risk to children
                    Next Review Date: ${DeliusDateFormatter.format(LocalDate.now().plusMonths(6))}
                """.trimIndent()
            )
        )
        assertThat(review.date, equalTo(LocalDate.now().plusMonths(6)))
        assertThat(review.level?.code, equalTo("RSKH"))
        assertThat(review.category?.code, equalTo(null))
        assertThat(review.contact.description, equalTo("Registration Review of Register of type Risk to children"))

        // risk to staff is low - should not create registration
        val staffRegistrations = registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.STAFF.code)
        assertThat(staffRegistrations.size, equalTo(0))
    }

    @Test
    fun `existing risks are updated and new reviews are created`() {
        val person = personRepository.getByCrn(PersonGenerator.EXISTING_RISKS.crn)
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(person.crn)

        val riskToChildrenBefore =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.CHILDREN.code).single()
        assertThat(riskToChildrenBefore.level?.code, equalTo(RiskLevel.H.code))
        assertThat(riskToChildrenBefore.reviews, hasSize(1))
        assertThat(riskToChildrenBefore.reviews[0].completed, equalTo(false))
        val riskToPrisonerBefore = registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.PRISONER.code)
        assertThat(riskToPrisonerBefore, hasSize(0))
        val altRiskToPrisonerBefore =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RegistrationGenerator.ALT_TYPE.code).single()
        assertThat(altRiskToPrisonerBefore.level?.code, nullValue())
        val riskToStaffBefore =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.STAFF.code).single()
        assertThat(riskToStaffBefore.level?.code, equalTo(RiskLevel.V.code))
        val riskToAdultBefore =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.KNOWN_ADULT.code).single()
        assertThat(riskToAdultBefore.level?.code, equalTo(RiskLevel.M.code))
        assertThat(riskToAdultBefore.reviews, hasSize(1))
        val riskToAdultReviewId = riskToAdultBefore.reviews.single().id
        val riskToPublicBefore =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.PUBLIC.code).single()
        assertThat(riskToPublicBefore.level?.code, equalTo(RiskLevel.M.code))

        channelManager.getChannel(queueName).publishAndWait(message)

        val domainEvents = domainEventRepository.findAllForCrn(PersonGenerator.EXISTING_RISKS.crn)

        // Unchanged value from OASys - completes existing review and adds a new review
        val riskToChildren =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.CHILDREN.code).single()
        assertThat(riskToChildren.level?.code, equalTo(RiskLevel.H.code))
        assertThat(riskToChildren.reviews, hasSize(2))
        assertThat(riskToChildren.nextReviewDate, equalTo(LocalDate.now().plusMonths(6)))
        val completedReview = riskToChildren.reviews.single { it.completed }
        assertThat(completedReview.date, equalTo(LocalDate.now()))
        assertThat(completedReview.reviewDue, equalTo(LocalDate.now().plusMonths(6)))
        """
            existing notes
            The OASys assessment of Review on 07/12/2023 identified the Risk to children to have remained H.

            *R10.1 Who is at risk*
            Known adults - Joe Bloggs

            *R10.2 What is the nature of the risk*
            Physical harm - Physical assault, shown willingness to use a weapon
        """.trimIndent().let { assertThat(completedReview.notes?.trim(), equalTo(it)) }
        """
            existing notes
            The OASys assessment of Review on 07/12/2023 identified the Risk to children to have remained H.
            
            See review for more details
        """.trimIndent().let { assertThat(completedReview.contact.notes?.trim(), equalTo(it)) }
        val newReview = riskToChildren.reviews.single { !it.completed }
        assertThat(newReview.date, equalTo(LocalDate.now().plusMonths(6)))
        assertThat(newReview.contact.date, equalTo(newReview.date))
        assertThat(newReview.reviewDue, nullValue())
        """
            Type: Safeguarding - Risk to children
            Next Review Date: ${LocalDate.now().plusMonths(6).toDeliusDate()}
        """.trimIndent().let {
            assertThat(newReview.notes?.trim(), equalTo(it))
            assertThat(newReview.contact.notes?.trim(), equalTo(it))
        }
        assertThat(domainEvents.ofType(RiskType.CHILDREN), hasSize(1))
        assertThat(domainEvents.ofType(RiskType.CHILDREN)[0].eventType, equalTo("probation-case.registration.updated"))

        // No existing registration - add new
        val riskToPrisoner =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.PRISONER.code).single()
        assertThat(riskToPrisoner.level?.code, equalTo(RiskLevel.M.code))
        assertThat(riskToPrisoner.reviews, hasSize(1))
        assertThat(domainEvents.ofType(RiskType.PRISONER), hasSize(1))
        // removes any in duplicate group
        val altRiskToPrisoner =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RegistrationGenerator.ALT_TYPE.code)
        assertThat(altRiskToPrisoner, empty())

        // null from OASys - no change
        val riskToStaff = registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.STAFF.code).single()
        assertThat(riskToStaff.level?.code, equalTo(RiskLevel.V.code))
        assertThat(riskToStaff.reviews, hasSize(1))
        assertThat(domainEvents.ofType(RiskType.STAFF), hasSize(0))

        // Low from OASys - remove existing
        val riskToAdult = registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.KNOWN_ADULT.code)
        assertThat(riskToAdult, hasSize(0))
        assertThat(domainEvents.ofType(RiskType.KNOWN_ADULT), hasSize(1))
        val rtaReview = entityManager.find(RegistrationReview::class.java, riskToAdultReviewId)
        assertThat(rtaReview.completed, equalTo(true))

        // Changed level - update level in-place, create a new review and history record
        val riskToPublic = registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.PUBLIC.code).single()
        val riskToPublicHistory =
            registrationHistoryRepository.findAll().filter { it.registration.id == riskToPublic.id }
        assertThat(riskToPublic.level?.code, equalTo(RiskLevel.V.code))
        assertThat(riskToPublic.reviews, hasSize(2))
        """
            existing notes
            The OASys assessment of Review on 07/12/2023 identified the Risk to public to have increased to V.
            
            *R10.1 Who is at risk*
            Known adults - Joe Bloggs
            
            *R10.2 What is the nature of the risk*
            Physical harm - Physical assault, shown willingness to use a weapon
        """.trimIndent().let { assertThat(riskToPublic.reviews[0].notes, equalTo(it)) }
        """
            existing notes
            The OASys assessment of Review on 07/12/2023 identified the Risk to public to have increased to V.
            
            See review for more details
        """.trimIndent().let { assertThat(riskToPublic.reviews[0].contact.notes, equalTo(it)) }
        """
            Type: Safeguarding - Risk to public
            Next Review Date: ${LocalDate.now().plusMonths(6).toDeliusDate()}
        """.trimIndent().let {
            assertThat(riskToPublic.reviews[1].notes, equalTo(it))
            assertThat(riskToPublic.reviews[1].contact.notes, equalTo(it))
        }
        assertThat(riskToPublicHistory, hasSize(1))
        assertThat(riskToPublicHistory[0].level?.code, equalTo(RiskLevel.V.code))
        assertThat(riskToPublicHistory[0].startDate, equalTo(LocalDate.now()))
        """
            The OASys assessment of Review on 07/12/2023 identified the Risk to public to have increased to V.

            *R10.1 Who is at risk*
            Known adults - Joe Bloggs

            *R10.2 What is the nature of the risk*
            Physical harm - Physical assault, shown willingness to use a weapon
        """.trimIndent().let { assertThat(riskToPublic.notes, equalTo(it)) }
        assertThat(domainEvents.ofType(RiskType.PUBLIC), hasSize(1))
        assertThat(domainEvents.ofType(RiskType.CHILDREN)[0].eventType, equalTo("probation-case.registration.updated"))
    }

    @Test
    fun `level is added in-place to existing risk registrations with no level`() {
        val person = personRepository.getByCrn(PersonGenerator.EXISTING_RISKS_WITHOUT_LEVEL.crn)
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(person.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val riskToChildren =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RiskType.CHILDREN.code).single()
        assertThat(riskToChildren.level?.code, equalTo(RiskLevel.H.code))
        assertThat(riskToChildren.reviews, hasSize(2))

        val domainEvents = domainEventRepository.findAllForCrn(person.crn)
        assertThat(domainEvents.ofType(RiskType.CHILDREN), hasSize(1))
        assertThat(domainEvents.ofType(RiskType.CHILDREN)[0].eventType, equalTo("probation-case.registration.updated"))
    }

    @Test
    fun `locked incomplete assessments result in contact with a different type and do not change registrations`() {
        val person = PersonGenerator.LOCKED_INCOMPLETE
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(person.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val assessment = oasysAssessmentRepository.findAll().firstOrNull { it.person.id == person.id }
        val contact = contactRepository.findAll()
            .single { it.person.id == person.id && it.type.code == ContactType.Code.OASYS_ASSESSMENT_LOCKED_INCOMPLETE.value }
        assertThat(contact.date, equalTo(assessment?.date?.toLocalDate()))
        assertThat(contact.externalReference, equalTo("urn:uk:gov:hmpps:oasys:assessment:${assessment?.oasysId}"))

        val registrationDomainEvents = domainEventRepository.findAll()
            .map { objectMapper.readValue<HmppsDomainEvent>(it.messageBody) }
            .filter { it.crn() == person.crn }
        assertThat(registrationDomainEvents, empty())
    }

    @Test
    fun `ogrs4 columns are correctly populated from assessment when flag is set`() {
        val person = PersonGenerator.OGRS4_TEST
        val message = notification<HmppsDomainEvent>("assessment-summary-produced")
            .withCrn(person.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val assessment = oasysAssessmentRepository.findAll().firstOrNull { it.person.id == person.id }
        assertThat(assessment, notNullValue())

        assertThat(assessment?.arpScore, equalTo(BigDecimal("42.27")))
        assertThat(assessment?.arpBand, equalTo("M"))
        assertThat(assessment?.arpStaticDynamic, equalTo("D"))

        assertThat(assessment?.vrpScore, equalTo(BigDecimal("35.24")))
        assertThat(assessment?.vrpBand, equalTo("L"))
        assertThat(assessment?.vrpStaticDynamic, equalTo("D"))

        assertThat(assessment?.svrpScore, equalTo(BigDecimal("2.86")))
        assertThat(assessment?.svrpBand, equalTo("M"))
        assertThat(assessment?.svrpStaticDynamic, equalTo("D"))
    }

    @Test
    fun `ogrs4 columns are populated with new ogrs4 values when flag is set`() {
        val person = PersonGenerator.OGRS4_TEST_OGRS4_VALUES
        val message = notification<HmppsDomainEvent>("assessment-summary-produced")
            .withCrn(person.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val assessment = oasysAssessmentRepository.findAll().firstOrNull { it.person.id == person.id }
        assertThat(assessment, notNullValue())

        assertThat(assessment?.arpScore, equalTo(BigDecimal("30.14")))
        assertThat(assessment?.arpBand, equalTo("L"))
        assertThat(assessment?.arpStaticDynamic, equalTo("S"))

        assertThat(assessment?.vrpScore, equalTo(BigDecimal("45.39")))
        assertThat(assessment?.vrpBand, equalTo("M"))
        assertThat(assessment?.vrpStaticDynamic, equalTo("S"))

        assertThat(assessment?.svrpScore, equalTo(BigDecimal("1.99")))
        assertThat(assessment?.svrpBand, equalTo("L"))
        assertThat(assessment?.svrpStaticDynamic, equalTo("S"))
    }

    @Test
    fun `concern flags are correctly mapped and persisted from oasys concern fields`() {
        val person = PersonGenerator.CONCERN_FLAGS
        val message = notification<HmppsDomainEvent>("assessment-summary-produced").withCrn(person.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val assessment = oasysAssessmentRepository.findAll().firstOrNull { it.person.id == person.id }
        assertThat(assessment, notNullValue())

        /*
         * Concern flags order matches Delius read order:
         * Suicide, Harm, Custody, Hostel (custody dup), Vulnerability, Abscond,
         * Disruptive Behaviour (trust dup), Breach of Trust
         *
         * OASys values from stub:
         *   concernsRiskOfSuicide      = "Yes" -> YES
         *   concernsRiskOfSelfHarm     = "No"  -> NO
         *   concernsCopingInCustody    = "Yes" -> YES (Custody + Hostel)
         *   concernsVulnerability      = "No"  -> NO
         *   concernsEscapeAbscond      = "Yes" -> YES
         *   currentControlBehaveTrust  = "No"  -> NO (Disruptive Behaviour + Breach of Trust)
         */
        assertThat(assessment?.concernFlags, equalTo("YES,NO,YES,YES,NO,YES,NO,NO"))
    }

    @Test
    fun `two assessments on the same date are ordered by time descending`() {
        clearInvocations(telemetryService)
        val person = personRepository.getByCrn(PersonGenerator.SAME_DAY_DIFFERENT_TIMES.crn)

        val message1 =
            notification<HmppsDomainEvent>("assessment-summary-produced").withCrnAndAssessmentId(
                person.crn,
                18,
                "LOCKED_INCOMPLETE"
            )
        channelManager.getChannel(queueName).publishAndWait(message1)
        verify(telemetryService, timeout(5000)).trackEvent(
            eq("AssessmentSummarySuccess"),
            argThat<Map<String, String>> { this["assessmentId"] == "18" },
            anyMap()
        )
        clearInvocations(telemetryService)

        val message2 =
            notification<HmppsDomainEvent>("assessment-summary-produced").withCrnAndAssessmentId(
                person.crn,
                181,
                "LOCKED_INCOMPLETE"
            )
        channelManager.getChannel(queueName).publishAndWait(message2)
        verify(telemetryService, timeout(5000)).trackEvent(
            eq("AssessmentSummarySuccess"),
            argThat<Map<String, String>> { this["assessmentId"] == "181" },
            anyMap()
        )

        val assessments = transactionTemplate.execute {
            entityManager.clear()
            oasysAssessmentRepository.findByPersonIdOrderByDateDesc(person.id)
        }

        assertThat(assessments.size, equalTo(2))
        assertThat(assessments.map { it.oasysId }, equalTo(listOf("181", "18")))
        assertThat(
            assessments.map { it.date.toLocalDate() }.distinct(),
            equalTo(listOf(LocalDate.parse("2024-03-15")))
        )
        assertThat(
            assessments.map { it.date }, equalTo(
                listOf(
                    LocalDateTime.parse("2024-03-15T17:30:00"),
                    LocalDateTime.parse("2024-03-15T09:00:00")
                )
            )
        )
        assertThat(assessments[0].date.isAfter(assessments[1].date), equalTo(true))
    }

    @Test
    fun `an incomplete risk change replaces ROSH registrations without recording an assessment`() {
        val person = personRepository.getByCrn(PersonGenerator.RISK_CHANGE_MEDIUM_ROSH.crn)
        val expectedType = RiskOfSeriousHarmType.M.code
        val previousTypes = registrationRepository
            .findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code).map { it.type.code }
        assertThat(previousTypes, not(hasItem(expectedType)))
        val message = notification<HmppsDomainEvent>("risk-flag-changed").withRiskChangeCrn(person.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val registration = registrationRepository
            .findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code).single()
        assertThat(registration.type.code, equalTo(expectedType))
        assertThat(
            registration.notes,
            equalTo("This RoSH level was calculated when OASys Risk Sections were updated and may be subject to change when any assessment is next marked as complete.")
        )
        assertThat(registration.date, equalTo(LocalDate.now()))
        assertThat(registration.contact.type.code, equalTo(ContactType.Code.REGISTRATION.value))
        assertThat(registration.reviews, hasSize(1))
        assertThat(registration.nextReviewDate, equalTo(LocalDate.now().plusMonths(6)))
        assertThat(
            registrationHistoryRepository.findAll().filter { it.registration.id == registration.id },
            hasSize(1)
        )
        assertThat(personRepository.getByCrn(person.crn).highestRiskColour, equalTo("Amber"))

        assertThat(oasysAssessmentRepository.findByPersonIdOrderByDateDesc(person.id), empty())
        assertThat(
            contactRepository.findAll().filter {
                it.person.id == person.id && it.type.code in listOf(
                    ContactType.Code.OASYS_ASSESSMENT_COMPLETE.value,
                    ContactType.Code.OASYS_ASSESSMENT_LOCKED_INCOMPLETE.value
                )
            },
            empty()
        )

        val domainEvents = domainEventRepository.findAllForCrn(person.crn)
        assertThat(domainEvents.count { it.eventType == "probation-case.registration.added" }, equalTo(1))
        assertThat(
            domainEvents.count { it.eventType == "probation-case.registration.deregistered" },
            equalTo(previousTypes.size)
        )
        verify(telemetryService, timeout(5000)).trackEvent(
            eq("RiskChangeSuccess"),
            check {
                assertThat(it["crn"], equalTo(person.crn))
                assertThat(it["assessmentId"], equalTo("100"))
                assertThat(it["assessmentStatus"], equalTo("OPEN"))
                assertThat(it["Registered"], equalTo("[$expectedType]"))
                assertThat(
                    it["Deregistered"],
                    equalTo(previousTypes.sorted().joinToString(",", "[", "]"))
                )
            },
            anyMap()
        )

        channelManager.getChannel(queueName).publishAndWait(message)

        val unchanged = registrationRepository
            .findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code).single()
        assertThat(unchanged.id, equalTo(registration.id))
        assertThat(unchanged.reviews.map { it.id }, equalTo(registration.reviews.map { it.id }))
        assertThat(domainEventRepository.findAllForCrn(person.crn), hasSize(domainEvents.size))
    }

    @Test
    fun `a risk change creates a ROSH registration when none exists`() {
        val person = personRepository.getByCrn(PersonGenerator.RISK_CHANGE_NO_ROSH.crn)
        val message = notification<HmppsDomainEvent>("risk-flag-changed").withRiskChangeCrn(person.crn)
        assertThat(
            registrationRepository.findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code),
            empty()
        )

        channelManager.getChannel(queueName).publishAndWait(message)

        val registration = registrationRepository
            .findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code).single()
        assertThat(registration.type.code, equalTo(RiskOfSeriousHarmType.M.code))
        assertThat(registration.reviews, hasSize(1))
        assertThat(personRepository.getByCrn(person.crn).highestRiskColour, equalTo("Amber"))
        assertThat(
            domainEventRepository.findAllForCrn(person.crn).single().eventType,
            equalTo("probation-case.registration.added")
        )
    }

    @Test
    fun `a risk change retains the matching ROSH registration and deregisters other ROSH registrations`() {
        val person = personRepository.getByCrn(PersonGenerator.RISK_CHANGE_EXISTING_ROSH.crn)
        val message = notification<HmppsDomainEvent>("risk-flag-changed").withRiskChangeCrn(person.crn)
        val previous =
            registrationRepository.findByPersonIdAndTypeCode(person.id, RiskOfSeriousHarmType.H.code).single()

        channelManager.getChannel(queueName).publishAndWait(message)

        val registration = registrationRepository
            .findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code).single()
        assertThat(registration.id, equalTo(previous.id))
        assertThat(registration.notes, equalTo(previous.notes))
        assertThat(registration.reviews.map { it.id }, equalTo(previous.reviews.map { it.id }))
        assertThat(personRepository.getByCrn(person.crn).highestRiskColour, equalTo("Orange"))
        val domainEvent = domainEventRepository.findAllForCrn(person.crn).single()
        assertThat(domainEvent.eventType, equalTo("probation-case.registration.deregistered"))
        assertThat(domainEvent.additionalInformation["registerTypeCode"], equalTo(RiskOfSeriousHarmType.M.code))
    }

    @Test
    fun `a risk change with no risk level creates a low ROSH registration`() {
        val person = personRepository.getByCrn(PersonGenerator.RISK_CHANGE_NULL_ROSH.crn)
        val message = notification<HmppsDomainEvent>("risk-flag-changed").withRiskChangeCrn(person.crn)

        channelManager.getChannel(queueName).publishAndWait(message)

        val registration = registrationRepository
            .findByPersonIdAndTypeFlagCode(person.id, ReferenceDataGenerator.ROSH_FLAG.code).single()
        assertThat(registration.type.code, equalTo(RiskOfSeriousHarmType.L.code))
        assertThat(personRepository.getByCrn(person.crn).highestRiskColour, equalTo("Green"))
    }

    @Test
    fun `a risk change for a person not found in Delius is logged and ignored`() {
        val message = notification<HmppsDomainEvent>("risk-flag-changed").withRiskChangeCrn("Z999999")

        channelManager.getChannel(queueName).publishAndWait(message)

        verify(telemetryService, timeout(5000)).trackEvent(
            eq("AssessmentSummaryFailureReport"),
            check { assertThat(it["reason"], equalTo("Person with crn of Z999999 not found")) },
            anyMap()
        )
        verify(telemetryService, never()).trackEvent(eq("RiskChangeSuccess"), anyMap(), anyMap())
    }

    @Test
    fun `a risk change with no assessment in OASys is logged and ignored`() {
        val message = notification<HmppsDomainEvent>("risk-flag-changed").withRiskChangeCrn("Y999999")

        channelManager.getChannel(queueName).publishAndWait(message)

        verify(telemetryService, timeout(5000)).trackEvent(
            eq("AssessmentSummaryFailureReport"),
            check { assertThat(it["reason"], equalTo("No assessment in OASys")) },
            anyMap()
        )
        verify(telemetryService, never()).trackEvent(eq("RiskChangeSuccess"), anyMap(), anyMap())
    }

    @Test
    fun `events from the T2B environment are logged and ignored`() {
        val notification = notification<HmppsDomainEvent>("risk-flag-changed")
        val message = notification.copy(
            message = notification.message.copy(
                detailUrl = "https://t2-b.oasys.service.justice.gov.uk/eor/oasys/ass/tierriskflag/A000001/ALLOW"
            )
        )

        channelManager.getChannel(queueName).publishAndWait(message)

        verify(telemetryService, timeout(5000)).trackEvent(
            eq("AssessmentSummaryFailureReport"),
            check { assertThat(it["reason"], equalTo("Not processing assessments from T2-B test environment")) },
            anyMap()
        )
        verify(telemetryService, never()).trackEvent(eq("RiskChangeSuccess"), anyMap(), anyMap())
        verify(telemetryService, never()).trackEvent(eq("AssessmentSummarySuccess"), anyMap(), anyMap())
    }

    private fun Notification<HmppsDomainEvent>.withRiskChangeCrn(crn: String): Notification<HmppsDomainEvent> {
        return this.copy(
            message = this.message.copy(
                detailUrl = "http://localhost:${wireMockServer.port()}/eor/oasys/ass/tierriskflag/$crn/ALLOW",
                personReference = PersonReference(listOf(PersonIdentifier("CRN", crn)))
            )
        )
    }

    private fun Notification<HmppsDomainEvent>.withCrn(crn: String): Notification<HmppsDomainEvent> {
        val oasysId = crn.drop(1).toInt()
        return this.copy(
            message = this.message.copy(
                detailUrl = "http://localhost:${wireMockServer.port()}/eor/oasys/ass/asssumm/$crn/ALLOW/${oasysId}/COMPLETE",
                personReference = PersonReference(listOf(PersonIdentifier("CRN", crn)))
            )
        )
    }

    private fun Notification<HmppsDomainEvent>.withCrnAndAssessmentId(
        crn: String,
        assessmentId: Int,
        status: String = "COMPLETE"
    ): Notification<HmppsDomainEvent> {
        return this.copy(
            message = this.message.copy(
                detailUrl = "http://localhost:${wireMockServer.port()}/eor/oasys/ass/asssumm/$crn/ALLOW/$assessmentId/$status",
                personReference = PersonReference(listOf(PersonIdentifier("CRN", crn)))
            )
        )
    }

    private fun Person.oasysId() = crn.drop(1).toInt().toString()

    private fun List<HmppsDomainEvent>.ofType(type: RiskType) =
        filter { it.additionalInformation["registerTypeCode"] == type.code }

    private fun DomainEventRepository.findAllForCrn(crn: String) = findAll()
        .map { objectMapper.readValue<HmppsDomainEvent>(it.messageBody) }
        .filter { it.crn() == crn }
}
