package uk.gov.justice.digital.hmpps.data

import uk.gov.justice.digital.hmpps.data.generator.*
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.alert
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.contact
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.withOutcome
import uk.gov.justice.digital.hmpps.data.generator.DocumentGenerator.document
import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.datetime.EuropeLondon
import uk.gov.justice.digital.hmpps.entity.Dataset
import uk.gov.justice.digital.hmpps.entity.ReferenceData
import uk.gov.justice.digital.hmpps.entity.contact.ContactOutcome
import uk.gov.justice.digital.hmpps.entity.contact.ContactType
import uk.gov.justice.digital.hmpps.entity.registration.RegisterType
import uk.gov.justice.digital.hmpps.entity.sentence.DisposalType
import uk.gov.justice.digital.hmpps.entity.sentence.component.category.LicenceConditionMainCategory
import uk.gov.justice.digital.hmpps.entity.sentence.component.category.PssRequirementMainCategory
import uk.gov.justice.digital.hmpps.entity.sentence.component.category.PssRequirementSubCategory
import uk.gov.justice.digital.hmpps.entity.sentence.component.category.RequirementMainCategory
import uk.gov.justice.digital.hmpps.entity.sentence.component.manager.LicenceConditionManager
import uk.gov.justice.digital.hmpps.entity.sentence.component.manager.RequirementManager
import uk.gov.justice.digital.hmpps.entity.sentence.custody.KeyDate
import uk.gov.justice.digital.hmpps.entity.sentence.offence.OffenceEntity
import uk.gov.justice.digital.hmpps.entity.staff.*
import uk.gov.justice.digital.hmpps.integration.StatusInfo
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

