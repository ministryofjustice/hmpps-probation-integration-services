package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.overview.Registration.RegisterType
import uk.gov.justice.digital.hmpps.entity.overview.Registration.Registration
import uk.gov.justice.digital.hmpps.entity.overview.compliance.Nsi
import uk.gov.justice.digital.hmpps.entity.overview.compliance.NsiType
import uk.gov.justice.digital.hmpps.entity.overview.contact.Contact
import uk.gov.justice.digital.hmpps.entity.overview.contact.ContactOutcome
import uk.gov.justice.digital.hmpps.entity.overview.contact.ContactType
import uk.gov.justice.digital.hmpps.entity.overview.event.AdditionalOffence
import uk.gov.justice.digital.hmpps.entity.overview.event.Disposal
import uk.gov.justice.digital.hmpps.entity.overview.event.DisposalType
import uk.gov.justice.digital.hmpps.entity.overview.event.Event
import uk.gov.justice.digital.hmpps.entity.overview.event.MainOffence
import uk.gov.justice.digital.hmpps.entity.overview.event.Offence
import uk.gov.justice.digital.hmpps.entity.overview.event.Requirement
import uk.gov.justice.digital.hmpps.entity.overview.event.RequirementMainCategoryType
import uk.gov.justice.digital.hmpps.entity.overview.reference.ReferenceData
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime

