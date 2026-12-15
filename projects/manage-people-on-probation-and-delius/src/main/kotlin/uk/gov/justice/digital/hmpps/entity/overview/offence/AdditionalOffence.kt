package uk.gov.justice.digital.hmpps.entity.overview.offence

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

@Entity(name = "OverviewAdditionalOffence")
@Table(name = "additional_offence")
@SQLRestriction("soft_deleted = 0")
@Immutable
class AdditionalOffence(
    @Id
    @Column(name = "additional_offence_id")
    val id: Long = 0,

    @ManyToOne
    @JoinColumn(name = "event_id")
    val event: Event,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    @ManyToOne
    @JoinColumn(name = "offence_id")
    val offence: Offence,

)