object TestData {
    val AUDIT_USER = UserGenerator.generate("AccreditedProgrammesAndDelius")
    val DATASET = Dataset(id(), "OTHER")
    val GENDER = ReferenceData(id(), "M", "Male", DATASET)
    val ETHNICITY = ReferenceData(id(), "A9", "Asian or Asian British: Other", DATASET)
    val MONTHS = ReferenceData(id(), "M", "Months", DATASET)
    val ADULT_LICENCE = ReferenceData(id(), "ADL", "Released on Adult Licence", DATASET)
    val PENDING_STATUS = ReferenceData(id(), "PN", "Pending", DATASET)
    val PROVIDER = Provider(id(), "PA1", "Test Provider")
    val PDU = ProbationDeliveryUnit(id(), "PDU1", "Test PDU", PROVIDER)
    val PDU_2 = ProbationDeliveryUnit(id(), "PDU2", "A Second PDU", PROVIDER)
    val LAU = LocalAdminUnit(id(), "LAU01", "Test LAU", PDU)
    val LAU_2 = LocalAdminUnit(id(), "LAU02", "A Second LAU", PDU_2)
    val INACTIVE_PROVIDER = Provider(id(), "IPA", "Inactive Provider", selectable = false)
    val PDU_IN_INACTIVE_PROVIDER = ProbationDeliveryUnit(id(), "IPDU", "Test PDU", INACTIVE_PROVIDER)
    val AP_PROVIDER = Provider(id(), "N07", "London")
    val AP_PDU = ProbationDeliveryUnit(id(), "N07PDU", "London PDU", AP_PROVIDER)
    val AP_LAU = LocalAdminUnit(id(), "N07ACPR", "Accredited Programmes", AP_PDU)
    val AP_TEAM = Team(id(), "N07AP1", "AP Team 1", AP_LAU, listOf(), AP_PROVIDER, null)
    val AP_TEAM_FUTURE =
        Team(id(), "N07AP2", "AP Team Future", AP_LAU, listOf(), AP_PROVIDER, LocalDate.now().plusDays(14))
    val AP_TEAM_INACTIVE =
        Team(id(), "N07AP9", "AP Team Inactive", AP_LAU, listOf(), AP_PROVIDER, LocalDate.now().minusDays(1))
    val AP_STAFF = StaffGenerator.generate("N07AP01", teams = listOf(AP_TEAM), middleName = "Middle")
    val AP_STAFF_TWO = StaffGenerator.generate("N07AP03", teams = listOf(AP_TEAM), middleName = "TestTwo")
    val AP_STAFF_FUTURE = StaffGenerator.generate(
        "N07AP02",
        teams = listOf(AP_TEAM_FUTURE),
        endDate = LocalDate.now().plusDays(14),
        middleName = "Future"
    )
    val AP_STAFF_INACTIVE =
        StaffGenerator.generate("N07AP98", teams = listOf(AP_TEAM), endDate = LocalDate.now().minusDays(1))
    val AP_STAFF_INACTIVE_TEAM = StaffGenerator.generate("N07AP99", teams = listOf(AP_TEAM_INACTIVE))
    val STAFF_WITH_SHARED_CODE = Staff(
        id = id(), code = "SHARED1", forename = "Active", middleName = "Current", surname = "Staff",
        teams = listOf(), endDate = null
    )
    val EXPIRED_STAFF_WITH_SHARED_CODE = Staff(
        id = id(), code = STAFF_WITH_SHARED_CODE.code, forename = "Expired", middleName = "Previous", surname = "Staff",
        teams = listOf(), endDate = LocalDate.now().minusDays(1)
    )
    val OFFICE_LOCATION = OfficeLocation(id(), "OFFICE1", "Test Office Location", null, LAU)
    val TEAM = Team(id(), "TEAM01", "Test Team", LAU, listOf(OFFICE_LOCATION), PROVIDER, null)
    val TEAM_2 = Team(id(), "TEAM02", "A Second Team", LAU_2, listOf(), PROVIDER, null)
    val TEAM_3 = Team(id(), "TEAM03", "A Third Team", LAU_2, listOf(), PROVIDER, null)
    val STAFF = StaffGenerator.generate("STAFF01", teams = listOf(TEAM))
    val STAFF_2 = StaffGenerator.generate("STAFF02", teams = listOf(TEAM_2))
    val STAFF_3 = StaffGenerator.generate("STAFF03", teams = listOf(TEAM_3))
    val STAFF_4 = StaffGenerator.generate("STAFF04", teams = listOf(TEAM_3))
    val PERSON = PersonGenerator.generate("A000001", GENDER, ETHNICITY)
    val MANAGER = ManagerGenerator.generate(PERSON, STAFF, TEAM)
    val CA_PERSON = PersonGenerator.generate("A000002", GENDER, ETHNICITY)
    val TERMINATION_PERSON = PersonGenerator.generate("A000003", GENDER, ETHNICITY)
    val TERMINATION_PERSON_MANAGER = ManagerGenerator.generate(TERMINATION_PERSON, STAFF, TEAM)
    val USER = UserGenerator.generate("TestUser", STAFF)
    val USER_WITH_LIMITED_ACCESS = UserGenerator.generate("TestUserWithLimitedAccess")
    val RESTRICTION = RestrictionGenerator.generate(PERSON, USER)
    val EXCLUSION = ExclusionGenerator.generate(PERSON, USER_WITH_LIMITED_ACCESS)

    val REFERENCE_DATA_LIST = listOf(
        ReferenceData.REQUIREMENT_COMPLETED,
        ReferenceData.LICENCE_CONDITION_COMPLETED,
        ReferenceData.REJECTED_STATUS,
        ReferenceData.REJECTED_DECISION,
        ReferenceData.LICENCE_CONDITION_TRANSFER_REJECTION_REASON,
        ReferenceData.REQUIREMENT_TRANSFER_REJECTION_REASON,
    )
    val DATASETS = REFERENCE_DATA_LIST.map { it.datasetCode }.distinct().associateWith { Dataset(id(), it) }
    val REFERENCE_DATA = REFERENCE_DATA_LIST
        .map { ReferenceData(id(), it.code, "Description of ${it.code}", DATASETS[it.datasetCode]!!) }