object OverviewGenerator {
    private val personId = PersonGenerator.OVERVIEW.id
    val today: LocalDate = LocalDate.now()
    val event = Event(id = id(), eventNumber = "1", person = PersonGenerator.OVERVIEW, activeFlag = true)
    val previousEvent = Event(id = id(), eventNumber = "2", person = PersonGenerator.OVERVIEW, activeFlag = false)
    val endedDisposalEvent = Event(id = id(), eventNumber = "5", person = PersonGenerator.OVERVIEW, activeFlag = true)
    val currentOnlyEvent =
        Event(id = id(), eventNumber = "1", person = PersonGenerator.CURRENT_ORDER_ONLY, activeFlag = true)
    val unsentencedEvent = Event(id = id(), eventNumber = "3", person = PersonGenerator.OVERVIEW, activeFlag = true)
    val deletedEvent =
        Event(id = id(), eventNumber = "4", person = PersonGenerator.OVERVIEW, activeFlag = false, softDeleted = true)
    val disposalType = DisposalType(id(), "TEST", "Community order")
    val disposal = Disposal(
        id(), event, 12, LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1),
        null, true, disposalType
    )
    val previousDisposal = Disposal(
        id(), previousEvent, 6, LocalDate.of(2022, 1, 1), LocalDate.of(2023, 1, 1),
        null, false, disposalType
    )
    val endedDisposal = Disposal(
        id(), endedDisposalEvent, 6, LocalDate.of(2022, 1, 1), LocalDate.of(2023, 1, 1),
        null, false, disposalType
    )
    val currentOnlyDisposal = Disposal(
        id(), currentOnlyEvent, 12, LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1),
        null, true, disposalType
    )
    val mainType = Offence(id(), "M", "Main offence")
    val additionalType = Offence(id(), "A", "Additional offence")
    val mainOffence = MainOffence(id(), event, mainType)
    val previousMainOffence = MainOffence(id(), previousEvent, mainType)
    val additionalOffence = AdditionalOffence(id(), event, offence = additionalType)
    val rarCategory = RequirementMainCategoryType(id(), "F", "Rehabilitation activity")
    val rar = Requirement(id = id(), disposal = disposal, mainCategoryType = rarCategory)

    val breachType = NsiType(id(), "BRE", "Breach")
    val otherNsiType = NsiType(id(), "OTHER", "Other intervention")
    val activeBreach = Nsi(id(), activeFlag = true, type = breachType, personId = personId, eventId = event.id)
    val inactiveBreach =
        Nsi(id(), activeFlag = false, type = breachType, personId = personId, eventId = previousEvent.id)
    val activePreviousBreach =
        Nsi(id(), activeFlag = true, type = breachType, personId = personId, eventId = endedDisposalEvent.id)
    val anotherPreviousBreach =
        Nsi(id(), activeFlag = true, type = breachType, personId = personId, eventId = previousEvent.id)
    val inactiveCurrentBreach =
        Nsi(id(), activeFlag = false, type = breachType, personId = personId, eventId = event.id)
    val deletedPreviousBreach =
        Nsi(
            id(),
            softDeleted = true,
            activeFlag = true,
            type = breachType,
            personId = personId,
            eventId = previousEvent.id
        )
    val otherPreviousNsi =
        Nsi(id(), activeFlag = true, type = otherNsiType, personId = personId, eventId = previousEvent.id)
    val currentOnlyBreach =
        Nsi(
            id(),
            activeFlag = true,
            type = breachType,
            personId = PersonGenerator.CURRENT_ORDER_ONLY.id,
            eventId = currentOnlyEvent.id
        )
    val otherNsi = Nsi(id(), activeFlag = true, type = otherNsiType, personId = personId, eventId = event.id)

    val attendanceType = ContactType(
        id = id(),
        code = "OV",
        description = "Overview appointment",
        nationalStandardsContact = true,
        contactOutcomeFlag = true,
        attendanceContact = true,
    )
    val otherContactType = ContactType(
        id = id(),
        code = "OVOTHER",
        description = "Other contact",
        attendanceContact = false,
    )
    val compliedOutcome =
        ContactOutcome(id(), outcomeCompliantAcceptable = true, outcomeAttendance = true, code = "ATTC")
    val absenceOutcome =
        ContactOutcome(id(), outcomeCompliantAcceptable = true, outcomeAttendance = false, code = "ABS")
    val rescheduledOutcome =
        ContactOutcome(id(), outcomeCompliantAcceptable = false, outcomeAttendance = false, code = "RSSR")
    val upcoming = contact(today.plusDays(2), "Next appointment")
    val laterUpcoming = contact(today.plusDays(3), "Later appointment")
    val notAttendance = contact(today.plusDays(1), "Not an appointment", type = otherContactType)
    val alreadyOutcomed = contact(today.plusDays(1), "Already has outcome", outcome = compliedOutcome)
    val deletedContact = Contact(
        id = id(), softDeleted = true, contactDate = today.plusDays(1), contactStartTime = LocalTime.of(9, 0),
        description = "Deleted contact", contactType = attendanceType, personId = personId
    )
    val previousWithoutOutcome = contact(today.minusDays(1), "Without outcome")
    val previousComplied = contact(today.minusDays(2), "Complied", outcome = compliedOutcome, complied = true)
    val previousAbsence = contact(today.minusDays(3), "Acceptable absence", outcome = absenceOutcome)
    val previousRescheduled = contact(today.minusDays(4), "Rescheduled", outcome = rescheduledOutcome)

    private fun contact(
        date: LocalDate,
        description: String,
        type: ContactType = attendanceType,
        outcome: ContactOutcome? = null,
        complied: Boolean? = null,
    ) = Contact(
        id = id(), contactDate = date, contactStartTime = LocalTime.of(10, 0), complied = complied,
        description = description, contactType = type, contactOutcome = outcome, personId = personId
    )

    val mappaType = RegisterType("MAPP", "MAPPA", id())
    val otherRegisterType = RegisterType("OTHER", "Other registration", id())
    val mappaOne = ReferenceData(id(), "M1", "Level 1")
    val mappaTwo = ReferenceData(id(), "M2", "Level 2")
    val olderMappa = registration(
        type = mappaType,
        level = mappaOne,
        category = mappaOne,
        updated = ZonedDateTime.of(2024, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC),
    )
    val currentMappa = registration(
        type = mappaType,
        level = mappaTwo,
        category = mappaTwo,
        updated = ZonedDateTime.of(2025, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC),
    )
    val otherRegistration =
        registration(
            type = otherRegisterType,
            level = mappaOne,
            category = null,
            updated = ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC),
        )

    private fun registration(
        type: RegisterType,
        level: ReferenceData,
        category: ReferenceData?,
        updated: ZonedDateTime,
    ) = Registration(id(), personId, type, false, level, category, false, updated)
}
