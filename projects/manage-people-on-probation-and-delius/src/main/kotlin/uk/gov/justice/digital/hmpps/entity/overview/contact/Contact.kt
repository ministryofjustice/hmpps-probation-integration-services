package uk.gov.justice.digital.hmpps.entity.overview.contact

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.hibernate.type.YesNoConverter
import uk.gov.justice.digital.hmpps.entity.shared.Person.Person
import java.time.LocalDate
import java.time.ZonedDateTime

@Entity(name = "OverviewContact")
@Table(name = "contact")
@SQLRestriction("soft_deleted = 0")
class Contact(
    @Id
    @Column(name = "contact_id")
    val id: Long = 0,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    val contactDate: LocalDate,

    val contactStartTime: ZonedDateTime,

    @Column(columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    var complied: Boolean? = null,

    val description: String,

    @ManyToOne
    @JoinColumn(name = "contact_type_id")
    val contactType: ContactType,

    @ManyToOne
    @JoinColumn(name = "contact_outcome_type_id")
    val contactOutcome: ContactOutcome? = null,

    @Column(name = "offender_id")
    val personId: Long,
)


@Entity(name = "OverviewContactType")
@Table(name = "r_contact_type")
class ContactType(
    @Id
    @Column(name = "contact_type_id")
    val id: Long = 0,

    val code: String,

    val description: String,

    @Column(columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val attendanceContact: Boolean = false,
)

@Entity(name = "OverviewContactOutcomeType")
@Table(name = "r_contact_outcome_type")
class ContactOutcome(
    @Id
    @Column(name = "contact_outcome_type_id")
    val id: Long = 0,

    @Column(columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val outcomeCompliantAcceptable: Boolean = false,

    @Column(columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val outcomeAttendance: Boolean = false,

    val code: String,
)

