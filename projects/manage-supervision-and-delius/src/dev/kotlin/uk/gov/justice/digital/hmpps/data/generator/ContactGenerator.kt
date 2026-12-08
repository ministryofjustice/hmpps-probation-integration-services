package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.AppointmentGenerator.generateContactTypeOutcome
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.DEFAULT_BOROUGH
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.DEFAULT_DISTRICT
import uk.gov.justice.digital.hmpps.data.generator.ContactGenerator.DEFAULT_PROVIDER
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LONG_NOTE
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.E_SUP_PERSON
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.OVERVIEW
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.generateRequirement
import uk.gov.justice.digital.hmpps.datetime.EuropeLondon
import uk.gov.justice.digital.hmpps.integrations.delius.caseload.entity.Caseload
import uk.gov.justice.digital.hmpps.integrations.delius.overview.entity.*
import uk.gov.justice.digital.hmpps.integrations.delius.personalDetails.entity.ContactDocument
import uk.gov.justice.digital.hmpps.integrations.delius.referencedata.entity.ContactTypeRequirementType
import uk.gov.justice.digital.hmpps.integrations.delius.referencedata.entity.ContactTypeRequirementTypeId
import uk.gov.justice.digital.hmpps.integrations.delius.referencedata.entity.Dataset
import uk.gov.justice.digital.hmpps.integrations.delius.referencedata.entity.ReferenceData
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.LicenceCondition
import uk.gov.justice.digital.hmpps.integrations.delius.user.entity.Provider
import uk.gov.justice.digital.hmpps.integrations.delius.user.entity.User
import uk.gov.justice.digital.hmpps.integrations.delius.user.staff.entity.Staff
import uk.gov.justice.digital.hmpps.integrations.delius.user.team.entity.Team
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.util.*

object ContactGenerator {

    val DEFAULT_PROVIDER = generateProvider("N01", selectable = true)
    val DEFAULT_BOROUGH = generateBorough("N01B")
    val DEFAULT_DISTRICT = generateDistrict("N01D")
    val LOCATION_BRK_1 = generateOfficeLocation(
        code = "TVP_BRK",
        description = "Bracknell Office",
        buildingNumber = "21",
        streetName = "Some Place",
        district = "District 1",
        town = "Hearth",
        postcode = "H34 7TH",
        ldu = DEFAULT_DISTRICT,
        provider = DEFAULT_PROVIDER,
    )

    val DEFAULT_STAFF = generateStaff("N01BDT1", "John", "Smith", emptyList())
    val STAFF_1 = generateStaff("N01BDT2", "Jim", "Brown", emptyList())
    val LIMITED_ACCESS_STAFF = generateStaff("N01BDT3", "Limited", "Access", emptyList())
    val ENFORCEMENT_STAFF = generateStaff("N01BDT4", "Enforcement", "User", emptyList())

    val DEFAULT_TEAM = generateTeam(code = "TEAM11", description = "Main Team", staff = listOf(DEFAULT_STAFF, STAFF_1))

    val USER = User(
        id = IdGenerator.getAndIncrement(),
        forename = "John",
        surname = "Smith",
        staff = DEFAULT_STAFF,
        username = "JohnSmith"
    )
    val USER_1 = User(
        id = IdGenerator.getAndIncrement(),
        forename = "Jim",
        surname = "Brown",
        staff = STAFF_1,
        username = "JimBrown"
    )

    val USER_2 = User(
        id = IdGenerator.getAndIncrement(),
        forename = "Tom",
        surname = "Thorne",
        username = "TomThorne"
    )

    val LIMITED_ACCESS_USER = User(
        id = IdGenerator.getAndIncrement(),
        forename = "Limited",
        surname = "Access",
        staff = LIMITED_ACCESS_STAFF,
        username = "LimitedAccess"
    )

    val ENFORCEMENT_USER = User(
        id = IdGenerator.getAndIncrement(),
        forename = "Enforcement",
        surname = "User",
        staff = ENFORCEMENT_STAFF,
        username = "EnforcementUser"
    )

