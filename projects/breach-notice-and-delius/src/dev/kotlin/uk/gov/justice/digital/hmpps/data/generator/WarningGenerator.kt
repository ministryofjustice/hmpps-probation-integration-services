package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.DateTimeGenerator.zonedDateTime
import uk.gov.justice.digital.hmpps.data.generator.EventGenerator.DEFAULT_EVENT
import uk.gov.justice.digital.hmpps.data.generator.EventGenerator.PSS_EVENT
import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.data.generator.OfficeLocationGenerator.DEFAULT_LOCATION
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.DEFAULT_PERSON
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.PSS_PERSON
import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator.generateContactOutcome
import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator.generateContactType
import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator.generateDataset
import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator.generateReferenceData
import uk.gov.justice.digital.hmpps.data.generator.StaffGenerator.DEFAULT_STAFF
import uk.gov.justice.digital.hmpps.data.generator.StaffGenerator.UPW_STAFF
import uk.gov.justice.digital.hmpps.datetime.EuropeLondon
import uk.gov.justice.digital.hmpps.integrations.delius.*
import java.time.ZonedDateTime

object WarningGenerator {
    val DS_BREACH_NOTICE_TYPE = generateDataset(Dataset.BREACH_NOTICE_TYPE)
    val DS_BREACH_REASON = generateDataset(Dataset.BREACH_REASON)
    val DS_BREACH_CONDITION_TYPE = generateDataset(Dataset.BREACH_CONDITION_TYPE)
    val DS_BREACH_SENTENCE_TYPE = generateDataset(Dataset.BREACH_SENTENCE_TYPE)

    val NOTICE_TYPES = listOf(
        generateNoticeType("BR", "Breach Warning"),
        generateNoticeType("FI", "Final Warning"),
        generateNoticeType("NS", selectable = false),
        generateNoticeType("FO", "Formal Warning"),
    )
    val BREACH_REASONS = listOf(
        generateReason("BR01", "Failed to attend as instructed"),
        generateReason("BR02", "Attended late"),
        generateReason("BR03", "failed to comply"),
        generateReason("BR04", "attended but failed to comply", selectable = false),
    )

    val CONDITION_TYPES = listOf(
        generateCondition("2IN12"),
        generateCondition("3IN12"),
        generateCondition("3TOTAL"),
    )

    val SENTENCE_TYPES = listOf(
        generateSentenceType("CO"),
        generateSentenceType("PSS"),
        generateSentenceType("SDO"),
        generateSentenceType("SSO"),
        generateSentenceType("YO"),
    )

    val SENTENCE_TYPE_LINKED_CONDITIONS = listOf(
        generateLinkedCondition(
            SENTENCE_TYPES.first { it.code == "CO" },
            CONDITION_TYPES.first { it.code == "2IN12" }),
        generateLinkedCondition(
            SENTENCE_TYPES.first { it.code == "PSS" },
            CONDITION_TYPES.first { it.code == "2IN12" }),
        generateLinkedCondition(
            SENTENCE_TYPES.first { it.code == "SDO" },
            CONDITION_TYPES.first { it.code == "2IN12" }),
        generateLinkedCondition(
            SENTENCE_TYPES.first { it.code == "SSO" },
            CONDITION_TYPES.first { it.code == "3TOTAL" }),
        generateLinkedCondition(
            SENTENCE_TYPES.first { it.code == "YO" },
            CONDITION_TYPES.first { it.code == "3IN12" }),
    )

    val ENFORCEABLE_CONTACT_TYPE = generateContactType("ENCT")
    val ENFORCEABLE_CONTACT_OUTCOME = generateContactOutcome("ENOC", enforceable = true)
    val ENFORCEABLE_CONTACTS = listOf(3, 1, 2).map {
        generateEnforceableContact(
            DEFAULT_PERSON,
            ENFORCEABLE_CONTACT_TYPE,
            dateTime = ZonedDateTime.of(2020, 1, it, 0, 0, 0, 0, EuropeLondon),
            event = DEFAULT_EVENT,
            outcome = ENFORCEABLE_CONTACT_OUTCOME,
            description = "Enforceable Description",
            notes = "Some notes about the enforceable contact",
        )
    }

    val ENFORCEABLE_CONTACTS_UNPAID = listOf(4).map {
        generateEnforceableContact(
            DEFAULT_PERSON,
            ENFORCEABLE_CONTACT_TYPE,
            event = DEFAULT_EVENT,
            dateTime = ZonedDateTime.of(2020, 1, it, 0, 0, 0, 0, EuropeLondon),
            outcome = ENFORCEABLE_CONTACT_OUTCOME,
            description = "Unpaid Enforceable Description",
            notes = "Some notes about the enforceable contact",
        )
    }

    val UPW_APPOINTMENT = generateUnpaidAppointment(ENFORCEABLE_CONTACTS_UNPAID[0])

    val PSS_ENFORCEABLE_CONTACT = generateEnforceableContact(
        PSS_PERSON,
        ENFORCEABLE_CONTACT_TYPE,
        event = PSS_EVENT,
        outcome = ENFORCEABLE_CONTACT_OUTCOME,
        description = "Enforceable Description",
        notes = "Some notes about the enforceable contact",
    )

    fun generateNoticeType(
        code: String,
        description: String = "Description of $code",
        dataset: Dataset = DS_BREACH_NOTICE_TYPE,
        selectable: Boolean = true,
        id: Long = IdGenerator.getAndIncrement()
    ) = generateReferenceData(dataset, code, description, selectable, id)

    fun generateReason(
        code: String,
        description: String = "Description of $code",
        dataset: Dataset = DS_BREACH_REASON,
        selectable: Boolean = true,
        id: Long = IdGenerator.getAndIncrement()
    ) = generateReferenceData(dataset, code, description, selectable, id)

    fun generateCondition(
        code: String,
        description: String = "Description of $code",
        dataset: Dataset = DS_BREACH_CONDITION_TYPE,
        selectable: Boolean = true,
        id: Long = IdGenerator.getAndIncrement()
    ) = generateReferenceData(dataset, code, description, selectable, id)

    fun generateSentenceType(
        code: String,
        description: String = "Description of $code",
        dataset: Dataset = DS_BREACH_SENTENCE_TYPE,
        selectable: Boolean = true,
        id: Long = IdGenerator.getAndIncrement()
    ) = generateReferenceData(dataset, code, description, selectable, id)

    fun generateLinkedCondition(
        sentenceType: ReferenceData,
        condition: ReferenceData,
    ) = LinkedList(
        LinkedListId(sentenceType.id, condition.id),
        sentenceType,
        condition
    )

    fun generateEnforceableContact(
        person: Person,
        type: ContactType,
        dateTime: ZonedDateTime = zonedDateTime().minusDays(1),
        event: Event? = null,
        staff: Staff = DEFAULT_STAFF,
        location: OfficeLocation? = DEFAULT_LOCATION,
        outcome: ContactOutcome?,
        description: String? = null,
        notes: String? = null,
        softDeleted: Boolean = false,
        id: Long = id()
    ) = Contact(
        person = person,
        type = type,
        date = dateTime.toLocalDate(),
        startTime = dateTime,
        event = event,
        staff = staff,
        location = location,
        outcome = outcome,
        description = description,
        notes = notes,
        softDeleted = softDeleted,
        id = id
    )

    fun generateUnpaidAppointment(
        contact: Contact,
    ) = UpwAppointment(
        id = id(),
        contact = contact,
        staff = UPW_STAFF,
        upwDetailsId = id()
    )
}