package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.HomepageGenerator.Contact.Type.DRUG_TEST_APPOINTMENT
import uk.gov.justice.digital.hmpps.data.generator.HomepageGenerator.Contact.Type.PLANNED_OFFICE_VISIT
import uk.gov.justice.digital.hmpps.data.generator.HomepageGenerator.Users.STAFF
import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.caseload.Caseload
import uk.gov.justice.digital.hmpps.entity.homepage.Contact
import uk.gov.justice.digital.hmpps.entity.overview.event.Disposal
import uk.gov.justice.digital.hmpps.entity.overview.event.Event
import uk.gov.justice.digital.hmpps.entity.shared.Person.Person
import uk.gov.justice.digital.hmpps.entity.shared.contact.ContactOutcome
import uk.gov.justice.digital.hmpps.entity.shared.contact.ContactType
import uk.gov.justice.digital.hmpps.entity.shared.event.DisposalType
import uk.gov.justice.digital.hmpps.entity.shared.requirement.Requirement
import uk.gov.justice.digital.hmpps.entity.shared.user.OfficeLocation
import uk.gov.justice.digital.hmpps.entity.shared.user.Provider
import uk.gov.justice.digital.hmpps.entity.shared.user.Staff
import uk.gov.justice.digital.hmpps.entity.shared.user.Team
import uk.gov.justice.digital.hmpps.entity.shared.user.User
import java.time.LocalDate
import java.time.LocalTime

object HomepageGenerator {
    object UserPerson {
        val PERSON_1 = PersonGenerator.PERSON_1
        val PERSON_2 = PersonGenerator.PERSON_2
    }

    object Users {
        val STAFF = Staff(id(), "N01ABCD", "Test", "Staff")
        val USER = User(id(), "test.user", "Test", "User", STAFF)
        val USER_WITHOUT_STAFF = User(id(), "no-staff", "Test", "User", null)
    }

    object Teams {
        val DEFAULT = Team(
            id = id(),
            code = "N01ABC",
            description = "Test Team",
            staff = listOf(STAFF),
            provider = UserProvider.DEFAULT,
            startDate = LocalDate.of(2020, 1, 1),
        )
    }

    object UserProvider {
        val DEFAULT = Provider(id(), "N01", "Test Provider")
    }

    object UserOfficeLocation {
        val DEFAULT = OfficeLocation(id(), "Test Office")
    }

    object Caseload {
        val CASELOAD_FOR_PERSON_1 = generate(UserPerson.PERSON_1, STAFF, Teams.DEFAULT)
        val CASELOAD_FOR_PERSON_2 = generate(UserPerson.PERSON_2, STAFF, Teams.DEFAULT)

        fun generate(person: Person, staff: Staff, team: Team) =
            Caseload(
                id = id(),
                person = person,
                staff = staff,
                team = team,
                roleCode = "OM"
            )
    }

    object Requirement {
        val EVENT = Event(id = id(), number = "1", person = UserPerson.PERSON_2, activeFlag = true)
        val DISPOSAL_TYPE = DisposalType(id(), "HOMEPAGE", "Homepage order")
        val DISPOSAL = Disposal(
            id(), EVENT, 12, LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1),
            null, true, DISPOSAL_TYPE
        )
        val RAR = Requirement(id(), DISPOSAL.id, UserPerson.PERSON_2.id, mainCategory = SharedGenerator.Category.RAR)
        val UNPAID_WORK = Requirement(
            id(), DISPOSAL.id, UserPerson.PERSON_2.id, mainCategory = SharedGenerator.Category.UPW
        )
    }

    object Contact {
        object Type {
            val PLANNED_OFFICE_VISIT = ContactType(
                id = id(),
                code = "COAP",
                description = "Planned office visit",
                attendanceContact = true,
                outcomeFlag = true,
            )
            val DRUG_TEST_APPOINTMENT = ContactType(
                id = id(),
                code = "DRG",
                description = "Drug test",
                attendanceContact = true,
                outcomeFlag = true,
            )
            val EMAIL_TEXT_FROM_POP = ContactType(
                id = id(),
                code = "CMOA",
                description = "Email/text from PoP",
                attendanceContact = false,
                outcomeFlag = false,
            )
        }

        object Outcome {
            val NOT_COMPLIED = ContactOutcome(
                id = id(),
                code = "FTC",
                attendance = true,
                compliantAcceptable = false,
            )
        }

        val UPCOMING_1 = Contact(
            id = id(),
            person = UserPerson.PERSON_1,
            staff = STAFF,
            type = PLANNED_OFFICE_VISIT,
            location = UserOfficeLocation.DEFAULT,
            date = LocalDate.of(2030, 1, 1),
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(9, 30)
        )

        val UPCOMING_2 = Contact(
            id = id(),
            person = UserPerson.PERSON_2,
            staff = STAFF,
            type = DRUG_TEST_APPOINTMENT,
            location = null,
            requirement = Requirement.RAR,
            date = LocalDate.of(2030, 1, 1),
            startTime = LocalTime.of(10, 0),
            endTime = LocalTime.of(10, 30)
        )

        val REQUIRING_OUTCOME = List(6) {
            Contact(
                id = id(),
                person = UserPerson.PERSON_2,
                staff = STAFF,
                type = PLANNED_OFFICE_VISIT,
                date = LocalDate.of(2025, 1, it + 1),
                startTime = LocalTime.of(9, 0)
            )
        }

        val WITH_OUTCOME = List(2) {
            Contact(
                id = id(),
                person = UserPerson.PERSON_1,
                staff = STAFF,
                type = PLANNED_OFFICE_VISIT,
                date = LocalDate.of(2024, 1, it + 1),
                startTime = LocalTime.of(14, 0),
                outcome = SharedGenerator.Contact.Outcome.COMPLIED
            )
        }
    }
}
