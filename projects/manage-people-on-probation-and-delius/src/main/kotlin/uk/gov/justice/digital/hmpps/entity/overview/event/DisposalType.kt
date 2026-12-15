package uk.gov.justice.digital.hmpps.entity.overview.event

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable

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