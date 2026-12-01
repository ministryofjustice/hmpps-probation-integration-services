package uk.gov.justice.digital.hmpps.entity.staff

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.IdClass
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinColumns
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.ReferenceData
import uk.gov.justice.digital.hmpps.entity.person.Person
import java.io.Serializable
import java.time.LocalDate

@Entity
@Table(name = "offender_manager")
@SQLRestriction("soft_deleted = 0")
class OffenderManager(
    @Id
    @Column(name = "offender_manager_id")
    val id: Long = 0,

    @Column(name = "end_date")
    val endDate: LocalDate? = null,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean,

    @Column(name = "active_flag", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val activeFlag: Boolean,

    @ManyToOne
    @JoinColumn(name = "offender_id")
    val person: Person,

    @Column(name = "trust_provider_flag", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val trustProviderFlag: Boolean,

    @Column(name = "staff_employee_id")
    val staffEmployeeId: Long,

    @ManyToOne
    @JoinColumns(
        JoinColumn(
            name = "trust_provider_flag",
            referencedColumnName = "trust_provider_flag",
            insertable = false,
            updatable = false,
        ),
        JoinColumn(
            name = "staff_employee_id",
            referencedColumnName = "staff_employee_id",
            insertable = false,
            updatable = false,
        ),
    )
    val officer: Officer? = null,

)

@IdClass(OfficerId::class)
@Entity
@Table(name = "officer")
class Officer(
    @Id
    @Column(name = "trust_provider_flag", columnDefinition = "number")
    val trustProviderFlag: Boolean,

    @Id
    @Column(name = "staff_employee_id")
    val staffEmployeeId: Long,

    @Column(name = "surname")
    val surname: String,

    @Column(name = "forename")
    val forename: String,

    @Column(name = "forename2")
    val middleName: String? = null,

    @ManyToOne
    @JoinColumn(name = "staff_grade_id")
    val staffGrade: ReferenceData?,

    @Column(name = "start_date")
    val startDate: LocalDate,

    @Column(name = "end_date")
    val endDate: LocalDate? = null,
)

data class OfficerId(
    val trustProviderFlag: Boolean = false,
    val staffEmployeeId: Long = 0,
) : Serializable

interface OffenderManagerRepository : JpaRepository<OffenderManager, Long> {
    fun findByPersonCrnAndEndDateIsNullAndActiveFlagIsTrue(crn: String): OffenderManager?
}