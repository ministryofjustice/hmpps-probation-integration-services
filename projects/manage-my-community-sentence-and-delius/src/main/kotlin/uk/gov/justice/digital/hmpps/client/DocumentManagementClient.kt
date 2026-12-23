package uk.gov.justice.digital.hmpps.client

import tools.jackson.databind.JsonNode
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.service.annotation.GetExchange
import java.time.LocalDateTime

interface DocumentManagementClient {
    @GetExchange(value = "/{id}")
    fun getMetadata(@PathVariable id: String): DocumentManagementMetadata

    @GetExchange(value = "/{id}/file")
    fun getContent(@PathVariable id: String): ByteArray
}

data class DocumentManagementMetadata(
    val documentUuid: String,
    val documentType: String,
    val documentFilename: String,
    val filename: String,
    val fileExtension: String,
    val fileSize: Long,
    val fileHash: String,
    val fileContentHash: String,
    val mimeType: String,
    val metadata: JsonNode,
    val createdTime: LocalDateTime,
    val createdByServiceName: String,
    val createdByUserName: String,
    val duplicateOf: String?,
)
