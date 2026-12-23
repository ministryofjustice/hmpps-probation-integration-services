package uk.gov.justice.digital.hmpps.entity.shared.registration

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable

@Entity
@Table(name = "r_register_type")
@Immutable
class RegisterType(
    @Id
    @Column(name = "register_type_id")
    val id: Long,

    val code: String,

    val description: String,
)