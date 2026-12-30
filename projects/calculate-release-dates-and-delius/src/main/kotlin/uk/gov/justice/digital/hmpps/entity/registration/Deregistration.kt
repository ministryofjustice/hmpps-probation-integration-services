package uk.gov.justice.digital.hmpps.entity.registration

import jakarta.persistence.*
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import uk.gov.justice.digital.hmpps.entity.contact.Contact
import uk.gov.justice.digital.hmpps.jpa.GeneratedId
import java.time.ZonedDateTime

@Entity
@EntityListeners(AuditingEntityListener::class)
@SQLRestriction("soft_deleted = 0")
@SequenceGenerator(name = "deregistration_id_seq", sequenceName = "deregistration_id_seq", allocationSize = 1)
class Deregistration(
    @Id
    @Column(name = "deregistration_id")
    @GeneratedId(generator = "deregistration_id_seq")
    val id: Long? = null,
    @ManyToOne
    @JoinColumn(name = "registration_id")
    val registration: Registration,
    @ManyToOne
    @JoinColumn(name = "contact_id")
    val contact: Contact,
    @Column(name = "deregistration_date")
    val date: ZonedDateTime,
    @Lob
    @Column(name = "deregistering_notes")
    val notes: String? = null,
    @Column(name = "offender_id")
    val personId: Long = registration.person.id,
    @Column(name = "deregistering_team_id")
    val teamId: Long = contact.teamId,
    @Column(name = "deregistering_staff_id")
    val staffId: Long = contact.staffId,
    @Convert(converter = NumericBooleanConverter::class)
    @Column(columnDefinition = "number")
    val softDeleted: Boolean = false,
    val partitionAreaId: Long = 0,
) {
    @Version
    @Column(name = "row_version")
    var version: Long = 0

    @CreatedDate
    var createdDatetime: ZonedDateTime = ZonedDateTime.now()

    @CreatedBy
    var createdByUserId: Long = 0

    @LastModifiedDate
    var lastUpdatedDatetime: ZonedDateTime = ZonedDateTime.now()

    @LastModifiedBy
    var lastUpdatedUserId: Long = 0
}
