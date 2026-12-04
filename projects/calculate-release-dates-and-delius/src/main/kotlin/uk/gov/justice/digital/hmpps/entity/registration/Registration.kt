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
import uk.gov.justice.digital.hmpps.entity.person.Person
import uk.gov.justice.digital.hmpps.jpa.GeneratedId
import java.time.LocalDate
import java.time.ZonedDateTime

@Entity
@Table(name = "registration")
@EntityListeners(AuditingEntityListener::class)
@SQLRestriction("deregistered = 0 and soft_deleted = 0")
@SequenceGenerator(name = "registration_id_seq", sequenceName = "registration_id_seq", allocationSize = 1)
class Registration(
    @Id
    @Column(name = "registration_id")
    @GeneratedId(generator = "registration_id_seq")
    val id: Long? = null,
    @ManyToOne
    @JoinColumn(name = "offender_id")
    val person: Person,
    @Column(name = "registration_date")
    val date: LocalDate,
    @ManyToOne
    @JoinColumn(name = "register_type_id")
    val type: RegisterType,
    @ManyToOne
    @JoinColumn(name = "contact_id")
    val contact: Contact,
    @Lob
    @Column(name = "registration_notes")
    val notes: String? = null,
    @Column(name = "registering_team_id")
    val teamId: Long = person.manager.teamId,
    @Column(name = "registering_staff_id")
    val staffId: Long = person.manager.staffId,
    @Convert(converter = NumericBooleanConverter::class)
    @Column(columnDefinition = "number")
    val deregistered: Boolean = false,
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
