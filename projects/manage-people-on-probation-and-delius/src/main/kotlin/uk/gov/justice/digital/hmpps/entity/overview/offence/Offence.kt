package uk.gov.justice.digital.hmpps.entity.overview.offence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity(name = "OverviewOffence")
@Table(name = "r_offence")
class Offence(
    @Id
    @Column(name = "offence_id")
    val id: Long = 0,

    val code: String,

    val description: String,
)