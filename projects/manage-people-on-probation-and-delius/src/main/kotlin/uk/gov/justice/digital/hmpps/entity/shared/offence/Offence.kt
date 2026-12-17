package uk.gov.justice.digital.hmpps.entity.shared.offence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "r_offence")
class Offence(
    @Id
    @Column(name = "offence_id")
    val id: Long = 0,

    @Column(columnDefinition = "char(5)")
    val code: String,

    val description: String,
)