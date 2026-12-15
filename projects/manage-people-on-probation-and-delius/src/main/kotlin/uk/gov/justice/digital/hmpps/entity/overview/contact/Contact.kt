package uk.gov.justice.digital.hmpps.entity.overview.contact

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.hibernate.type.YesNoConverter
import java.time.LocalDate
import java.time.LocalTime

@Entity(name = "OverviewContact")
@Table(name = "contact")
@SQLRestriction("soft_deleted = 0")
@Immutable
class Contact(
    @Id
    @Column(name = "contact_id")
    val id: Long = 0,

    @Column(name = "soft_deleted", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    @Column(name = "contact_date")
    val contactDate: LocalDate,

    @Column(name = "contact_start_time")
    val contactStartTime: LocalTime?,

    @Column(columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    var complied: Boolean? = null,

    val description: String?,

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
@Immutable
class ContactType(
    @Id
    @Column(name = "contact_type_id")
    val id: Long = 0,

    val code: String,

    val description: String,

    @Column(name = "national_standards_contact", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val nationalStandardsContact: Boolean = false,

    @Column(name = "contact_outcome_flag", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val contactOutcomeFlag: Boolean? = null,

    @Column(name = "attendance_contact", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val attendanceContact: Boolean = false,
)

@Entity(name = "OverviewContactOutcomeType")
@Table(name = "r_contact_outcome_type")
@Immutable
class ContactOutcome(
    @Id
    @Column(name = "contact_outcome_type_id")
    val id: Long = 0,

    @Column(name = "outcome_compliant_acceptable", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val outcomeCompliantAcceptable: Boolean? = null,

    @Column(name = "outcome_attendance", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val outcomeAttendance: Boolean? = null,

    val code: String,
)
