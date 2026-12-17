package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.overview.registration.Registration
import uk.gov.justice.digital.hmpps.entity.overview.contact.Contact
import uk.gov.justice.digital.hmpps.entity.overview.custody.Custody
import uk.gov.justice.digital.hmpps.entity.overview.custody.KeyDate
import uk.gov.justice.digital.hmpps.entity.overview.event.Disposal
import uk.gov.justice.digital.hmpps.entity.overview.event.Event
import uk.gov.justice.digital.hmpps.entity.shared.compliance.Nsi
import uk.gov.justice.digital.hmpps.entity.shared.compliance.NsiType
import uk.gov.justice.digital.hmpps.entity.shared.contact.ContactOutcome
import uk.gov.justice.digital.hmpps.entity.shared.contact.ContactType
import uk.gov.justice.digital.hmpps.entity.shared.event.DisposalType
import uk.gov.justice.digital.hmpps.entity.shared.offence.AdditionalOffence
import uk.gov.justice.digital.hmpps.entity.shared.offence.MainOffence
import uk.gov.justice.digital.hmpps.entity.shared.offence.Offence
import uk.gov.justice.digital.hmpps.entity.shared.reference.ReferenceData
import uk.gov.justice.digital.hmpps.entity.shared.registration.RegisterType
import uk.gov.justice.digital.hmpps.entity.shared.requirement.Requirement
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime

object OverviewGenerator {
    private val personId = PersonGenerator.OVERVIEW.id
    val today: LocalDate = LocalDate.now()
    val EVENT = Event(id = id(), number = "1", person = PersonGenerator.OVERVIEW, activeFlag = true)
    val PREVIOUS_EVENT = Event(id = id(), number = "2", person = PersonGenerator.OVERVIEW, activeFlag = false)
    val ENDED_DISPOSAL_EVENT = Event(id = id(), number = "5", person = PersonGenerator.OVERVIEW, activeFlag = true)
    val CURRENT_ONLY_EVENT =
        Event(id = id(), number = "1", person = PersonGenerator.CURRENT_ORDER_ONLY, activeFlag = true)
    val UNSENTENCED_EVENT = Event(id = id(), number = "3", person = PersonGenerator.OVERVIEW, activeFlag = true)
    val DELETED_EVENT =
        Event(id = id(), number = "4", person = PersonGenerator.OVERVIEW, activeFlag = false, softDeleted = true)
    val DISPOSAL_TYPE = DisposalType(id(), "TEST", "Community order")
    val DISPOSAL = Disposal(
        id(), EVENT, 12, LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1),
        LocalDate.of(2026, 1, 1), true, DISPOSAL_TYPE
    )
    val CUSTODY_STATUS = ReferenceData(id(), "CUSTODY", "Custody")
    val SENTENCE_EXPIRY_TYPE = ReferenceData(id(), "SED", "Sentence expiry date")
    val OTHER_KEY_DATE_TYPE = ReferenceData(id(), "OTHER_DATE", "Other key date")
    val CUSTODY = Custody(id(), DISPOSAL, CUSTODY_STATUS)
    val SENTENCE_EXPIRY_DATE = KeyDate(id(), CUSTODY, SENTENCE_EXPIRY_TYPE, LocalDate.of(2027, 1, 1))
    val OTHER_KEY_DATE = KeyDate(id(), CUSTODY, OTHER_KEY_DATE_TYPE, LocalDate.of(2028, 1, 1))
    val DELETED_SENTENCE_EXPIRY_DATE =
        KeyDate(id(), CUSTODY, SENTENCE_EXPIRY_TYPE, LocalDate.of(2029, 1, 1), softDeleted = true)
    val PREVIOUS_DISPOSAL = Disposal(
        id(), PREVIOUS_EVENT, 6, LocalDate.of(2022, 1, 1), LocalDate.of(2023, 1, 1),
        null, false, DISPOSAL_TYPE
    )
    val ENDED_DISPOSAL = Disposal(
        id(), ENDED_DISPOSAL_EVENT, 6, LocalDate.of(2022, 1, 1), LocalDate.of(2023, 1, 1),
        LocalDate.of(2024, 1, 1), false, DISPOSAL_TYPE
    )
    val CUSTODY_WITHOUT_EXPIRY = Custody(id(), ENDED_DISPOSAL, CUSTODY_STATUS)
    val NON_EXPIRY_KEY_DATE =
        KeyDate(id(), CUSTODY_WITHOUT_EXPIRY, OTHER_KEY_DATE_TYPE, LocalDate.of(2030, 1, 1))
    val CURRENT_ONLY_DISPOSAL = Disposal(
        id(), CURRENT_ONLY_EVENT, 12, LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1),
        null, true, DISPOSAL_TYPE
    )
    val MAIN_TYPE = Offence(id(), "M", "Main offence")
    val ADDITIONAL_TYPE = Offence(id(), "A", "Additional offence")
    val MAIN_OFFENCE = MainOffence(id(), EVENT, MAIN_TYPE)
    val PREVIOUS_MAIN_OFFENCE = MainOffence(id(), PREVIOUS_EVENT, MAIN_TYPE)
    val ADDITIONAL_OFFENCE = AdditionalOffence(id(), EVENT, offence = ADDITIONAL_TYPE)
    val RAR = Requirement(
        id = id(), disposalId = DISPOSAL.id, personId = personId, mainCategory = SharedGenerator.Category.RAR
    )
    val RAR_WITHOUT_CONTACTS = Requirement(
        id = id(), disposalId = ENDED_DISPOSAL.id, personId = personId, mainCategory = SharedGenerator.Category.RAR
    )
    val DELETED_RAR = Requirement(
        id = id(), disposalId = PREVIOUS_DISPOSAL.id, personId = personId, softDeleted = true,
        mainCategory = SharedGenerator.Category.RAR
    )
    val PREVIOUS_UNPAID_WORK = Requirement(
        id = id(), disposalId = PREVIOUS_DISPOSAL.id, personId = personId, mainCategory = SharedGenerator.Category.UPW
    )

    val BREACH_TYPE = NsiType(id(), "BRE", "Breach")
    val OTHER_NSI_TYPE = NsiType(id(), "OTHER", "Other intervention")
    val ACTIVE_BREACH = Nsi(id(), activeFlag = true, type = BREACH_TYPE, personId = personId, event = EVENT)
    val INACTIVE_BREACH =
        Nsi(id(), activeFlag = false, type = BREACH_TYPE, personId = personId, event = PREVIOUS_EVENT)
    val ACTIVE_PREVIOUS_BREACH =
        Nsi(id(), activeFlag = true, type = BREACH_TYPE, personId = personId, event = ENDED_DISPOSAL_EVENT)
    val ANOTHER_PREVIOUS_BREACH =
        Nsi(id(), activeFlag = true, type = BREACH_TYPE, personId = personId, event = PREVIOUS_EVENT)
    val INACTIVE_CURRENT_BREACH =
        Nsi(id(), activeFlag = false, type = BREACH_TYPE, personId = personId, event = EVENT)
    val DELETED_PREVIOUS_BREACH =
        Nsi(
            id(),
            softDeleted = true,
            activeFlag = true,
            type = BREACH_TYPE,
            personId = personId,
            event = PREVIOUS_EVENT
        )
    val OTHER_PREVIOUS_NSI =
        Nsi(id(), activeFlag = true, type = OTHER_NSI_TYPE, personId = personId, event = PREVIOUS_EVENT)
    val CURRENT_ONLY_BREACH =
        Nsi(
            id(),
            activeFlag = true,
            type = BREACH_TYPE,
            personId = PersonGenerator.CURRENT_ORDER_ONLY.id,
            event = CURRENT_ONLY_EVENT
        )
    val OTHER_NSI = Nsi(id(), activeFlag = true, type = OTHER_NSI_TYPE, personId = personId, event = EVENT)

    val ATTENDANCE_TYPE = ContactType(
        id = id(),
        code = "OV",
        description = "Overview appointment",
        nationalStandardsContact = true,
        outcomeFlag = true,
        attendanceContact = true,
    )
    val OTHER_CONTACT_TYPE = ContactType(
        id = id(),
        code = "OVOTHER",
        description = "Other contact",
        attendanceContact = false,
    )
    val ABSENCE_OUTCOME =
        ContactOutcome(id(), compliantAcceptable = true, attendance = false, code = "ABS")
    val RESCHEDULED_OUTCOME =
        ContactOutcome(id(), compliantAcceptable = false, attendance = false, code = "RSSR")
    val UPCOMING = contact(today.plusDays(2), "Next appointment", requirementId = RAR.id)
    val LATER_UPCOMING = contact(today.plusDays(3), "Later appointment")
    val NOT_ATTENDANCE = contact(today.plusDays(1), "Not an appointment", type = OTHER_CONTACT_TYPE)
    val ALREADY_OUTCOMED = contact(
        today.plusDays(1), "Already has outcome", outcome = SharedGenerator.Contact.Outcome.COMPLIED
    )
    val DELETED_CONTACT = Contact(
        id = id(), softDeleted = true, date = today.plusDays(1), startTime = LocalTime.of(9, 0),
        description = "Deleted contact", type = ATTENDANCE_TYPE, personId = personId
    )
    val PREVIOUS_WITHOUT_OUTCOME = contact(today.minusDays(1), "Without outcome")
    val PREVIOUS_COMPLIED = contact(
        today.minusDays(2), "Complied", outcome = SharedGenerator.Contact.Outcome.COMPLIED,
        complied = true, attended = true, requirementId = RAR.id
    )
    val PREVIOUS_ABSENCE = contact(today.minusDays(3), "Acceptable absence", outcome = ABSENCE_OUTCOME)
    val PREVIOUS_RESCHEDULED = contact(today.minusDays(4), "Rescheduled", outcome = RESCHEDULED_OUTCOME)

    private fun contact(
        date: LocalDate,
        description: String,
        type: ContactType = ATTENDANCE_TYPE,
        outcome: ContactOutcome? = null,
        complied: Boolean? = null,
        attended: Boolean? = null,
        requirementId: Long? = null,
    ) = Contact(
        id = id(), date = date, startTime = LocalTime.of(10, 0), complied = complied,
        attended = attended, requirementId = requirementId, description = description, type = type,
        outcome = outcome, personId = personId
    )

    val MAPPA_TYPE = RegisterType(id(), "MAPP", "MAPPA")
    val OTHER_REGISTER_TYPE = RegisterType(id(), "OTHER", "Other registration")
    val MAPPA_ONE = ReferenceData(id(), "M1", "Level 1")
    val MAPPA_TWO = ReferenceData(id(), "M2", "Level 2")
    val OLDER_MAPPA = registration(
        type = MAPPA_TYPE,
        level = MAPPA_ONE,
        category = MAPPA_ONE,
        updated = ZonedDateTime.of(2024, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC),
    )
    val CURRENT_MAPPA = registration(
        type = MAPPA_TYPE,
        level = MAPPA_TWO,
        category = MAPPA_TWO,
        updated = ZonedDateTime.of(2025, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC),
    )
    val OTHER_REGISTRATION =
        registration(
            type = OTHER_REGISTER_TYPE,
            level = MAPPA_ONE,
            category = null,
            updated = ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC),
        )
    val UNPAID_WORK = Requirement(
        id = id(),
        disposalId = DISPOSAL.id,
        personId = personId,
        softDeleted = false,
        mainCategory = SharedGenerator.Category.UPW,
    )

    private fun registration(
        type: RegisterType,
        level: ReferenceData,
        category: ReferenceData?,
        updated: ZonedDateTime,
    ) = Registration(id(), personId, type, false, level, category, false, updated)
}
