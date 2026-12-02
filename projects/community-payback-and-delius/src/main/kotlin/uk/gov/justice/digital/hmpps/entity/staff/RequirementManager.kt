package uk.gov.justice.digital.hmpps.entity.staff

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import uk.gov.justice.digital.hmpps.entity.sentence.Requirement
import uk.gov.justice.digital.hmpps.entity.toCodeDescription
import uk.gov.justice.digital.hmpps.model.RequirementManagerModel
import uk.gov.justice.digital.hmpps.model.StaffName

@Entity
@Table(name = "rqmnt_manager")
@SQLRestriction("soft_deleted = 0 and active_flag = 1")
class RequirementManager(
    @Id
    @Column(name = "rqmnt_manager_id")
    val id: Long = 0,

    @ManyToOne
    @JoinColumn(name = "allocated_staff_id")
    val staff: Staff,

    @Column(name = "active_flag", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val activeFlag: Boolean,

    @Column(name = "soft_deleted", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean,

    @OneToOne
    @JoinColumn(name = "rqmnt_id")
    val requirement: Requirement? = null,
)

fun RequirementManager.toModel() = RequirementManagerModel(
    requirementId = requirement?.id,
    name = StaffName(forename = staff.forename, surname = staff.surname, middleName = staff.middleName),
    grade = staff.grade?.toCodeDescription(),
)