package uk.gov.justice.digital.hmpps.entity.document

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.SequenceGenerator
import jakarta.persistence.Table
import jakarta.persistence.Version
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import uk.gov.justice.digital.hmpps.entity.Person
import uk.gov.justice.digital.hmpps.entity.appointment.Contact
import uk.gov.justice.digital.hmpps.exception.NotFoundException
import uk.gov.justice.digital.hmpps.jpa.GeneratedId
import java.time.ZonedDateTime

@Entity
@Table(name = "document")
@EntityListeners(AuditingEntityListener::class)
@SQLRestriction("soft_deleted = 0")
class Document(
    @Column(name = "document_name")
    var name: String,

    @ManyToOne
    @JoinColumn(name = "offender_id")
    val person: Person,

    @ManyToOne
    @JoinColumn(name = "primary_key_id")
    val contact: Contact?,

    @Column
    val tableName: String,

    @Column
    val externalReference: String,

    @Column(name = "alfresco_document_id")
    var alfrescoId: String,

    @Version
    var rowVersion: Long = 0,

    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    @Column(columnDefinition = "char")
    var workInProgress: String,

    @Column(columnDefinition = "char")
    var status: String,

    @LastModifiedBy
    var lastUpdatedUserId: Long? = null,
    @CreatedDate
    var createdDatetime: ZonedDateTime? = null,
    @LastModifiedDate
    var lastSaved: ZonedDateTime? = null,

    @Id
    @SequenceGenerator(
        name = "document_id_generator",
        sequenceName = "document_id_seq",
        allocationSize = 1
    )
    @GeneratedId(generator = "document_id_generator")
    @Column(name = "document_id")
    val id: Long = 0,
) {
    companion object {
        const val MISSED_APPOINTMENT_DOCUMENT_PREFIX = "urn:uk:gov:hmpps:probation-account-service:contact:"
        fun missedAppointmentUrn(uuid: String): String =
            "${MISSED_APPOINTMENT_DOCUMENT_PREFIX}${uuid}"
    }
}

interface DocumentRepository : JpaRepository<Document, Long> {
    fun findByExternalReference(uuid: String): Document?

    fun existsByExternalReference(externalReference: String): Boolean

    @Modifying(flushAutomatically = true)
    @Query(
        value = "update document set external_status = :externalStatus where document_id = :documentId and soft_deleted = 0",
        nativeQuery = true
    )
    fun updateExternalStatusByDocumentId(
        @Param("documentId") documentId: Long,
        @Param("externalStatus") externalStatus: String
    ): Int

    fun getByUuid(uuid: String): Document {
        return findByExternalReference(Document.Companion.missedAppointmentUrn(uuid))
            ?: throw NotFoundException("Document with external reference ${Document.Companion.missedAppointmentUrn(uuid)} not found")
    }
}