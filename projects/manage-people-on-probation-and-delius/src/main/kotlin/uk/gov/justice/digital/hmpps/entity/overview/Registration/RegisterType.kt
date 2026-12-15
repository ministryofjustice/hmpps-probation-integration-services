package uk.gov.justice.digital.hmpps.entity.overview.Registration

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable

@Entity
@Table(name = "r_register_type")
@Immutable
class RegisterType(
    val code: String,

    val description: String,

    @Id
    @Column(name = "register_type_id")
    val id: Long,
)