    val ADULT_CUSTODY_TYPE = DisposalType(id(), "ORA Adult Custody (inc PSS)", "SC", 1)
    val CUSTODIAL_EVENT = EventGenerator.generate(PERSON, 1)
    val CUSTODIAL_SENTENCE = DisposalGenerator.generate(CUSTODIAL_EVENT, ADULT_CUSTODY_TYPE, 24, MONTHS)
    val CUSTODY = CustodyGenerator.generate(CUSTODIAL_SENTENCE)
    val RELEASE = ReleaseGenerator.generate(CUSTODY, ADULT_LICENCE)
    val TERMINATION_CUSTODIAL_EVENT = EventGenerator.generate(TERMINATION_PERSON, 1)
    val TERMINATION_CUSTODIAL_SENTENCE =
        DisposalGenerator.generate(TERMINATION_CUSTODIAL_EVENT, ADULT_CUSTODY_TYPE, 24, MONTHS)

    val UNSENTENCED_EVENT = EventGenerator.generate(PERSON, 2)

    val COMMUNITY_ORDER_TYPE = DisposalType(id(), "ORA Community Order", "SP", 1)
    val COMMUNITY_EVENT = EventGenerator.generate(PERSON, 3)
    val COMMUNITY_SENTENCE = DisposalGenerator.generate(COMMUNITY_EVENT, COMMUNITY_ORDER_TYPE, 6, MONTHS)
    val CA_COMMUNITY_EVENT = EventGenerator.generate(CA_PERSON, 1)
    val CA_COMMUNITY_SENTENCE = DisposalGenerator.generate(CA_COMMUNITY_EVENT, COMMUNITY_ORDER_TYPE, 6, MONTHS)
    val TERMINATION_COMMUNITY_EVENT = EventGenerator.generate(TERMINATION_PERSON, 1)
    val TERMINATION_COMMUNITY_SENTENCE =
        DisposalGenerator.generate(TERMINATION_COMMUNITY_EVENT, COMMUNITY_ORDER_TYPE, 6, MONTHS)

    val TWO_THIRDS_CONTACT_TYPE = ContactType(id(), ContactType.SUPERVISION_TWO_THIRDS_POINT, "Two-thirds point", false)
    val OTHER_CONTACT_TYPE = ContactType(id(), "OTHER", "Something else", false)
    val TWO_THIRDS_CONTACT =
        CUSTODIAL_EVENT.contact(TWO_THIRDS_CONTACT_TYPE, LocalDate.of(2067, 1, 1), STAFF, TEAM, PROVIDER)
    val OTHER_CONTACT = CUSTODIAL_EVENT.contact(OTHER_CONTACT_TYPE, LocalDate.of(2000, 1, 1), STAFF, TEAM, PROVIDER)
    val CONTACT_TO_HARD_DELETE =
        CUSTODIAL_EVENT.contact(OTHER_CONTACT_TYPE, LocalDate.of(2001, 1, 1), STAFF, TEAM, PROVIDER, id = id())
    val CONTACT_TO_HARD_DELETE_DOCUMENTS = listOf(
        CONTACT_TO_HARD_DELETE.document(),
        CONTACT_TO_HARD_DELETE.document(),
    )
    val CONTACT_TO_PRESERVE =
        CUSTODIAL_EVENT.contact(OTHER_CONTACT_TYPE, LocalDate.of(2002, 1, 1), STAFF, TEAM, PROVIDER, id = id())
    val CONTACT_TO_PRESERVE_DOCUMENT = CONTACT_TO_PRESERVE.document()
    val CONTACT_TO_RETRY_DELETE =
        CUSTODIAL_EVENT.contact(OTHER_CONTACT_TYPE, LocalDate.of(2003, 1, 1), STAFF, TEAM, PROVIDER, id = id())
    val CONTACT_TO_RETRY_DELETE_DOCUMENTS = listOf(
        CONTACT_TO_RETRY_DELETE.document(),
        CONTACT_TO_RETRY_DELETE.document(),
    )
    val CONTACT_TO_HARD_DELETE_ALERTS = List(2) { CONTACT_TO_HARD_DELETE.alert() }
    val CONTACT_TO_PRESERVE_ALERT = CONTACT_TO_PRESERVE.alert()
    val CONTACT_TO_RETRY_DELETE_ALERTS = List(2) { CONTACT_TO_RETRY_DELETE.alert() }
    val CONTACT_TO_HARD_DELETE_ENFORCEMENTS =
        List(2) { Enforcement(id = id(), contact = CONTACT_TO_HARD_DELETE, responseDate = null) }
    val CONTACT_TO_PRESERVE_ENFORCEMENT = Enforcement(id = id(), contact = CONTACT_TO_PRESERVE, responseDate = null)
    val CONTACT_TO_RETRY_DELETE_ENFORCEMENTS =
        List(2) { Enforcement(id = id(), contact = CONTACT_TO_RETRY_DELETE, responseDate = null) }
    val CONTACT_WITH_MISSING_ALFRESCO_ID =
        CUSTODIAL_EVENT.contact(OTHER_CONTACT_TYPE, LocalDate.of(2004, 1, 1), STAFF, TEAM, PROVIDER, id = id())
    val CONTACT_WITH_MISSING_ALFRESCO_ID_DOCUMENTS = listOf(
        CONTACT_WITH_MISSING_ALFRESCO_ID.document(),
        CONTACT_WITH_MISSING_ALFRESCO_ID.document(alfrescoId = null),
    )

