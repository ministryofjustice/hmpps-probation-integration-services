package uk.gov.justice.digital.hmpps.entity.overview.requirement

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
import uk.gov.justice.digital.hmpps.entity.overview.event.Disposal

@Entity(name = "OverviewRequirement")
@Table(name = "rqmnt")
@SQLRestriction("soft_deleted = 0")
@Immutable
class Requirement(
    @Id
    @Column(name = "rqmnt_id")
    val id: Long = 0,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    @ManyToOne
    @JoinColumn(name = "disposal_id")
    val disposal: Disposal,

    @ManyToOne
    @JoinColumn(name = "rqmnt_type_main_category_id")
    val mainCategoryType: RequirementMainCategoryType,
)