    val COMMUNICATION_CATEGORY_RD = ReferenceData(IdGenerator.getAndIncrement(), "LT", "Communication")

    val SPARKS_DATASET = Dataset(IdGenerator.getAndIncrement(), "SPARKS")
    val SPARK_1 = ReferenceData(IdGenerator.getAndIncrement(), "SPARK1", "Spark One", SPARKS_DATASET.id)
    val SPARK_2 = ReferenceData(IdGenerator.getAndIncrement(), "SPARK2", "Spark Two", SPARKS_DATASET.id)
    val NON_SELECTABLE_SPARK = ReferenceData(
        IdGenerator.getAndIncrement(),
        "SPARK3",
        "Non-selectable spark",
        SPARKS_DATASET.id,
        selectable = false,
    )

    val BREACH_CONTACT_TYPE = generateContactType("BRE02", false, "Breach Contact Type", locationRequired = "B")
    val BREACH_ENFORCEMENT_ACTION = generateEnforcementAction("BRE02", "Breach Enforcement Action", BREACH_CONTACT_TYPE)

    val APPT_CT_1 = generateContactType(
        "C089",
        true,
        "Alcohol Key Worker Session (NS)",
        contactOutcomeFlag = true,
        locationRequired = "Y"
    )
    val OTHER_CT = generateContactType(
        "XXXX",
        false,
        "Non attendance contact type",
        systemGenerated = true,
        locationRequired = "N",
        editable = false,
    )
    val APPT_CT_2 = generateContactType(
        "CODI",
        true,
        "Initial Appointment on Doorstep (NS)",
        contactOutcomeFlag = true,
        locationRequired = "Y"
    )
    val APPT_CT_3 = generateContactType(
        "CODC",
        true,
        "Planned Doorstep Contact (NS)",
        offenderContact = true,
        locationRequired = "Y",
        sparksAllowed = true,
        supervisionPackage = true
    )
    val EMAIL_POP_CT = generateContactType(
        "CMOB",
        false,
        "Email or text to person on probation",
        offenderContact = true,
        locationRequired = "N"
    )
    val EVENT_LEVEL_CT = generateContactType(
        "C326",
        false,
        "Event Level Contact",
        eventContact = true,
        locationRequired = "N"
    )
    val RQMNT_LEVEL_CT = generateContactType(
        "C204",
        false,
        "Requirement Level Contact",
        locationRequired = "N"
    )

    val RQMNT_CONTACT_TYPE = generateContactTypeRequirementType(
        RQMNT_LEVEL_CT.id,
        PersonGenerator.REQUIREMENT.mainCategory!!.id
    )

    val E_SUPERVISION_TYPE = generateContactType("ESPCHI", true, "E Supervision", locationRequired = "N")

    val ACCEPTABLE_ABSENCE = generateOutcome("OUT", "Acceptable", false, true)
    val FAILED_TO_COMPLY = generateOutcome("FTC", "Failed to Comply", false, false)
    val ATTENDED_NOT_COMPLY_OUTCOME = generateOutcome("ANC", "Attended but did not comply", true, false)

    val POSSIBLE_OUTCOME_1 =
        generateContactTypeOutcome(OTHER_CT.id, ACCEPTABLE_ABSENCE.id, OTHER_CT, ACCEPTABLE_ABSENCE)
    val POSSIBLE_OUTCOME_2 =
        generateContactTypeOutcome(APPT_CT_2.id, ACCEPTABLE_ABSENCE.id, APPT_CT_2, ACCEPTABLE_ABSENCE)
    val POSSIBLE_OUTCOME_3 =
        generateContactTypeOutcome(APPT_CT_3.id, ACCEPTABLE_ABSENCE.id, APPT_CT_3, ACCEPTABLE_ABSENCE)
    val POSSIBLE_OUTCOME_4 =
        generateContactTypeOutcome(APPT_CT_1.id, ACCEPTABLE_ABSENCE.id, APPT_CT_1, ACCEPTABLE_ABSENCE)

