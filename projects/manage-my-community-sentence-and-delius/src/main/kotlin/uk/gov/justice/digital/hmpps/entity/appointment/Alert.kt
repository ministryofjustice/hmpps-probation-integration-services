package uk.gov.justice.digital.hmpps.entity.appointment

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToOne
import jakarta.persistence.SequenceGenerator
import jakarta.persistence.Table
import jakarta.persistence.Version
import uk.gov.justice.digital.hmpps.jpa.GeneratedId

@Table(name = "contact_alert")
@Entity
@SequenceGenerator(name = "contact_alert_id_generator", sequenceName = "contact_alert_id_seq", allocationSize = 1)
class Alert(
    @Id
    @Column(name = "contact_alert_id")
    @GeneratedId(generator = "contact_alert_id_generator")
    val id: Long = 0,

    @Version
    @Column(name = "row_version")
    val version: Long = 0,

    @Column(name = "offender_id")
    val personId: Long,

    @OneToOne
    @JoinColumn(name = "contact_id")
    val appointment: Contact,

    @Column(name = "contact_type_id")
    val appointmentTypeId: Long,

    @Column(name = "offender_manager_id")
    val managerId: Long,

    @Column(name = "trust_provider_team_id")
    val teamId: Long,

    @Column(name = "staff_employee_id")
    val staffId: Long,
)