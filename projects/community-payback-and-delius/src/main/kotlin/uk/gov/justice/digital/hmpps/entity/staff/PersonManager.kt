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
import uk.gov.justice.digital.hmpps.entity.person.Person
import uk.gov.justice.digital.hmpps.entity.toCodeDescription
import uk.gov.justice.digital.hmpps.model.PersonManagerModel
import uk.gov.justice.digital.hmpps.model.StaffName

@Entity
@Table(name = "offender_manager")
@SQLRestriction("soft_deleted = 0 and active_flag = 1")
class PersonManager(
    @Id
    @Column(name = "offender_manager_id")
    val id: Long = 0,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean,

    @Column(name = "active_flag", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val activeFlag: Boolean,

    @ManyToOne
    @JoinColumn(name = "allocation_staff_id")
    val staff: Staff,

    @ManyToOne
    @JoinColumn(name = "team_id")
    val team: Team,

    @OneToOne
    @JoinColumn(name = "offender_id")
    val person: Person? = null,
)

fun PersonManager.toModel() = PersonManagerModel(
    name = StaffName(forename = staff.forename, surname = staff.surname, middleName = staff.middleName),
    grade = staff.grade?.toCodeDescription(),
)
