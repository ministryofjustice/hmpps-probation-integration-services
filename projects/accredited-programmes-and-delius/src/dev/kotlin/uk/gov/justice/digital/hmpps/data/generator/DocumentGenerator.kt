package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.contact.Contact
import uk.gov.justice.digital.hmpps.entity.document.Document
import java.util.UUID

object DocumentGenerator {
    fun Contact.document(alfrescoId: String? = UUID.randomUUID().toString()) = Document(
        id = id(),
        alfrescoDocumentId = alfrescoId,
        primaryKeyId = id,
        tableName = "CONTACT",
    )
}
