package uk.gov.justice.digital.hmpps.entity.contact

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "enforcement")
class ContactEnforcement(
    @Id
    @Column(name = "enforcement_id")
    val id: Long = 0,

    @Column(name = "contact_id")
    val contactId: Long,
)