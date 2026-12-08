package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.aspect.UserContext
import uk.gov.justice.digital.hmpps.audit.BusinessInteractionCode
import uk.gov.justice.digital.hmpps.audit.service.AuditableService
import uk.gov.justice.digital.hmpps.audit.service.AuditedInteractionService
import uk.gov.justice.digital.hmpps.client.AlfrescoClient
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy
import uk.gov.justice.digital.hmpps.repository.ContactRepository

@Service
class ContactService(
    private val contactRepository: ContactRepository,
    private val auditedInteractionService: AuditedInteractionService,
    private val alfrescoClient: AlfrescoClient,
) : AuditableService(auditedInteractionService) {

    fun hardDeleteContact(contactId: Long) {
        val contact = contactRepository.findContactById(contactId).orNotFoundBy("Contact ID", contactId)
        val documents = contact.contactDocuments.orEmpty().map { document ->
            document.id to requireNotNull(document.alfrescoDocumentId) {
                "Contact document ${document.id} does not have an Alfresco document ID"
            }
        }
        documents.forEach { (documentId, alfrescoId) ->
            audit(BusinessInteractionCode.DELETE_DOCUMENT, username = UserContext.get()?.username) { audit ->
                audit["contactDocumentId"] = documentId
                audit["alfrescoDocumentId"] = alfrescoId
                alfrescoClient.hardDeleteDocumentById(alfrescoId)
            }
        }
        audit(BusinessInteractionCode.DELETE_CONTACT, username = UserContext.get()?.username) { audit ->
            audit["contactId"] = contactId
            audit["offenderId"] = contact.person.id
            audit["contactAlertIds"] = contact.alerts.orEmpty().map { it.id }
            audit["contactEnforcementIds"] = contact.enforcements.orEmpty().map { it.id }
            contactRepository.deleteById(contactId)
        }
    }
}