    val COMPONENT_TERMINATED_CONTACT_TYPE =
        ContactType(id(), ContactType.COMPONENT_TERMINATED, "Component terminated", false)
    val COMPONENT_TRANSFER_REJECTED_CONTACT_TYPE =
        ContactType(id(), ContactType.COMPONENT_TRANSFER_REJECTED, "Component transfer rejected", false)
    val PRE_GROUP_ONE_TO_ONE_MEETING_CONTACT_TYPE =
        ContactType(id(), ContactType.PRE_GROUP_ONE_TO_ONE_MEETING, "Pre-group one-to-one meeting", false)
    val ORDER_COMPONENT_COMMENCED_CONTACT_TYPE =
        ContactType(id(), ContactType.ORDER_COMPONENT_COMMENCED, "Order component commenced", false)

    val ATTENDED_COMPLIED = ContactOutcome(id(), "ATTC", "Attended and Complied")
    val FAILED_TO_COMPLY =
        ContactOutcome(id(), "FTC", "Failed to comply", attended = false, complied = false, enforceable = true)
    val ACCEPTABLE_ABSENCE = ContactOutcome(id(), "AA", "Acceptable absence", attended = false, complied = true)
    val REFER_TO_MANAGER_CONTACT_TYPE = ContactType(id(), "ROM", "Refer to manager", false)
    val REFER_TO_MANAGER_ACTION = EnforcementAction(
        id(),
        "ROM",
        "Refer to manager",
        7,
        outstandingContactAction = true,
        REFER_TO_MANAGER_CONTACT_TYPE
    )
    val ENFORCEMENT_REVIEW_CONTACT_TYPE = ContactType(id(), "ARWS", "Review enforcement", false)

    val PSS_END_DATE_KEY_DATE_TYPE =
        ReferenceData(id(), KeyDate.POST_SENTENCE_SUPERVISION_END_DATE, "Post-sentence supervision end date", DATASET)
    val PSS_END_DATE = KeyDateGenerator.generate(CUSTODY, PSS_END_DATE_KEY_DATE_TYPE, LocalDate.of(2100, 1, 1))
    val LED_KEY_DATE_TYPE = ReferenceData(id(), KeyDate.LICENCE_EXPIRY_DATE, "Licence expiry date", DATASET)
    val LED_DATE = KeyDateGenerator.generate(CUSTODY, LED_KEY_DATE_TYPE, LocalDate.of(2050, 1, 1))
    val FTHRD_KEY_DATE_TYPE =
        ReferenceData(id(), KeyDate.FINAL_THIRD_START_DATE, "Final third start date", DATASET)

