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
import uk.gov.justice.digital.hmpps.entity.overview.event.Event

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

    @ManyToOne
    @JoinColumn(name = "event_id")
    val event: Event,
)
