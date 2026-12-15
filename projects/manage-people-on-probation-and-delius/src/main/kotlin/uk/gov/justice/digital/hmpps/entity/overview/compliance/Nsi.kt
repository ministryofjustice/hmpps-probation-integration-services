package uk.gov.justice.digital.hmpps.entity.overview.compliance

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

@Entity(name = "OverviewNsi")
@Table(name = "nsi")
@SQLRestriction("soft_deleted = 0")
@Immutable
class Nsi(
    @Id
    @Column(name = "nsi_id")
    val id: Long = 0,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val activeFlag: Boolean = false,

    @ManyToOne
    @JoinColumn(name = "nsi_type_id")
    val type: NsiType,

    @Column(name = "offender_id")
    val personId: Long,

    val eventId: Long,
)

@Immutable
@Entity
@Table(name = "r_nsi_type")
class NsiType(
    @Id
    @Column(name = "nsi_type_id")
    val id: Long = 0,

    val code: String,

    val description: String,
)