    @Suppress("unused")
    val FTHRD_DATE = KeyDateGenerator.generate(CUSTODY, FTHRD_KEY_DATE_TYPE, LocalDate.of(2075, 1, 1))

    val PSS_MAIN_TYPE = PssRequirementMainCategory(id(), "S09", "Drug Testing")
    val PSS_SUB_TYPE = PssRequirementSubCategory(id(), "TEST", "Pass drug tests")
    val PSS_REQUIREMENTS = listOf(
        PssRequirementGenerator.generate(CUSTODY, PSS_MAIN_TYPE),
        PssRequirementGenerator.generate(CUSTODY, PSS_MAIN_TYPE, PSS_SUB_TYPE)
    )
    val LICENCE_CONDITION_MAIN_TYPE = LicenceConditionMainCategory(id(), "LAP", "Licence - Accredited Programmes")
    val LICENCE_CONDITION_SUB_TYPE = ReferenceData(id(), "TEST", "To only attend specific places.", DATASET)
    val LICENCE_CONDITIONS = listOf(
        LicenceConditionGenerator.generate(CUSTODIAL_SENTENCE, LICENCE_CONDITION_MAIN_TYPE),
        LicenceConditionGenerator.generate(CUSTODIAL_SENTENCE, LICENCE_CONDITION_MAIN_TYPE, LICENCE_CONDITION_SUB_TYPE),
        LicenceConditionGenerator.generate(CUSTODIAL_SENTENCE, LICENCE_CONDITION_MAIN_TYPE, active = false),
    )
    val LICENCE_CONDITION_MANAGERS = LICENCE_CONDITIONS.map { LicenceConditionManager(id(), it, STAFF, TEAM) }

    val TERMINATION_LICENCE_CONDITION = LicenceConditionGenerator
        .generate(TERMINATION_CUSTODIAL_SENTENCE, LICENCE_CONDITION_MAIN_TYPE, LICENCE_CONDITION_SUB_TYPE)
    val TERMINATION_LICENCE_CONDITION_MANAGER =
        LicenceConditionManager(id(), TERMINATION_LICENCE_CONDITION, STAFF, TEAM)

    val INVALID_LICENCE_CONDITION_MAIN_TYPE = LicenceConditionMainCategory(id(), "SL1", "Standard 9 conditions")
    val INVALID_LICENCE_CONDITION =
        LicenceConditionGenerator.generate(CUSTODIAL_SENTENCE, INVALID_LICENCE_CONDITION_MAIN_TYPE)

    val REQUIREMENT_MAIN_TYPE = RequirementMainCategory(id(), "7", "Court - Accredited Programmes")
    val REQUIREMENT_SUB_TYPE = ReferenceData(id(), "TEST", "Building Choices", DATASET)
    val REQUIREMENTS = listOf(
        RequirementGenerator.generate(COMMUNITY_SENTENCE, REQUIREMENT_MAIN_TYPE),
        RequirementGenerator.generate(COMMUNITY_SENTENCE, REQUIREMENT_MAIN_TYPE, REQUIREMENT_SUB_TYPE),
        RequirementGenerator.generate(CA_COMMUNITY_SENTENCE, REQUIREMENT_MAIN_TYPE, REQUIREMENT_SUB_TYPE),
        RequirementGenerator.generate(COMMUNITY_SENTENCE, REQUIREMENT_MAIN_TYPE, active = false),
    )
    val REQUIREMENT_MANAGERS = REQUIREMENTS.map { RequirementManager(id(), it, STAFF, TEAM) }

