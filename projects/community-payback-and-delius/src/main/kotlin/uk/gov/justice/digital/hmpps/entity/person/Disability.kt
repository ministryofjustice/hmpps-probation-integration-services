package uk.gov.justice.digital.hmpps.entity.person

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.Lob
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.springframework.data.jpa.repository.JpaRepository
import uk.gov.justice.digital.hmpps.entity.ReferenceData
import java.time.LocalDate

@Entity
@Immutable
@Table(name = "disability")
@SQLRestriction("soft_deleted = 0")
class Disability(
    @Id
    @Column(name = "disability_id")
    val id: Long = 0,

    @Column(name = "start_date")
    val startDate: LocalDate? = null,

    @Column(name = "finish_date")
    val endDate: LocalDate? = null,

    @Lob
    @Column(name = "notes")
    val notes: String? = null,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    @ManyToOne
    @JoinColumn(name = "offender_id")
    val person: Person,

    @ManyToOne
    @JoinColumn(name = "disability_type_id")
    val type: ReferenceData?,

    @ManyToOne
    @JoinColumn(name = "disability_condition_id")
    val condition: ReferenceData?,

    @ManyToOne
    @JoinColumn(name = "diagnosed_id")
    val diagnosed: ReferenceData?,
)

interface DisabilityRepository : JpaRepository<Disability, Long> {
    fun findAllByPersonCrn(crn: String): List<Disability>
}