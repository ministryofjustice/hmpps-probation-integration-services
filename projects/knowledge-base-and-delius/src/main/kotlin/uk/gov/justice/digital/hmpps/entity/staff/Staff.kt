package uk.gov.justice.digital.hmpps.entity.staff

import jakarta.persistence.*
import org.hibernate.annotations.Immutable

@Entity
@Immutable
class Staff(
    @Id
    @Column(name = "staff_id")
    val id: Long,
    @Column(name = "officer_code", columnDefinition = "char(7)")
    val code: String,
    @ManyToMany
    @JoinTable(
        name = "staff_team",
        joinColumns = [JoinColumn(name = "staff_id")],
        inverseJoinColumns = [JoinColumn(name = "team_id")],
    )
    @OrderBy("code")
    val teams: List<Team> = emptyList(),
)