    val TERMINATION_REQUIREMENTS = listOf(
        RequirementGenerator.generate(TERMINATION_COMMUNITY_SENTENCE, REQUIREMENT_MAIN_TYPE, REQUIREMENT_SUB_TYPE),
        RequirementGenerator.generate(
            TERMINATION_COMMUNITY_SENTENCE,
            REQUIREMENT_MAIN_TYPE,
            startDate = ZonedDateTime.of(2030, 1, 1, 12, 0, 0, 0, EuropeLondon),
        ),
        RequirementGenerator.generate(
            TERMINATION_COMMUNITY_SENTENCE,
            REQUIREMENT_MAIN_TYPE,
            terminationDate = ZonedDateTime.of(2030, 1, 1, 12, 0, 0, 0, EuropeLondon)
        ),
        RequirementGenerator.generate(
            TERMINATION_COMMUNITY_SENTENCE,
            REQUIREMENT_MAIN_TYPE,
            REQUIREMENT_SUB_TYPE,
            pendingTransfer = true
        )
    )
    val TERMINATION_REQUIREMENT_MANAGERS = TERMINATION_REQUIREMENTS.map { RequirementManager(id(), it, STAFF, TEAM) }
    val TERMINATION_CONTACT = TERMINATION_REQUIREMENTS[2]
        .contact(COMPONENT_TERMINATED_CONTACT_TYPE, STAFF, TEAM, PROVIDER, LocalDate.of(2030, 1, 1))

    val COMMENCEMENT_REQUIREMENT_PERSON = PersonGenerator.generate("Z900001", GENDER, ETHNICITY)
    val COMMENCEMENT_REQUIREMENT_EVENT = EventGenerator.generate(COMMENCEMENT_REQUIREMENT_PERSON, 1)
    val COMMENCEMENT_REQUIREMENT_DISPOSAL =
        DisposalGenerator.generate(COMMENCEMENT_REQUIREMENT_EVENT, COMMUNITY_ORDER_TYPE, 6, MONTHS)
    val COMMENCEMENT_REQUIREMENT =
        RequirementGenerator.generate(COMMENCEMENT_REQUIREMENT_DISPOSAL, REQUIREMENT_MAIN_TYPE, id = 900001)
    val COMMENCEMENT_REQUIREMENT_MANAGER =
        RequirementManager(id(), COMMENCEMENT_REQUIREMENT, STAFF, TEAM)

    val ALREADY_COMMENCED_REQUIREMENT_PERSON = PersonGenerator.generate("Z900002", GENDER, ETHNICITY)
    val ALREADY_COMMENCED_REQUIREMENT_EVENT = EventGenerator.generate(ALREADY_COMMENCED_REQUIREMENT_PERSON, 1)
    val ALREADY_COMMENCED_REQUIREMENT_DISPOSAL =
        DisposalGenerator.generate(ALREADY_COMMENCED_REQUIREMENT_EVENT, COMMUNITY_ORDER_TYPE, 6, MONTHS)
    val ALREADY_COMMENCED_REQUIREMENT = RequirementGenerator
        .generate(ALREADY_COMMENCED_REQUIREMENT_DISPOSAL, REQUIREMENT_MAIN_TYPE, id = 900002)
        .apply {
            commencementDate = ZonedDateTime.of(2025, 3, 25, 0, 0, 0, 0, EuropeLondon)
            notes = "Existing notes"
        }
    val ALREADY_COMMENCED_REQUIREMENT_MANAGER =
        RequirementManager(id(), ALREADY_COMMENCED_REQUIREMENT, STAFF, TEAM)

    val COMMENCEMENT_LICENCE_CONDITION_PERSON = PersonGenerator.generate("Z900004", GENDER, ETHNICITY)
    val COMMENCEMENT_LICENCE_CONDITION_EVENT =
        EventGenerator.generate(COMMENCEMENT_LICENCE_CONDITION_PERSON, 1)
    val COMMENCEMENT_LICENCE_CONDITION_DISPOSAL =
        DisposalGenerator.generate(COMMENCEMENT_LICENCE_CONDITION_EVENT, ADULT_CUSTODY_TYPE, 24, MONTHS)
    val COMMENCEMENT_LICENCE_CONDITION =
        LicenceConditionGenerator.generate(
            COMMENCEMENT_LICENCE_CONDITION_DISPOSAL, LICENCE_CONDITION_MAIN_TYPE, id = 900004
        )
    val COMMENCEMENT_LICENCE_CONDITION_MANAGER =
        LicenceConditionManager(id(), COMMENCEMENT_LICENCE_CONDITION, STAFF, TEAM)

