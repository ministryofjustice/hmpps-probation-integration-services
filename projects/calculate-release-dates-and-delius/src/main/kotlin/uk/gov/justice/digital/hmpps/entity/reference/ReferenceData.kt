package uk.gov.justice.digital.hmpps.entity.reference

import jakarta.persistence.*
import org.hibernate.annotations.Immutable

@Entity
@Immutable
@Table(name = "r_standard_reference_list")
class ReferenceData(
    @Id
    @Column(name = "standard_reference_list_id")
    val id: Long,
    @Column(name = "code_value")
    val code: String,
    @ManyToOne
    @JoinColumn(name = "reference_data_master_id")
    val dataset: Dataset,
)
