package uk.gov.justice.digital.hmpps.entity.overview.requirement

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable

@Entity(name = "OverviewRequirementMainCategoryType")
@Table(name = "r_rqmnt_type_main_category")
@Immutable
class RequirementMainCategoryType(
    @Id
    @Column(name = "rqmnt_type_main_category_id")
    val id: Long = 0,

    val code: String,
    val description: String
)