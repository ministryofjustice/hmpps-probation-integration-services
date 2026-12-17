package uk.gov.justice.digital.hmpps.integrations.delius.overview.entity

import jakarta.persistence.*
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.hibernate.type.YesNoConverter
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import uk.gov.justice.digital.hmpps.integrations.delius.referencedata.entity.ReferenceData
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.Court
import java.time.LocalDate
import java.time.ZonedDateTime

@Entity
@Table(name = "event")
@SQLRestriction("soft_deleted = 0")
class Event(
    @Id
    @Column(name = "event_id")
    val id: Long,

    @Column(name = "offender_id")
    val personId: Long,

    @ManyToOne
    @JoinColumn(name = "court_id")
    val court: Court? = null,

    @Column(name = "conviction_date")
    val convictionDate: LocalDate?,

    @Column(name = "event_number")
    val eventNumber: String,

    @Column(name = "ftc_count")
    var ftcCount: Long,

    @Column(name = "in_breach", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val inBreach: Boolean,

    @Column(name = "breach_end")
    val breachEnd: LocalDate? = null,

    @OneToOne(mappedBy = "event")
    val disposal: Disposal? = null,

    @Column(name = "active_flag", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val active: Boolean = true,

    @OneToOne(mappedBy = "event")
    val mainOffence: MainOffence? = null,

    @OneToMany(mappedBy = "event")
    val additionalOffences: List<AdditionalOffence> = emptyList(),

    @Column(name = "notes", columnDefinition = "clob")
    val notes: String?,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    @CreatedDate
    @Column(name = "created_datetime")
    var dateCreated: ZonedDateTime = ZonedDateTime.now(),

    @CreatedBy
    @Column(name = "created_by_user_id")
    var createdByUserId: Long? = null,

    @LastModifiedDate
    @Column(name = "last_updated_datetime")
    var lastUpdatedDateTime: ZonedDateTime = ZonedDateTime.now(),

    @LastModifiedBy
    @Column(name = "last_updated_user_id")
    var lastUpdatedUserId: Long? = null,
) {
    fun isInactiveEvent(): Boolean = !active || disposal?.active == false
}

interface EventRepository : JpaRepository<Event, Long> {

    @Query(
        "SELECT e FROM Event e " +
            "LEFT JOIN FETCH e.disposal d " +
            "LEFT JOIN FETCH d.type t  " +
            "LEFT JOIN FETCH d.custody c " +
            "LEFT JOIN FETCH c.sentenceExpiryDate " +
            "LEFT JOIN FETCH e.mainOffence m " +
            "LEFT JOIN FETCH e.additionalOffences ao " +
            "LEFT JOIN FETCH m.offence mo " +
            "LEFT JOIN FETCH ao.offence aoo " +
            "LEFT JOIN FETCH d.terminationReason tr " +
            "LEFT JOIN FETCH d.lengthUnit lu " +
            "WHERE e.personId = :personId " +
            "ORDER BY e.dateCreated DESC"
    )
    fun findByPersonId(personId: Long): List<Event>

    fun findByIdAndActiveIsTrue(eventId: Long): Event?
}

@Entity
@Immutable
@Table(name = "disposal")
class Disposal(

    @OneToOne
    @JoinColumn(name = "event_id")
    val event: Event,

    @Column(name = "offender_id")
    val personId: Long,

    @Column(name = "disposal_date")
    val date: LocalDate,

    @Column(name = "length")
    val length: Long?,

    @Column(name = "entry_length")
    val entryLength: Long?,

    @ManyToOne
    @JoinColumn(name = "disposal_type_id")
    val type: DisposalType,

    @ManyToOne
    @JoinColumn(name = "disposal_termination_reason_id")
    val terminationReason: ReferenceData? = null,

    @ManyToOne
    @JoinColumn(name = "entry_length_units_id")
    val lengthUnit: ReferenceData? = null,

    @Column(name = "entered_notional_end_date")
    val enteredEndDate: LocalDate? = null,

    @Column(name = "notional_end_date")
    val notionalEndDate: LocalDate? = null,

    @Column(name = "termination_date")
    val terminationDate: LocalDate? = null,

    @Column(name = "active_flag", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val active: Boolean,

    @Column(name = "soft_deleted", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean,

    @OneToOne(mappedBy = "disposal")
    val custody: Custody? = null,

    @Id
    @Column(name = "disposal_id")
    val id: Long
) {
    fun expectedEndDate() = custody?.sentenceExpiryDate?.firstOrNull()?.date ?: enteredEndDate ?: notionalEndDate
}

@Entity
@Immutable
@Table(name = "r_disposal_type")
class DisposalType(

    @Column(name = "disposal_type_code")
    val code: String,

    val description: String,

    @Column(name = "sentence_type")
    val sentenceType: String? = null,

    @Column(name = "ftc_limit")
    val ftcLimit: Long? = null,

    @Column(name = "pss_rqmnt")
    @Convert(converter = YesNoConverter::class)
    val pssRequirement: Boolean? = null,

    @Column(name = "early_termination")
    @Convert(converter = YesNoConverter::class)
    val earlyTermination: Boolean? = null,

    @Id
    @Column(name = "disposal_type_id")
    val id: Long
)

@Immutable
@Table(name = "main_offence")
@Entity
@SQLRestriction("soft_deleted = 0")
class MainOffence(
    @Id
    @Column(name = "main_offence_id")
    val id: Long,

    @Column(name = "offence_count")
    val offenceCount: Long,

    @OneToOne
    @JoinColumn(name = "event_id", nullable = false)
    val event: Event,

    @Column(name = "offence_date")
    val date: LocalDate,

    @ManyToOne
    @JoinColumn(name = "offence_id")
    val offence: Offence,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false
)

@Immutable
@Table(name = "additional_offence")
@Entity
@SQLRestriction("soft_deleted = 0")
class AdditionalOffence(
    @Id
    @Column(name = "additional_offence_id")
    val id: Long,

    @Column(name = "offence_count")
    val offenceCount: Long?,

    @ManyToOne
    @JoinColumn(name = "event_id", nullable = false)
    val event: Event?,

    @Column(name = "offence_date")
    val date: LocalDate?,

    @ManyToOne
    @JoinColumn(name = "offence_id")
    val offence: Offence,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false

)

@Immutable
@Table(name = "r_offence")
@Entity
class Offence(
    @Id
    @Column(name = "offence_id")
    val id: Long,

    @Column(columnDefinition = "char(5)")
    val code: String,

    @Column
    val description: String,

    @Column(name = "main_category_description")
    val category: String
)

@Immutable
@Table(name = "custody")
@Entity(name = "OverviewCustody")
@SQLRestriction("soft_deleted = 0")
class Custody(
    @Id
    @Column(name = "custody_id")
    val id: Long,

    @OneToOne
    @JoinColumn(name = "disposal_id")
    val disposal: Disposal,

    @ManyToOne
    @JoinColumn(name = "custodial_status_id")
    val status: ReferenceData,

    @OneToMany(mappedBy = "custody")
    @SQLRestriction("key_date_type_id = (select sed.standard_reference_list_id from r_standard_reference_list sed where sed.code_value = 'SED')")
    val sentenceExpiryDate: Set<KeyDate>,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false
)

@Immutable
@Table(name = "key_date")
@Entity
@SQLRestriction("soft_deleted = 0")
class KeyDate(
    @Id
    @Column(name = "key_date_id")
    val id: Long,

    @ManyToOne
    @JoinColumn(name = "custody_id")
    val custody: Custody,

    @ManyToOne
    @JoinColumn(name = "key_date_type_id")
    val type: ReferenceData,

    @Column(name = "key_date")
    var date: LocalDate,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false
)