    val PREVIOUS_APPT_CONTACT_ABSENT = generateContact(
        OVERVIEW,
        APPT_CT_1,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).minusDays(1), EuropeLondon),
        attended = false,
        action = BREACH_ENFORCEMENT_ACTION,
        startTime = null,
        description = "previous appointment",
        outcome = ACCEPTABLE_ABSENCE,
        notes = """
            Comment added by Harry Kane on 29/10/2024 at 14:39
            ${LONG_NOTE}
            ---------------------------------------------------------
            Comment added by Tom Brady on 29/10/2024 at 14:56
            was on holiday
        """.trimIndent()

    )

    val PREVIOUS_APPT_CONTACT = generateContact(
        OVERVIEW,
        APPT_CT_1,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).minusHours(1), EuropeLondon)
    )
    val FIRST_NON_APPT_CONTACT = generateContact(
        OVERVIEW,
        OTHER_CT,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).plusHours(1), EuropeLondon),
    )
    val NON_APPT_CONTACT_WITH_RAR_REQ = Contact(
        id = IdGenerator.getAndIncrement(),
        person = OVERVIEW,
        type = OTHER_CT,
        date = LocalDate.now(),
        startTime = ZonedDateTime.now(),
        rarActivity = true,
        attended = true,
        sensitive = false,
        complied = true,
        requirement = generateRequirement(
            disposal = PersonGenerator.CUSTODY_DISPOSAL,
            subCategory = null,
            terminationDetails = null,
            mainCategory = RequirementMainCategory(
                id = IdGenerator.getAndIncrement(),
                code = "F",
                description = "F code"
            )
        ),
        notes = "Notes",
    )
    val FIRST_APPT_CONTACT = generateContact(
        OVERVIEW,
        APPT_CT_2,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).plusHours(2), EuropeLondon),
    )

    val NEXT_APPT_CONTACT = generateContact(
        OVERVIEW,
        APPT_CT_3,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).plusHours(3), EuropeLondon),
        description = "next appointment",
        licenceCondition = LicenceConditionGenerator.LC_WITH_NOTES,
        sparks = mutableListOf(SPARK_1, SPARK_2)
    )

    val PREVIOUS_COMMUNICATION_CONTACT = generateContact(
        OVERVIEW,
        OTHER_CT,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).minusDays(10), EuropeLondon),
    )

    val APPT_CONTACT_WITH_ALERT = UpdateContactOutcomeGenerator.CONTACT_10

    val E_SUPERVISION_ID: UUID = UUID.randomUUID()
    val E_SUPERVISION_CONTACT = generateContact(
        E_SUP_PERSON,
        E_SUPERVISION_TYPE,
        ZonedDateTime.now(),
        externalReference = Contact.E_SUPERVISION_PREFIXES.first() + E_SUPERVISION_ID
    )

    val COMMUNICATION_CATEGORY = generateContactCategory(OTHER_CT, COMMUNICATION_CATEGORY_RD)

    val ENFORCEMENT_CONTACT_1 = generateContact(
        PersonGenerator.ENFORCEMENT_PERSON,
        APPT_CT_1,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).minusDays(3), EuropeLondon),
        complied = false,
        outcome = FAILED_TO_COMPLY
    )
    val ENFORCEMENT_CONTACT_2 = generateContact(
        PersonGenerator.ENFORCEMENT_PERSON,
        APPT_CT_1,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).minusDays(2), EuropeLondon),
        complied = false,
        outcome = FAILED_TO_COMPLY
    )
    val ENFORCEMENT_CONTACT_3 = generateContact(
        PersonGenerator.ENFORCEMENT_PERSON,
        APPT_CT_1,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).minusDays(1), EuropeLondon),
        complied = false,
        outcome = FAILED_TO_COMPLY
    )

    val WARNING_LETTER_ENFORCEMENT_ACTION =
        generateEnforcementAction("EA02", "First Warning Letter Sent", BREACH_CONTACT_TYPE)

    val NFA_ENFORCEMENT_ACTION =
        generateEnforcementAction("NFA", "No Further Action", BREACH_CONTACT_TYPE)

    val ENFORCEMENT = generateEnforcement(ENFORCEMENT_CONTACT_1, ZonedDateTime.now(EuropeLondon).plusDays(7))
    val DUE_SOON_ENFORCEMENT = generateEnforcement(
        ENFORCEMENT_CONTACT_2,
        ZonedDateTime.now(EuropeLondon).plusDays(1)
    )
    val OVERDUE_ENFORCEMENT = generateEnforcement(
        ENFORCEMENT_CONTACT_3,
        ZonedDateTime.now(EuropeLondon).minusDays(1)
    )

    val ENFORCEMENT_CONTACT_NFA = generateContact(
        PersonGenerator.ENFORCEMENT_PERSON,
        APPT_CT_1,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).minusDays(4), EuropeLondon),
        complied = false,
        outcome = FAILED_TO_COMPLY
    )
    val NFA_ENFORCEMENT = generateEnforcement(
        ENFORCEMENT_CONTACT_NFA,
        ZonedDateTime.now(EuropeLondon).plusDays(5),
        action = NFA_ENFORCEMENT_ACTION
    )
    val ENFORCEMENT_APPOINTMENT_CONTACT = generateContact(
        PersonGenerator.ENFORCEMENT_APPOINTMENT_PERSON,
        APPT_CT_1,
        ZonedDateTime.of(LocalDateTime.now(EuropeLondon).minusDays(1), EuropeLondon),
        event = PersonGenerator.ENFORCEMENT_APPOINTMENT_EVENT
    )
    val ENFORCEMENT_APPOINTMENT_ENFORCEMENT = generateEnforcement(
        ENFORCEMENT_APPOINTMENT_CONTACT,
        ZonedDateTime.now(EuropeLondon).plusDays(14)
    )

    val INITIAL_CONTACT = generateContact(
        PersonGenerator.LINKED_CONTACT_PERSON,
        APPT_CT_1,
        ZonedDateTime.now(EuropeLondon).minusDays(14),
    )
    val LINKED_CONTACT_1 = generateContact(
        PersonGenerator.LINKED_CONTACT_PERSON,
        APPT_CT_1,
        ZonedDateTime.now(EuropeLondon).minusDays(3),
        linkedContactId = INITIAL_CONTACT.id
    )
    val LINKED_CONTACT_2 = generateContact(
        PersonGenerator.LINKED_CONTACT_PERSON,
        APPT_CT_2,
        ZonedDateTime.now(EuropeLondon).minusDays(8),
        linkedContactId = INITIAL_CONTACT.id
    )

    val CONTACT_DOCUMENT_1 = generateContactDocument(
        OVERVIEW.id,
        "B001",
        "contact.doc",
        "DOCUMENT",
        primaryKeyId = NEXT_APPT_CONTACT.id,
        contact = NEXT_APPT_CONTACT,
        sensitive = true,
        workInProgress = true
    )
    val CONTACT_DOCUMENT_2 = generateContactDocument(
        OVERVIEW.id,
        "B002",
        "contact2.doc",
        "DOCUMENT",
        primaryKeyId = NEXT_APPT_CONTACT.id,
        contact = NEXT_APPT_CONTACT
    )

    val CONTACT_DOCUMENT_3 = generateContactDocument(
        OVERVIEW.id,
        "C001",
        "dic.doc",
        "DOCUMENT",
        primaryKeyId = NEXT_APPT_CONTACT.id,
        contact = NEXT_APPT_CONTACT,
        sensitive = true,
        workInProgress = true
    )

    val UPDATABLE_CONTACT = generateContact(
        person = PersonGenerator.UPDATE_PERSON,
        contactType = ContactGenerator.EMAIL_POP_CT,
        startDateTime = ZonedDateTime.of(LocalDate.now().atTime(10, 0), EuropeLondon),
        notes = "Original notes",
        staff = DEFAULT_STAFF,
        team = DEFAULT_TEAM,
        event = PersonGenerator.UPDATE_CONTACT_EVENT
    )

    // Uses APPT_CT_1 (code "C089") which is NOT in CreateContact.Type — invalid for update
    val NON_UPDATABLE_CONTACT = generateContact(
        person = PersonGenerator.UPDATE_PERSON,
        contactType = ContactGenerator.APPT_CT_1,
        startDateTime = ZonedDateTime.of(LocalDate.now().atTime(11, 0), EuropeLondon),
        staff = DEFAULT_STAFF,
        team = DEFAULT_TEAM,
        event = PersonGenerator.UPDATE_CONTACT_EVENT
    )

    fun generateContactDocument(
        personId: Long,
        alfrescoId: String,
        name: String,
        documentType: String,
        primaryKeyId: Long? = null,
        contact: Contact?,
        sensitive: Boolean = false,
        workInProgress: Boolean? = null
    ): ContactDocument {
        val doc = ContactDocument(contact)
        doc.createdAt = ZonedDateTime.now(EuropeLondon).minusDays(16)
        doc.lastUpdated = ZonedDateTime.now(EuropeLondon).minusDays(1)
        doc.alfrescoId = alfrescoId
        doc.name = name
        doc.personId = personId
        doc.primaryKeyId = primaryKeyId
        doc.type = documentType
        doc.sensitive = sensitive
        doc.workInProgress = workInProgress
        return doc
    }

    fun generateEnforcement(
        contact: Contact,
        responseDate: ZonedDateTime? = null,
        action: EnforcementAction? = WARNING_LETTER_ENFORCEMENT_ACTION,
        id: Long = IdGenerator.getAndIncrement()
    ) = Enforcement(
        contact = contact,
        responseDate = responseDate,
        action = action,
        id = id
    )

    fun generateEnforcementAction(code: String, description: String, contactType: ContactType) =
        EnforcementAction(
            id = IdGenerator.getAndIncrement(),
            code = code,
            description = description,
            contactType = contactType,
            responseByPeriod = 0
        )

    fun generateContact(
        person: Person,
        contactType: ContactType,
        startDateTime: ZonedDateTime,
        rarActivity: Boolean? = null,
        attended: Boolean? = null,
        complied: Boolean? = null,
        sensitive: Boolean? = null,
        requirement: Requirement? = null,
        notes: String? = null,
        action: EnforcementAction? = null,
        startTime: ZonedDateTime? = ZonedDateTime.of(LocalDate.EPOCH, startDateTime.toLocalTime(), startDateTime.zone),
        event: Event = PersonGenerator.EVENT_1,
        outcome: ContactOutcome? = null,
        description: String? = null,
        licenceCondition: LicenceCondition? = null,
        alert: Boolean = false,
        team: Team = DEFAULT_TEAM,
        staff: Staff = DEFAULT_STAFF,
        externalReference: String? = null,
        linkedContactId: Long? = null,
        createdDateTime: ZonedDateTime = ZonedDateTime.now().minusDays(1),
        sparks: MutableList<ReferenceData> = mutableListOf(),
    ) = Contact(
        id = IdGenerator.getAndIncrement(),
        person = person,
        type = contactType,
        date = startDateTime.toLocalDate(),
        startTime = startTime,
        rarActivity = rarActivity,
        attended = attended,
        sensitive = sensitive,
        complied = complied,
        requirement = requirement,
        createdDateTime = createdDateTime,
        lastUpdated = ZonedDateTime.now().minusDays(1),
        lastUpdatedUser = USER,
        team = team,
        staff = staff,
        location = LOCATION_BRK_1,
        notes = notes,
        latestEnforcementAction = action,
        event = event,
        outcome = outcome,
        description = description,
        licenceCondition = licenceCondition,
        alert = alert,
        externalReference = externalReference,
        linkedContactId = linkedContactId,
        sparks = sparks,
    )

    fun generateContactAlert(
        contact: Contact,
        id: Long = IdGenerator.getAndIncrement()
    ): ContactAlert =
        ContactAlert(
            contact,
            contact.type.id,
            contact.person.id,
            OffenderManagerGenerator.OFFENDER_MANAGER_ACTIVE.team.id,
            OffenderManagerGenerator.OFFENDER_MANAGER_ACTIVE.id,
            OffenderManagerGenerator.OFFENDER_MANAGER_ACTIVE.staff,
            id = id
        )

    fun generateOutcome(code: String, description: String, attendance: Boolean, acceptable: Boolean) =
        ContactOutcome(IdGenerator.getAndIncrement(), code, description, attendance, acceptable, true)

    private fun generateContactType(
        code: String,
        attendance: Boolean,
        description: String,
        systemGenerated: Boolean = false,
        contactOutcomeFlag: Boolean = false,
        offenderContact: Boolean = false,
        eventContact: Boolean = false,
        editable: Boolean = true,
        locationRequired: String,
        sparksAllowed: Boolean = false,
        supervisionPackage: Boolean? = null,
    ) = ContactType(
        IdGenerator.getAndIncrement(),
        code,
        attendance,
        description,
        systemGenerated = systemGenerated,
        contactOutcomeFlag = contactOutcomeFlag,
        offenderContact = offenderContact,
        eventContact = eventContact,
        locationRequired = locationRequired,
        editable = editable,
        sparksAllowed = sparksAllowed,
        supervisionPackage = supervisionPackage,
    )

    private fun generateContactCategory(contactType: ContactType, contactCategory: ReferenceData) =
        ContactCategory(id = ContactCategoryId(contactType.id, category = contactCategory))

    fun generateOfficeLocation(
        code: String,
        description: String,
        buildingName: String? = null,
        buildingNumber: String? = null,
        streetName: String? = null,
        district: String? = null,
        town: String? = null,
        county: String? = null,
        postcode: String? = null,
        telephoneNumber: String? = null,
        startDate: LocalDate = LocalDate.now(),
        endDate: LocalDate? = null,
        ldu: District,
        provider: Provider,
        id: Long = IdGenerator.getAndIncrement()
    ) = OfficeLocation(
        code,
        description,
        buildingName,
        buildingNumber,
        streetName,
        district,
        town,
        county,
        postcode,
        telephoneNumber,
        startDate,
        endDate,
        ldu,
        provider,
        id
    )
}

