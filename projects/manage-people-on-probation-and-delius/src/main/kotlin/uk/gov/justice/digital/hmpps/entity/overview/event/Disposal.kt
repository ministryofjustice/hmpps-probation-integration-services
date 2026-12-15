package uk.gov.justice.digital.hmpps.entity.overview.event

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import java.time.LocalDate

@Entity(name = "OverviewDisposal")
@Table(name = "disposal")
@SQLRestriction("soft_deleted = 0")
@Immutable
class Disposal(
    @Id
    @Column(name = "disposal_id")
    val id: Long = 0,

    @OneToOne
    @JoinColumn(name = "event_id")
    val event: Event,

    val length: Long?,

    val disposalDate: LocalDate,

    val notionalEndDate: LocalDate?,

    val enteredNotionalEndDate: LocalDate?,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val activeFlag: Boolean,

    @ManyToOne
    @JoinColumn(name = "disposal_type_id")
    val disposalType: DisposalType,

    @OneToMany(mappedBy = "disposal")
    val requirements: List<Requirement> = emptyList(),

    @Column(name = "soft_deleted", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,
)

@Entity(name = "OverviewDisposalType")
@Table(name = "r_disposal_type")
@Immutable
class DisposalType(
    @Id
    @Column(name = "disposal_type_id")
    val id: Long = 0,

    @Column(name = "disposal_type_code")
    val code: String,

    val description: String,
)
