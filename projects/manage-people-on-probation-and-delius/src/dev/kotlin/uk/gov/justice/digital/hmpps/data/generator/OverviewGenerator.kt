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
    val event = Event(id = id(), eventNumber = "1", personId = personId, activeFlag = true)
    val previousEvent = Event(id = id(), eventNumber = "2", personId = personId, activeFlag = false)
    val unsentencedEvent = Event(id = id(), eventNumber = "3", personId = personId, activeFlag = true)
    val deletedEvent = Event(id = id(), eventNumber = "4", personId = personId, activeFlag = false, softDeleted = true)
    val disposalType = DisposalType(id(), "TEST", "Community order")
    val disposal = Disposal(
        id(), event, 12, LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1),
        null, true, disposalType
    )
    val previousDisposal = Disposal(
        id(), previousEvent, 6, LocalDate.of(2022, 1, 1), LocalDate.of(2023, 1, 1),
        null, false, disposalType
    )
    val mainType = Offence(id(), "M", "Main offence", "M1", "Main offence subtype")
    val additionalType = Offence(id(), "A", "Additional offence", "A1", "Additional offence subtype")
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
    val otherNsi = Nsi(id(), activeFlag = true, type = otherNsiType, personId = personId, eventId = event.id)

    val attendanceType = ContactType(id(), "OV", "Overview appointment", true)
    val otherContactType = ContactType(id(), "OVOTHER", "Other contact", false)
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
    val olderMappa = registration(mappaType, mappaOne, ZonedDateTime.of(2024, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC))
    val currentMappa = registration(mappaType, mappaTwo, ZonedDateTime.of(2025, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC))
    val otherRegistration =
        registration(otherRegisterType, null, ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, ZoneOffset.UTC))

    private fun registration(type: RegisterType, category: ReferenceData?, updated: ZonedDateTime) =
        Registration(id(), personId, type, false, category, false, updated)
}
