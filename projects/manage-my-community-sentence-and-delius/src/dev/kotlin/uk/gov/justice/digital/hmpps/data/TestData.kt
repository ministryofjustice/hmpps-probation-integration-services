package uk.gov.justice.digital.hmpps.data

import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.ATTENDED_COMPLIED_OUTCOME
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.COMMUNITY_ORDER
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.LICENCE_CONDITION_CATEGORY
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.LICENCE_CONDITION_SUBCATEGORY
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.RAR_REQUIREMENT_CATEGORY
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.RAR_REQUIREMENT_SUBCATEGORY
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.REQUIREMENT_CATEGORY
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.REQUIREMENT_SUBCATEGORY
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.UPW_REGULAR_REQUIREMENT_SUBCATEGORY
import uk.gov.justice.digital.hmpps.data.TestData.ReferenceData.UPW_REQUIREMENT_CATEGORY
import uk.gov.justice.digital.hmpps.data.TestData.RequirementData.RAR_REQUIREMENT
import uk.gov.justice.digital.hmpps.data.TestData.SentenceData.DISPOSAL
import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.*
import uk.gov.justice.digital.hmpps.entity.address.Address
import uk.gov.justice.digital.hmpps.entity.address.OfficeLocation
import uk.gov.justice.digital.hmpps.entity.address.PersonAddress
import uk.gov.justice.digital.hmpps.entity.appointment.Contact
import uk.gov.justice.digital.hmpps.entity.appointment.ContactOutcome
import uk.gov.justice.digital.hmpps.entity.appointment.ContactType
import uk.gov.justice.digital.hmpps.entity.registration.RegisterType
import uk.gov.justice.digital.hmpps.entity.registration.Registration
import uk.gov.justice.digital.hmpps.entity.sentence.*
import uk.gov.justice.digital.hmpps.entity.sentence.licencecondition.LicenceCondition
import uk.gov.justice.digital.hmpps.entity.sentence.licencecondition.LicenceConditionMainCategory
import uk.gov.justice.digital.hmpps.entity.sentence.requirement.Requirement
import uk.gov.justice.digital.hmpps.entity.sentence.requirement.RequirementMainCategory
import uk.gov.justice.digital.hmpps.entity.staff.*
import uk.gov.justice.digital.hmpps.entity.unpaidwork.UnpaidWorkAppointment
import uk.gov.justice.digital.hmpps.entity.unpaidwork.UnpaidWorkDetails
import uk.gov.justice.digital.hmpps.entity.unpaidwork.UnpaidWorkProject
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object TestData {
    object ReferenceData {
        val PREV_ADDRESS_STATUS = ReferenceData(id(), "P", "Previous Address")
        val MAIN_ADDRESS_STATUS = ReferenceData(id(), PersonAddress.MAIN_ADDRESS_STATUS, "Main Address")
        val EMERGENCY_CONTACT_TYPE = ReferenceData(id(), PersonalContact.EMERGENCY_CONTACT, "Emergency Contact")
        val HOURS = ReferenceData(id(), "H", "Hours")
        val DAYS = ReferenceData(id(), "D", "Days")
        val APPOINTMENT_CONTACT_TYPE = ContactType(id(), "COF", "Office Appointment", true)
        val NON_APPOINTMENT_CONTACT_TYPE = ContactType(id(), "CSN", "Case Note", false)
        val COMMUNITY_ORDER = DisposalType(id(), "307", "Adult Custody < 12m")
        val VIOLENT_OFFENDER_EXT_SUPN =
            DisposalType(id(), "317", "Violent Offender Ext Supn")
        val REQUIREMENT_CATEGORY = RequirementMainCategory(id(), "C", "Court - Accredited Programme", DAYS)
        val REQUIREMENT_SUBCATEGORY = ReferenceData(id(), "BC", "Building Choices")
        val REQUIREMENT_TERMINATION_REASON = ReferenceData(id(), "B", "Normal")
        val UPW_REQUIREMENT_CATEGORY = RequirementMainCategory(id(), Requirement.UPW, "Unpaid Work", HOURS)
        val UPW_REGULAR_REQUIREMENT_SUBCATEGORY = ReferenceData(id(), "W01", "Regular UPW Hours")
        val UPW_ADDITIONAL_REQUIREMENT_SUBCATEGORY = ReferenceData(id(), "W03", "Additional UPW Hours")
        val UPW_CONCURRENT_REQUIREMENT_SUBCATEGORY = ReferenceData(id(), "W06", "Hours Concurrent to another Order")
        val RAR_REQUIREMENT_CATEGORY =
            RequirementMainCategory(id(), Requirement.RAR, "Rehabilitation Activity Requirement (RAR)", DAYS)
        val RAR_REQUIREMENT_SUBCATEGORY = ReferenceData(id(), "RAR", "Rehabilitation Activity Requirement (RAR)")
        val LICENCE_CONDITION_CATEGORY =
            LicenceConditionMainCategory(id(), "ALC", "Alcohol Monitoring (Electronic Monitoring)")
        val LICENCE_CONDITION_SUBCATEGORY = ReferenceData(
            id = id(),
            code = "ALC",
            description = "You must not drink any alcohol until [END DATE]. You will need to wear an electronic tag all the time so we can check this."
        )
        val ATTENDED_COMPLIED_OUTCOME = ContactOutcome(id(), "ATTC", "Attended - Complied")
    }

    object TeamData {
        val OFFICE = OfficeLocation(
            id = id(),
            code = "N01OFF1",
            description = "Test Office",
            buildingName = "Building name",
            buildingNumber = "123",
            streetName = "High Street",
            town = "Test Town",
            district = "Test District",
            county = "Test County",
            postcode = "TE1 1ST",
            telephoneNumber = "01219991234"
        )
        val PROVIDER = Provider(id(), "N07", "London")
        val BOROUGH = Borough(id(), "N07ABC", "Test PDU")
        val DISTRICT = District(id(), "N07LAU", "Test LAU", BOROUGH)
        val TEAM = Team(id(), "N01T01", "Test Team", "01000000001", listOf(OFFICE), DISTRICT, PROVIDER)
    }

    object StaffData {
        val STAFF = Staff(id(), "N01S001", "Test", "Staff")
    }

    object PersonData {
        val DEFAULT = Person(
            id = id(),
            crn = "X000001",
            firstName = "Test",
            secondName = "Middle",
            thirdName = "Name",
            surname = "One",
            preferredName = "Tester",
            dateOfBirth = LocalDate.of(1990, 1, 1),
            telephoneNumber = "01000000001",
            mobileNumber = "07111111111",
            emailAddress = "person.one@example.com",
            manager = CommunityManager(id(), StaffData.STAFF, TeamData.TEAM),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )

        val BASIC = Person(
            id = id(),
            crn = "X000002",
            firstName = "Test",
            surname = "Two",
            dateOfBirth = LocalDate.of(1980, 1, 1),
            mobileNumber = "07222222222",
            manager = CommunityManager(id(), StaffData.STAFF, TeamData.TEAM),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )

        val SUSPENDED = Person(
            id = id(),
            crn = "X000003",
            firstName = "Test",
            surname = "Suspended",
            dateOfBirth = LocalDate.of(1970, 1, 1),
            manager = CommunityManager(id(), StaffData.STAFF, TeamData.TEAM),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )

        val LAO_RESTRICTED = Person(
            id = id(),
            crn = "X000004",
            firstName = "Test",
            surname = "Restricted",
            dateOfBirth = LocalDate.of(1985, 6, 15),
            manager = CommunityManager(id(), StaffData.STAFF, TeamData.TEAM),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )

        val UPW_REGULAR = Person(
            id = id(),
            crn = "X000005",
            firstName = "Test",
            surname = "UpwRegular",
            dateOfBirth = LocalDate.of(1988, 3, 20),
            manager = CommunityManager(id(), StaffData.STAFF, TeamData.TEAM),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )

        val UPW_CONCURRENT = Person(
            id = id(),
            crn = "X000006",
            firstName = "Test",
            surname = "UpwConcurrent",
            dateOfBirth = LocalDate.of(1987, 7, 12),
            manager = CommunityManager(id(), StaffData.STAFF, TeamData.TEAM),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )

        val UPW_NULL_SUBTYPE = Person(
            id = id(),
            crn = "X000007",
            firstName = "Test",
            surname = "UpwNullSubtype",
            dateOfBirth = LocalDate.of(1986, 9, 5),
            manager = CommunityManager(id(), StaffData.STAFF, TeamData.TEAM),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )

        val VIOLENT_OFFENDER = Person(
            id = id(),
            crn = "X000008",
            firstName = "Test",
            surname = "ViolentOffender",
            dateOfBirth = LocalDate.of(1984, 2, 2),
            manager = CommunityManager(id(), StaffData.STAFF, TeamData.TEAM),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )

        val NO_ACTIVE_EVENT = Person(
            id = id(),
            crn = "X000009",
            firstName = "Test",
            surname = "NoActiveEvent",
            dateOfBirth = LocalDate.of(1983, 3, 3),
            deceasedDate = LocalDate.of(2025, 6, 30),
            manager = CommunityManager(id(), StaffData.STAFF, TeamData.TEAM),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )
    }

    object AddressData {
        val MAIN_ADDRESS = PersonAddress(
            id = id(),
            person = PersonData.DEFAULT,
            status = ReferenceData.MAIN_ADDRESS_STATUS,
            addressNumber = "1",
            buildingName = "My Building",
            streetName = "My Street",
            town = "My Town",
            district = "My District",
            county = "My County",
            postcode = "TE1 1ST",
            lastUpdatedDatetime = ZonedDateTime.of(2025, 4, 12, 11, 15, 0, 0, ZoneId.of("UTC")),
        )
        val PREV_ADDRESS = PersonAddress(
            id = id(),
            person = PersonData.DEFAULT,
            status = ReferenceData.PREV_ADDRESS_STATUS,
            noFixedAbode = true,
            postcode = "NF1 1NF",
            lastUpdatedDatetime = ZonedDateTime.of(2025, 5, 1, 9, 15, 0, 0, ZoneId.of("UTC")),
        )
        val PLACEMENT_ADDRESS = Address(
            id = id(),
            buildingName = "Building Name",
            addressNumber = "1",
            streetName = "Street",
            town = "Town",
            county = "County",
            district = "District",
            postcode = "NE1 2SW",
            telephoneNumber = null
        )
    }

    object EmergencyContactData {
        val EMERGENCY_CONTACT = PersonalContact(
            id = id(),
            person = PersonData.DEFAULT,
            type = ReferenceData.EMERGENCY_CONTACT_TYPE,
            firstName = "Joe",
            surname = "Bloggs",
            relationship = "Sister",
            mobileNumber = "07333333333",
            emailAddress = "joe.bloggs@example.com",
            startDate = LocalDate.of(2020, 1, 1),
            lastUpdatedDatetime = ZonedDateTime.of(2025, 3, 10, 14, 30, 0, 0, ZoneId.of("UTC"))
        )
    }

    object OffenceData {
        val MAIN_OFFENCE_TYPE: Offence = Offence(id(), "TH001", "Theft")
        val ADDITIONAL_OFFENCE_TYPE: Offence = Offence(id(), "AB001", "Actual Bodily Harm")
        val MAIN_OFFENCE: MainOffence = MainOffence(id(), SentenceData.EVENT, MAIN_OFFENCE_TYPE)
        val MAIN_OFFENCE_2: MainOffence = MainOffence(id(), SentenceData.EVENT_NO_CUSTODY, MAIN_OFFENCE_TYPE)
        val BASIC_MAIN_OFFENCE: MainOffence = MainOffence(id(), SentenceData.BASIC_EVENT, MAIN_OFFENCE_TYPE)
        val SUSPENDED_MAIN_OFFENCE: MainOffence = MainOffence(id(), SentenceData.SUSPENDED_EVENT, MAIN_OFFENCE_TYPE)
        val ADDITIONAL_OFFENCE: AdditionalOffence = AdditionalOffence(id(), SentenceData.EVENT, ADDITIONAL_OFFENCE_TYPE)
        val LAO_MAIN_OFFENCE: MainOffence = MainOffence(id(), SentenceData.LAO_EVENT, MAIN_OFFENCE_TYPE)
        val UPW_REGULAR_MAIN_OFFENCE: MainOffence = MainOffence(id(), SentenceData.UPW_REGULAR_EVENT, MAIN_OFFENCE_TYPE)
        val UPW_CONCURRENT_MAIN_OFFENCE: MainOffence =
            MainOffence(id(), SentenceData.UPW_CONCURRENT_EVENT, MAIN_OFFENCE_TYPE)
        val UPW_NULL_SUBTYPE_MAIN_OFFENCE: MainOffence =
            MainOffence(id(), SentenceData.UPW_NULL_SUBTYPE_EVENT, MAIN_OFFENCE_TYPE)
    }

    object SentenceData {
        val EVENT = Event(
            id = id(),
            number = "1",
            personId = PersonData.DEFAULT.id,
        )
        val INACTIVE_EVENT = Event(
            id = id(),
            number = "2",
            personId = PersonData.DEFAULT.id,
            activeFlag = false,
        )
        val DISPOSAL = Disposal(
            id = id(),
            event = EVENT,
            type = COMMUNITY_ORDER,
            date = LocalDate.of(2024, 1, 1),
            expectedEndDate = LocalDate.of(2025, 1, 1),
            enteredExpectedEndDate = LocalDate.of(2025, 6, 1),
            lastUpdatedDatetime = ZonedDateTime.of(2026, 3, 1, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
        val CUSTODY = Custody(
            id = id(),
            disposal = DISPOSAL,
            bookingId = "38412A",
        )
        val SED_KEY_DATE_TYPE = ReferenceData(id(), "SED", "Sentence Expiry Date")
        val SED_KEY_DATE = KeyDate(
            id = id(),
            custody = CUSTODY,
            type = SED_KEY_DATE_TYPE,
            date = LocalDate.of(2025, 10, 1),
        )
        val EVENT_NO_CUSTODY = Event(
            id = id(),
            number = "2",
            personId = PersonData.DEFAULT.id,
        )
        val BASIC_EVENT = Event(
            id = id(),
            number = "1",
            personId = PersonData.BASIC.id,
        )
        val SUSPENDED_EVENT = Event(
            id = id(),
            number = "1",
            personId = PersonData.SUSPENDED.id,
        )
        val DISPOSAL_NO_CUSTODY = Disposal(
            id = id(),
            event = EVENT_NO_CUSTODY,
            type = COMMUNITY_ORDER,
            date = LocalDate.of(2024, 6, 1),
            expectedEndDate = LocalDate.of(2026, 6, 1),
            enteredExpectedEndDate = null,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 2, 1, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
        val BASIC_DISPOSAL = Disposal(
            id = id(),
            event = BASIC_EVENT,
            type = COMMUNITY_ORDER,
            date = LocalDate.of(2024, 1, 1),
            expectedEndDate = LocalDate.of(2025, 1, 1),
            enteredExpectedEndDate = null,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
        val SUSPENDED_DISPOSAL = Disposal(
            id = id(),
            event = SUSPENDED_EVENT,
            type = COMMUNITY_ORDER,
            date = LocalDate.of(2024, 1, 1),
            expectedEndDate = LocalDate.of(2025, 1, 1),
            enteredExpectedEndDate = null,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
        val LAO_EVENT = Event(
            id = id(),
            number = "1",
            personId = PersonData.LAO_RESTRICTED.id,
        )
        val LAO_DISPOSAL = Disposal(
            id = id(),
            event = LAO_EVENT,
            type = COMMUNITY_ORDER,
            date = LocalDate.of(2024, 1, 1),
            expectedEndDate = LocalDate.of(2025, 1, 1),
            enteredExpectedEndDate = null,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
        val UPW_REGULAR_EVENT = Event(
            id = id(),
            number = "1",
            personId = PersonData.UPW_REGULAR.id,
        )
        val UPW_REGULAR_DISPOSAL = Disposal(
            id = id(),
            event = UPW_REGULAR_EVENT,
            type = COMMUNITY_ORDER,
            date = LocalDate.of(2024, 3, 1),
            expectedEndDate = LocalDate.of(2025, 3, 1),
            enteredExpectedEndDate = null,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 3, 5, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
        val UPW_CONCURRENT_EVENT = Event(
            id = id(),
            number = "1",
            personId = PersonData.UPW_CONCURRENT.id,
        )
        val UPW_CONCURRENT_DISPOSAL = Disposal(
            id = id(),
            event = UPW_CONCURRENT_EVENT,
            type = COMMUNITY_ORDER,
            date = LocalDate.of(2024, 4, 1),
            expectedEndDate = LocalDate.of(2025, 4, 1),
            enteredExpectedEndDate = null,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 4, 5, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
        val UPW_NULL_SUBTYPE_EVENT = Event(
            id = id(),
            number = "1",
            personId = PersonData.UPW_NULL_SUBTYPE.id,
        )
        val UPW_NULL_SUBTYPE_DISPOSAL = Disposal(
            id = id(),
            event = UPW_NULL_SUBTYPE_EVENT,
            type = COMMUNITY_ORDER,
            date = LocalDate.of(2024, 5, 1),
            expectedEndDate = LocalDate.of(2025, 5, 1),
            enteredExpectedEndDate = null,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 5, 5, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
        val VIOLENT_OFFENDER_EVENT = Event(
            id = id(),
            number = "1",
            personId = PersonData.VIOLENT_OFFENDER.id,
        )
        val VIOLENT_OFFENDER_DISPOSAL = Disposal(
            id = id(),
            event = VIOLENT_OFFENDER_EVENT,
            type = ReferenceData.VIOLENT_OFFENDER_EXT_SUPN,
            date = LocalDate.of(2024, 1, 1),
            expectedEndDate = LocalDate.of(2027, 1, 1),
            enteredExpectedEndDate = null,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 1, 1, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
        val NO_ACTIVE_EVENT_INACTIVE_EVENT = Event(
            id = id(),
            number = "1",
            personId = PersonData.NO_ACTIVE_EVENT.id,
            activeFlag = false,
        )
        val NO_ACTIVE_EVENT_INACTIVE_DISPOSAL = Disposal(
            id = id(),
            event = NO_ACTIVE_EVENT_INACTIVE_EVENT,
            type = ReferenceData.VIOLENT_OFFENDER_EXT_SUPN,
            date = LocalDate.of(2020, 1, 1),
            expectedEndDate = LocalDate.of(2022, 1, 1),
            enteredExpectedEndDate = null,
            lastUpdatedDatetime = ZonedDateTime.of(2022, 1, 1, 12, 0, 0, 0, ZoneId.of("UTC")),
        )
    }

    object RegistrationData {
        val CONTACT_SUSPENDED_TYPE =
            RegisterType(id(), RegisterType.CONTACT_SUSPENDED_TYPE_CODE, "Contact Suspended")
        val CONTACT_SUSPENDED =
            Registration(id(), PersonData.SUSPENDED.id, CONTACT_SUSPENDED_TYPE)
        val SHPO_TYPE = RegisterType(id(), "SHPO", "Sexual Harm Prevention Order")
        val SPO_TYPE = RegisterType(id(), "SPO", "Stalking Protection Order")
        val RESTRAINING_ORDER_TYPE = RegisterType(id(), "RSTO", "Restraining Order")
        val SHPO = Registration(id(), PersonData.DEFAULT.id, SHPO_TYPE)
        val RESTRAINING_ORDER = Registration(id(), PersonData.DEFAULT.id, RESTRAINING_ORDER_TYPE)
        val DEREGISTERED_SPO = Registration(id(), PersonData.DEFAULT.id, SPO_TYPE, deregistered = true)
    }

    object RequirementData {
        val REQUIREMENT =
            Requirement(
                id(), length = null, DISPOSAL, REQUIREMENT_CATEGORY, REQUIREMENT_SUBCATEGORY,
                imposedDate = LocalDate.of(2024, 1, 1),
                expectedStartDate = LocalDate.of(2024, 1, 15),
                expectedEndDate = LocalDate.of(2025, 1, 1),
                actualStartDate = LocalDate.of(2024, 2, 1),
                actualEndDate = LocalDate.of(2025, 2, 1),
                lastUpdatedDatetime = ZonedDateTime.of(2026, 2, 15, 10, 0, 0, 0, ZoneId.of("UTC")),
            )
        val UPW_REQUIREMENT =
            Requirement(
                id(),
                length = 10,
                DISPOSAL,
                UPW_REQUIREMENT_CATEGORY,
                UPW_REGULAR_REQUIREMENT_SUBCATEGORY,
                lastUpdatedDatetime = ZonedDateTime.of(2026, 2, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
            )
        val RAR_REQUIREMENT =
            Requirement(
                id(),
                length = 15,
                DISPOSAL,
                RAR_REQUIREMENT_CATEGORY,
                RAR_REQUIREMENT_SUBCATEGORY,
                lastUpdatedDatetime = ZonedDateTime.of(2026, 2, 15, 10, 0, 0, 0, ZoneId.of("UTC"))
            )
        val TERMINATED_REQUIREMENT = Requirement(
            id = id(),
            length = 15,
            disposal = SentenceData.BASIC_DISPOSAL,
            mainCategory = REQUIREMENT_CATEGORY,
            subCategory = REQUIREMENT_SUBCATEGORY,
            actualEndDate = LocalDate.of(2026, 2, 15),
            terminationReason = ReferenceData.REQUIREMENT_TERMINATION_REASON,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 2, 15, 10, 0, 0, 0, ZoneId.of("UTC")),
            activeFlag = false,
        )
        val UPW_REGULAR_REQUIREMENT = Requirement(
            id = id(),
            length = 10,
            disposal = SentenceData.UPW_REGULAR_DISPOSAL,
            mainCategory = UPW_REQUIREMENT_CATEGORY,
            subCategory = UPW_REGULAR_REQUIREMENT_SUBCATEGORY,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 3, 6, 10, 0, 0, 0, ZoneId.of("UTC")),
        )
        val UPW_REGULAR_ADDITIONAL_REQUIREMENT = Requirement(
            id = id(),
            length = 8,
            disposal = SentenceData.UPW_REGULAR_DISPOSAL,
            mainCategory = UPW_REQUIREMENT_CATEGORY,
            subCategory = ReferenceData.UPW_ADDITIONAL_REQUIREMENT_SUBCATEGORY,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 3, 6, 10, 5, 0, 0, ZoneId.of("UTC")),
        )
        val UPW_CONCURRENT_REGULAR_REQUIREMENT = Requirement(
            id = id(),
            length = 10,
            disposal = SentenceData.UPW_CONCURRENT_DISPOSAL,
            mainCategory = UPW_REQUIREMENT_CATEGORY,
            subCategory = ReferenceData.UPW_REGULAR_REQUIREMENT_SUBCATEGORY,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 4, 6, 10, 0, 0, 0, ZoneId.of("UTC")),
        )
        val UPW_CONCURRENT_ADDITIONAL_REQUIREMENT = Requirement(
            id = id(),
            length = 8,
            disposal = SentenceData.UPW_CONCURRENT_DISPOSAL,
            mainCategory = UPW_REQUIREMENT_CATEGORY,
            subCategory = ReferenceData.UPW_ADDITIONAL_REQUIREMENT_SUBCATEGORY,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 4, 6, 10, 5, 0, 0, ZoneId.of("UTC")),
        )
        val UPW_CONCURRENT_PARALLEL_REQUIREMENT = Requirement(
            id = id(),
            length = 4,
            disposal = SentenceData.UPW_CONCURRENT_DISPOSAL,
            mainCategory = UPW_REQUIREMENT_CATEGORY,
            subCategory = ReferenceData.UPW_CONCURRENT_REQUIREMENT_SUBCATEGORY,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 4, 6, 10, 10, 0, 0, ZoneId.of("UTC")),
        )
        val UPW_NULL_SUBTYPE_REGULAR_REQUIREMENT = Requirement(
            id = id(),
            length = 10,
            disposal = SentenceData.UPW_NULL_SUBTYPE_DISPOSAL,
            mainCategory = UPW_REQUIREMENT_CATEGORY,
            subCategory = null,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 5, 6, 10, 0, 0, 0, ZoneId.of("UTC")),
        )
        val UPW_NULL_SUBTYPE_ADDITIONAL_REQUIREMENT = Requirement(
            id = id(),
            length = 8,
            disposal = SentenceData.UPW_NULL_SUBTYPE_DISPOSAL,
            mainCategory = UPW_REQUIREMENT_CATEGORY,
            subCategory = ReferenceData.UPW_ADDITIONAL_REQUIREMENT_SUBCATEGORY,
            lastUpdatedDatetime = ZonedDateTime.of(2026, 5, 6, 10, 5, 0, 0, ZoneId.of("UTC")),
        )
    }

    object LicenceConditionData {
        val LICENCE_CONDITION = LicenceCondition(
            id = id(),
            startDate = LocalDate.of(2024, 1, 1),
            commencementDate = LocalDate.of(2024, 2, 1),
            expectedEndDate = LocalDate.of(2025, 1, 1),
            disposal = DISPOSAL,
            mainCategory = LICENCE_CONDITION_CATEGORY,
            subCategory = LICENCE_CONDITION_SUBCATEGORY
        )
    }

    object UnpaidWorkData {
        val UNPAID_WORK_DETAILS = UnpaidWorkDetails(id(), DISPOSAL.id)
        val UPW_REGULAR_DETAILS = UnpaidWorkDetails(id(), SentenceData.UPW_REGULAR_DISPOSAL.id)
        val UPW_CONCURRENT_DETAILS = UnpaidWorkDetails(id(), SentenceData.UPW_CONCURRENT_DISPOSAL.id)
        val UPW_NULL_SUBTYPE_DETAILS = UnpaidWorkDetails(id(), SentenceData.UPW_NULL_SUBTYPE_DISPOSAL.id)
        val UNPAID_WORK_PROJECT_1 = UnpaidWorkProject(
            id = id(),
            name = "Project 1",
            code = "PRJ1",
            placementAddress = AddressData.PLACEMENT_ADDRESS
        )
        val PAST_UNPAID_WORK_APPOINTMENT = UnpaidWorkAppointment(
            id(), UNPAID_WORK_DETAILS, minutesCredited = 180,
            contact = AppointmentData.PAST_UPW_CONTACT,
            pickUpLocation = TeamData.OFFICE,
            project = UNPAID_WORK_PROJECT_1
        )
        val FUTURE_UNPAID_WORK_APPOINTMENT = UnpaidWorkAppointment(
            id(), UNPAID_WORK_DETAILS, minutesCredited = 180,
            contact = AppointmentData.FUTURE_UPW_CONTACT,
            pickUpLocation = TeamData.OFFICE,
            project = UNPAID_WORK_PROJECT_1
        )
        val UPW_REGULAR_APPOINTMENT = UnpaidWorkAppointment(
            id(), UPW_REGULAR_DETAILS, minutesCredited = 720,
            contact = AppointmentData.UPW_REGULAR_CONTACT,
            pickUpLocation = TeamData.OFFICE,
            project = UNPAID_WORK_PROJECT_1
        )
        val UPW_CONCURRENT_APPOINTMENT = UnpaidWorkAppointment(
            id(), UPW_CONCURRENT_DETAILS, minutesCredited = 720,
            contact = AppointmentData.UPW_CONCURRENT_CONTACT,
            pickUpLocation = TeamData.OFFICE,
            project = UNPAID_WORK_PROJECT_1
        )
        val UPW_NULL_SUBTYPE_APPOINTMENT = UnpaidWorkAppointment(
            id(), UPW_NULL_SUBTYPE_DETAILS, minutesCredited = 720,
            contact = AppointmentData.UPW_NULL_SUBTYPE_CONTACT,
            pickUpLocation = TeamData.OFFICE,
            project = UNPAID_WORK_PROJECT_1
        )
    }

    object RarData {
        val RAR_NSI = NonStatutoryIntervention(id(), RAR_REQUIREMENT.id)
        val RAR_NSI_TERMINATED = NonStatutoryIntervention(id(), RAR_REQUIREMENT.id, activeFlag = false)
        val RAR_CONTACT_1 = generate(LocalDate.of(2024, 1, 3), LocalTime.of(9, 0), LocalTime.of(10, 0))
        val RAR_CONTACT_2 = generate(LocalDate.of(2024, 1, 4), LocalTime.of(11, 0), LocalTime.of(12, 0))
        val RAR_CONTACT_3_SAME_DAY = generate(LocalDate.of(2024, 1, 4), LocalTime.of(15, 0), LocalTime.of(16, 0))
        val RAR_CONTACT_NOT_ATTENDED = generate(
            LocalDate.of(2024, 1, 5), LocalTime.of(11, 0), LocalTime.of(12, 0),
            attended = false, complied = false,
        )
        val RAR_CONTACT_TERMINATED_NSI = generate(
            LocalDate.of(2024, 1, 6), LocalTime.of(9, 0), LocalTime.of(10, 0),
            nsiId = RAR_NSI_TERMINATED.id
        )

        fun generate(
            date: LocalDate,
            startTime: LocalTime,
            endTime: LocalTime,
            type: ContactType = ReferenceData.NON_APPOINTMENT_CONTACT_TYPE,
            attended: Boolean? = true,
            complied: Boolean? = true,
            nsiId: Long = RAR_NSI.id,
        ) = Contact(
            id = id(),
            personId = PersonData.DEFAULT.id,
            eventId = SentenceData.EVENT.id,
            date = date,
            startTime = startTime,
            endTime = endTime,
            type = type,
            nsiId = nsiId,
            staff = StaffData.STAFF,
            attended = attended,
            complied = complied,
            rarActivity = true,
            notes = null,
            lastUpdatedDatetime = ZonedDateTime.now(),
        )
    }

    object AppointmentData {
        val FUTURE_APPOINTMENT = generate(
            LocalDate.of(2050, 1, 1), LocalTime.of(9, 0), LocalTime.of(9, 30),
            licenceCondition = LicenceConditionData.LICENCE_CONDITION,
        )
        val FUTURE_NO_LOCATION = generate(
            LocalDate.of(2050, 1, 1), LocalTime.of(12, 0), LocalTime.of(13, 30),
            location = null
        )
        val NON_APPOINTMENT = generate(
            LocalDate.of(2050, 1, 1), LocalTime.of(10, 0), LocalTime.of(10, 30),
            type = ReferenceData.NON_APPOINTMENT_CONTACT_TYPE,
        )
        val PAST_ATTENDED = generate(
            LocalDate.of(2020, 1, 1), LocalTime.of(15, 0), LocalTime.of(15, 30),
            attended = true, complied = true,
            outcome = ATTENDED_COMPLIED_OUTCOME
        )
        val PAST_NOT_ATTENDED = generate(
            LocalDate.of(2020, 1, 1), LocalTime.of(10, 0), LocalTime.of(10, 45),
            attended = false, complied = false,
            licenceCondition = LicenceConditionData.LICENCE_CONDITION,
        )
        val PAST_UPW_CONTACT = generate(
            LocalDate.of(2020, 1, 1), LocalTime.of(12, 30), LocalTime.of(13, 15),
            attended = false, complied = false,
        )
        val FUTURE_UPW_CONTACT = generate(
            LocalDate.of(2050, 1, 1), LocalTime.of(12, 30), LocalTime.of(13, 15),
            attended = false, complied = false,
        )
        val UPW_REGULAR_CONTACT = generate(
            LocalDate.of(2020, 2, 1), LocalTime.of(9, 0), LocalTime.of(9, 30),
            personId = PersonData.UPW_REGULAR.id,
            eventId = SentenceData.UPW_REGULAR_EVENT.id,
            attended = false, complied = false,
        )
        val UPW_CONCURRENT_CONTACT = generate(
            LocalDate.of(2020, 3, 1), LocalTime.of(9, 0), LocalTime.of(9, 30),
            personId = PersonData.UPW_CONCURRENT.id,
            eventId = SentenceData.UPW_CONCURRENT_EVENT.id,
            attended = false, complied = false,
        )
        val UPW_NULL_SUBTYPE_CONTACT = generate(
            LocalDate.of(2020, 4, 1), LocalTime.of(9, 0), LocalTime.of(9, 30),
            personId = PersonData.UPW_NULL_SUBTYPE.id,
            eventId = SentenceData.UPW_NULL_SUBTYPE_EVENT.id,
            attended = false, complied = false,
        )
        val FUTURE_INACTIVE_EVENT = generate(
            LocalDate.of(2050, 1, 1), LocalTime.of(9, 0), LocalTime.of(9, 30),
            eventId = SentenceData.INACTIVE_EVENT.id,
        )
        val PAST_INACTIVE_EVENT = generate(
            LocalDate.of(2020, 1, 1), LocalTime.of(15, 0), LocalTime.of(15, 30),
            eventId = SentenceData.INACTIVE_EVENT.id,
        )
        val PAST_NO_EVENT = generate(
            LocalDate.of(2020, 1, 1), LocalTime.of(15, 0), LocalTime.of(15, 30),
            eventId = null,
        )

        fun generate(
            date: LocalDate,
            startTime: LocalTime,
            endTime: LocalTime,
            type: ContactType = ReferenceData.APPOINTMENT_CONTACT_TYPE,
            location: OfficeLocation? = TeamData.OFFICE,
            eventId: Long? = SentenceData.EVENT.id,
            licenceCondition: LicenceCondition? = null,
            personId: Long = PersonData.DEFAULT.id,
            attended: Boolean? = null,
            complied: Boolean? = null,
            outcome: ContactOutcome? = null,
            sensitive: Boolean? = null,
        ) = Contact(
            id = id(),
            personId = personId,
            eventId = eventId,
            licenceCondition = licenceCondition,
            date = date,
            startTime = startTime,
            endTime = endTime,
            type = type,
            location = location,
            staff = StaffData.STAFF,
            attended = attended,
            complied = complied,
            outcome = outcome,
            sensitive = sensitive,
            notes = null,
            lastUpdatedDatetime = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneId.of("UTC"))
        )
    }

    object LaoData {
        val LAO_PERSON = LimitedAccessPerson(
            crn = PersonData.LAO_RESTRICTED.crn,
            exclusionMessage = null,
            restrictionMessage = null,
            id = PersonData.LAO_RESTRICTED.id
        )
        val LAO_USER = LimitedAccessUser(
            username = "LaoTestUser",
            id = id()
        )
        val RESTRICTION = Restriction(
            person = LAO_PERSON,
            user = LAO_USER,
            start = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, ZoneId.of("UTC")),
            end = null, // active (no end date)
            id = id()
        )
    }

    object UserData {
        val USER = User(
            staff = StaffData.STAFF,
            username = "test.user",
            id = id()
        )
    }
}
