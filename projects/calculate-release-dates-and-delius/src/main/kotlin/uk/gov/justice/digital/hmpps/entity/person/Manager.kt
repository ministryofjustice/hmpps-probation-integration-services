package uk.gov.justice.digital.hmpps.entity.person

import jakarta.persistence.*
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter

@Entity
@Immutable
@Table(name = "offender_manager")
@SQLRestriction("active_flag = 1 and soft_deleted = 0")
class Manager(
    @Id
    @Column(name = "offender_manager_id")
    val id: Long,
    @Column(name = "allocation_staff_id")
    val staffId: Long,
    val teamId: Long,
    val probationAreaId: Long,
    @OneToOne
    @JoinColumn(name = "offender_id")
    val person: Person? = null,
    @Column(name = "active_flag", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val active: Boolean = true,
    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,
)
