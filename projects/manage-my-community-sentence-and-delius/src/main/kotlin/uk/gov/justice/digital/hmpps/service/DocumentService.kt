package uk.gov.justice.digital.hmpps.service

import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.MediaType
import org.springframework.http.client.MultipartBodyBuilder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.audit.BusinessInteractionCode
import uk.gov.justice.digital.hmpps.audit.service.AuditableService
import uk.gov.justice.digital.hmpps.audit.service.AuditedInteractionService
import uk.gov.justice.digital.hmpps.client.AlfrescoUploadClient
import uk.gov.justice.digital.hmpps.client.DocumentManagementClient
import uk.gov.justice.digital.hmpps.entity.appointment.Alert
import uk.gov.justice.digital.hmpps.entity.document.Document
import uk.gov.justice.digital.hmpps.entity.document.DocumentRepository
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy
import uk.gov.justice.digital.hmpps.model.MissedAppointmentMessageDetail
import uk.gov.justice.digital.hmpps.repository.AlertRepository
import uk.gov.justice.digital.hmpps.repository.ContactRepository
import uk.gov.justice.digital.hmpps.repository.PersonRepository
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import java.util.UUID

@Service
class DocumentService(
    auditedInteractionService: AuditedInteractionService,
    private val documentRepository: DocumentRepository,
    private val contactRepository: ContactRepository,
    private val alfrescoUploadClient: AlfrescoUploadClient,
    private val documentManagementClient: DocumentManagementClient,
    private val personRepository: PersonRepository,
    private val alertRepository: AlertRepository,
    private val telemetryService: TelemetryService,
) : AuditableService(auditedInteractionService) {
    @Transactional
    fun uploadDocument(details: MissedAppointmentMessageDetail) {
        audit(BusinessInteractionCode.UPLOAD_DOCUMENT) { audit ->
            val externalReference = Document.missedAppointmentUrn(details.uploadId)
            if (documentRepository.existsByExternalReference(externalReference)) {
                telemetryService.trackEvent("DocumentAlreadyExists", mapOf("externalReference" to externalReference))
                return@audit
            }
            val contact =
                contactRepository.findByIdOrNull(details.contactId)
                    .orNotFoundBy("contact id", details.contactId)
            val person = personRepository.findByCrn(details.crn).orNotFoundBy("crn", details.crn)
            require(contact.personId == person.id) {
                "Contact with id ${details.contactId} does not belong to person with crn ${details.crn}"
            }
            details.documents.forEach { documentId ->
                val metadata =
                    documentManagementClient.getMetadata(documentId).orNotFoundBy("documentId", documentId)
                val file = documentManagementClient.getContent(documentId).orNotFoundBy("documentId", documentId)
                require(
                    metadata.fileExtension.equals("pdf", ignoreCase = true) ||
                        metadata.fileExtension.equals("png", ignoreCase = true) ||
                        metadata.fileExtension.equals("jpg", ignoreCase = true) ||
                        metadata.fileExtension.equals("jpeg", ignoreCase = true)
                ) {
                    "Invalid file type: ${metadata.fileExtension}. Only PDF, PNG and JPG files are allowed."
                }
                val alfrescoId =
                    alfrescoUploadClient.upload(toMultipart(file, details.crn, metadata.filename, contact.id)).id
                val document = Document(
                    person = person,
                    alfrescoId = alfrescoId,
                    contact = contact,
                    tableName = "CONTACT",
                    externalReference = externalReference,
                    name = details.filename,
                    status = "Y",
                    workInProgress = "N",
                )
                documentRepository.save(document)
            }
            contact.appendNotes(details.deliusNotePrefix)
            contact.appendNotes(details.notes)
            contact.alert = true
            val alert = Alert(
                appointment = contact,
                appointmentTypeId = contact.type.id,
                personId = person.id,
                managerId = person.manager.id,
                teamId = person.manager.team.id,
                staffId = person.manager.staff.id,
            )
            alertRepository.save(alert)
        }
    }

    private fun toMultipart(file: ByteArray, crn: String, name: String, contactId: Long) =
        MultipartBodyBuilder().apply {
            part("CRN", crn, MediaType.TEXT_PLAIN)
            part("fileName", name, MediaType.TEXT_PLAIN)
            part("filedata", file, MediaType.APPLICATION_OCTET_STREAM).filename(name)
            part("author", "Service,Probation account", MediaType.TEXT_PLAIN)
            part("docType", "DOCUMENT", MediaType.TEXT_PLAIN)
            //entityType in Alfresco does not always correspond exactly to tableName in Delius.
            // See https://github.com/ministryofjustice/delius/blob/0087df0cb1dd5305fb44f89f4bf78dfc6b3916f6/NDelius-lib/src/main/java/uk/co/bconline/ndelius/util/iwp/MetadataMapper.java#L18-L39
            part("entityType", "CONTACT", MediaType.TEXT_PLAIN)
            part("entityId", contactId.toString(), MediaType.TEXT_PLAIN)
            part("locked", "true", MediaType.TEXT_PLAIN)
        }.build()
}