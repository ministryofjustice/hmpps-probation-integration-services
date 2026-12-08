package uk.gov.justice.digital.hmpps.entity.contact

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version

@Entity
@Table(name = "contact_alert")
class ContactAlert(
    @Id
    @Column(name = "contact_alert_id")
    val id: Long = 0,

    @Column(name = "contact_id")
    val contactId: Long,

    @Version
    @Column(name = "row_version")
    val version: Long = 0,
)