    val REQUIREMENT_TRANSFER =
        RequirementTransferGenerator.generate(TERMINATION_REQUIREMENTS[3], PENDING_STATUS, TEAM, STAFF)

    val OFFENCES = listOf(
        OffenceEntity(id(), "036", "Kidnapping", "02", "Hijacking"),
        OffenceEntity(id(), "036", "Kidnapping", "03", "False Imprisonment"),
        OffenceEntity(id(), "036", "Kidnapping", "01", "Kidnapping")
    )
    val MAIN_OFFENCE = MainOffenceGenerator.generate(CUSTODIAL_EVENT, OFFENCES[0])
    val ADDITIONAL_OFFENCE = AdditionalOffenceGenerator.generate(CUSTODIAL_EVENT, OFFENCES[1])
    val ADDITIONAL_OFFENCE_NO_DATE = AdditionalOffenceGenerator.generate(CUSTODIAL_EVENT, OFFENCES[2], null)

    val REGISTER_TYPE = RegisterType(id(), "RVHR", "Very High RoSH")
    val REGISTER_CATEGORY = ReferenceData(id(), "I3", "IOM - Fixed", DATASET)
    val REGISTRATION = RegistrationGenerator.generate(PERSON, REGISTER_TYPE, REGISTER_CATEGORY)

    val APPOINTMENT_CONTACT_TYPE = ContactType(id(), ContactType.APPOINTMENT, "Accredited programme appointment", true)
    val IAPS_APPOINTMENT_CONTACT_TYPE = ContactType(id(), ContactType.IAPS_APPOINTMENT, "IAPS appointment", true)
    val STATUS_CONTACT_TYPES = StatusInfo.Status.entries.map { ContactType(id(), it.contactTypeCode, it.name, false) }
    val THREE_WAY_MEETING_TYPE = ContactType(id(), ContactType.THREE_WAY_MEETING, "3-way meeting", false)

    val APPOINTMENTS = REQUIREMENTS.mapIndexed { idx, r ->
        r.contact(APPOINTMENT_CONTACT_TYPE, STAFF, TEAM, PROVIDER, LocalDate.of(2030, 1, 1 + idx))
    } + LICENCE_CONDITIONS.mapIndexed { idx, lc ->
        lc.contact(APPOINTMENT_CONTACT_TYPE, STAFF, TEAM, PROVIDER, LocalDate.of(2030, 1, 1 + idx))
    }
    val RESCHEDULABLE_APPOINTMENT = REQUIREMENTS[0]
        .contact(APPOINTMENT_CONTACT_TYPE, STAFF, TEAM, PROVIDER, LocalDate.now(), LocalTime.now().minusHours(2))
        .withOutcome()
    val OUTCOME_CHANGEABLE_APPOINTMENT = LICENCE_CONDITIONS[0]
        .contact(APPOINTMENT_CONTACT_TYPE, STAFF, TEAM, PROVIDER, LocalDate.now(), LocalTime.now().minusHours(2))
        .withOutcome()
    val LEGACY_APPOINTMENT =
        REQUIREMENTS[0].contact(IAPS_APPOINTMENT_CONTACT_TYPE, STAFF, TEAM, PROVIDER, LocalDate.of(2030, 1, 3))

    val DOMAIN_EVENT_DATASET = Dataset(id(), "DOMAIN EVENT TYPE")
    val DOMAIN_EVENT_TYPES = listOf(
        "probation-case.licence-condition.terminated",
        "probation-case.requirement.terminated"
    ).map { type -> ReferenceData(id(), type, type, DOMAIN_EVENT_DATASET) }
}
