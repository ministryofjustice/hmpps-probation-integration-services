package uk.gov.justice.digital.hmpps.entity.overview.reference

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable

@Entity(name = "OverviewReferenceData")
@Table(name = "r_standard_reference_list")
@Immutable
class ReferenceData(
    @Id
    @Column(name = "standard_reference_list_id")
    val id: Long = 0,

    @Column(name = "code_value")
    val code: String,

    @Column(name = "code_description")
    val description: String,
)
