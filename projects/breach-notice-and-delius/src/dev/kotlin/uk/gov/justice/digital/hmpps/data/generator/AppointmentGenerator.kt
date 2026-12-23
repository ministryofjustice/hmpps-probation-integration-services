package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.DateTimeGenerator.zonedDateTime
import uk.gov.justice.digital.hmpps.data.generator.EventGenerator.DEFAULT_EVENT
import uk.gov.justice.digital.hmpps.data.generator.EventGenerator.DELETED_DOCUMENT_EVENT
import uk.gov.justice.digital.hmpps.data.generator.EventGenerator.PSS_EVENT
import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.data.generator.OfficeLocationGenerator.DEFAULT_LOCATION
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.DEFAULT_PERSON
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator.PSS_PERSON
import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator.generateContactOutcome
import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator.generateContactType
import uk.gov.justice.digital.hmpps.data.generator.StaffGenerator.DEFAULT_STAFF
import uk.gov.justice.digital.hmpps.data.generator.WarningGenerator.generateUnpaidAppointment
import uk.gov.justice.digital.hmpps.integrations.delius.*
import java.time.ZonedDateTime

object AppointmentGenerator {
    val APPOINTMENT_CONTACT_TYPE = generateContactType("APPT1", attendanceContact = true)
    val APPOINTMENT_OUTCOME = generateContactOutcome("AOUT")

    val FUTURE_APPOINTMENTS = listOf(
        generateAppointment(DEFAULT_PERSON, APPOINTMENT_CONTACT_TYPE, zonedDateTime().plusDays(7), DEFAULT_EVENT),
        generateAppointment(DEFAULT_PERSON, APPOINTMENT_CONTACT_TYPE, zonedDateTime().plusDays(14), DEFAULT_EVENT),
        generateAppointment(DEFAULT_PERSON, APPOINTMENT_CONTACT_TYPE, zonedDateTime().plusDays(21), DEFAULT_EVENT),
    )

    val UPW_APPOINTMENT = generateUnpaidAppointment(FUTURE_APPOINTMENTS[0])

    val OTHER_APPOINTMENTS = listOf(
        generateAppointment(
            DEFAULT_PERSON,
            APPOINTMENT_CONTACT_TYPE,
            zonedDateTime().plusDays(7),
            DEFAULT_EVENT,
            outcome = APPOINTMENT_OUTCOME
        ),
        generateAppointment(
            DEFAULT_PERSON,
            APPOINTMENT_CONTACT_TYPE,
            zonedDateTime().minusDays(14),
            DEFAULT_EVENT,
            outcome = APPOINTMENT_OUTCOME
        ),
        generateAppointment(
            DEFAULT_PERSON,
            APPOINTMENT_CONTACT_TYPE,
            zonedDateTime().minusDays(7),
            DEFAULT_EVENT
        ),
    )

    val PSS_APPOINTMENT = generateAppointment(
        PSS_PERSON,
        APPOINTMENT_CONTACT_TYPE,
        zonedDateTime().plusDays(7),
        event = PSS_EVENT,
        outcome = APPOINTMENT_OUTCOME
    )

    val DELETED_DOCUMENT_APPOINTMENT = generateAppointment(
        DEFAULT_PERSON,
        APPOINTMENT_CONTACT_TYPE,
        zonedDateTime().minusDays(1),
        DELETED_DOCUMENT_EVENT,
        outcome = APPOINTMENT_OUTCOME
    )

    fun generateAppointment(
        person: Person,
        type: ContactType,
        dateTime: ZonedDateTime,
        event: Event? = null,
        staff: Staff = DEFAULT_STAFF,
        location: OfficeLocation? = DEFAULT_LOCATION,
        outcome: ContactOutcome? = null,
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
}