fun generateBorough(
    code: String,
    description: String = "Description of $code",
    provider: Provider = DEFAULT_PROVIDER,
    id: Long = IdGenerator.getAndIncrement(),
) = Borough(code, description, provider, id)

fun generateDistrict(
    code: String,
    description: String = "Description of $code",
    borough: Borough = DEFAULT_BOROUGH,
    id: Long = IdGenerator.getAndIncrement()
) = District(code, description, borough, id)

fun generateProvider(
    code: String,
    description: String = "Description of $code",
    id: Long = IdGenerator.getAndIncrement(),
    endDate: LocalDate? = null,
    selectable: Boolean,
) = Provider(code, description, id, endDate, selectable = selectable)

fun generateTeam(
    code: String,
    description: String = "Description of $code",
    id: Long = IdGenerator.getAndIncrement(),
    staff: List<Staff>,
) = Team(
    id = id,
    code = code,
    description = description,
    staff = staff,
    startDate = LocalDate.now(),
    provider = DEFAULT_PROVIDER,
    district = DEFAULT_DISTRICT
)

fun generateStaff(
    code: String,
    forename: String,
    surname: String,
    caseload: List<Caseload>,
    id: Long = IdGenerator.getAndIncrement()
) = Staff(code, forename, surname, DEFAULT_PROVIDER, caseload, emptyList(), null, id)

fun generateContactTypeRequirementType(
    contactTypeId: Long,
    requirementTypeId: Long
) = ContactTypeRequirementType(
    ContactTypeRequirementTypeId(
        contactTypeId,
        requirementTypeId
    )
)
