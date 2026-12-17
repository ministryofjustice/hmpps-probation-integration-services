package uk.gov.justice.digital.hmpps.entity.shared.requirement

import jakarta.persistence.*
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter

@Entity
@Immutable
@Table(name = "rqmnt")
@SQLRestriction("soft_deleted = 0")
class Requirement(
    @Id
    @Column(name = "rqmnt_id")
    val id: Long,

    @Column(name = "disposal_id")
    val disposalId: Long,

    @Column(name = "offender_id")
    val personId: Long,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    @ManyToOne
    @JoinColumn(name = "rqmnt_type_main_category_id")
    val mainCategory: RequirementMainCategory? = null,
) {
    fun isRar() = mainCategory?.code == "F"
}