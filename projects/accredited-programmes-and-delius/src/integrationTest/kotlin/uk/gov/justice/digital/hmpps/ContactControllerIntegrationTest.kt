package uk.gov.justice.digital.hmpps

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.delete
import com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching
import com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.web.client.HttpServerErrorException
import uk.gov.justice.digital.hmpps.data.TestData

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = RANDOM_PORT, properties = ["spring.jpa.open-in-view=false"])
internal class ContactControllerIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val wireMockServer: WireMockServer,
    private val jdbcTemplate: JdbcTemplate,
) {
    @BeforeEach
    fun resetWireMockRequests() {
        wireMockServer.resetRequests()
        wireMockServer.resetScenarios()
    }

    @Test
    fun `hard delete removes documents from alfresco`() {
        val deletedRows = rowsForHardDelete()
        val preservedRows = rowsToPreserve()
        val deletedBefore = snapshots(deletedRows)
        val preservedBefore = snapshots(preservedRows)
        assertAssociatedRows(deletedBefore, TestData.CONTACT_TO_HARD_DELETE.id)
        assertAssociatedRows(preservedBefore, TestData.CONTACT_TO_PRESERVE.id)

        TestData.CONTACT_TO_HARD_DELETE_DOCUMENTS.forEach {
            wireMockServer.stubFor(
                delete(urlEqualTo("/alfresco/deletehard/${it.alfrescoDocumentId}"))
                    .willReturn(aResponse().withStatus(204)),
            )
        }

        mockMvc.delete("/contacts/delete/${TestData.CONTACT_TO_HARD_DELETE.id}") {
            with(jwt().authorities(adminAuthority))
        }.andExpect { status { isOk() } }

        TestData.CONTACT_TO_HARD_DELETE_DOCUMENTS.forEach { document ->
            wireMockServer.verify(
                1,
                deleteRequestedFor(urlEqualTo("/alfresco/deletehard/${document.alfrescoDocumentId}")),
            )
        }
        wireMockServer.verify(
            0,
            deleteRequestedFor(urlEqualTo("/alfresco/deletehard/${TestData.CONTACT_TO_PRESERVE_DOCUMENT.alfrescoDocumentId}")),
        )
        assertRowsAbsent(deletedRows)
        assertThat(snapshots(preservedRows)).isEqualTo(preservedBefore)
    }

    @Test
    fun `retry after partial alfresco failure completes contact deletion`() {
        val documents = TestData.CONTACT_TO_RETRY_DELETE_DOCUMENTS
        val retryRows = rowsForRetry()
        val preservedRows = rowsToPreserve()
        val retryBefore = snapshots(retryRows)
        val preservedBefore = snapshots(preservedRows)
        assertAssociatedRows(retryBefore, TestData.CONTACT_TO_RETRY_DELETE.id)
        assertAssociatedRows(preservedBefore, TestData.CONTACT_TO_PRESERVE.id)
        val scenario = "partial-alfresco-deletion"
        val urls = documents.map { "/alfresco/deletehard/${it.alfrescoDocumentId}" }
        val pathPattern = urls.joinToString("|", prefix = "(", postfix = ")")

        wireMockServer.stubFor(
            delete(urlPathMatching(pathPattern))
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .willReturn(aResponse().withStatus(204))
                .willSetStateTo("one-deleted"),
        )
        wireMockServer.stubFor(
            delete(urlPathMatching(pathPattern))
                .inScenario(scenario)
                .whenScenarioStateIs("one-deleted")
                .willReturn(aResponse().withStatus(503)),
        )

        assertThatThrownBy {
            mockMvc.delete("/contacts/delete/${TestData.CONTACT_TO_RETRY_DELETE.id}") {
                with(jwt().authorities(adminAuthority))
            }
        }.hasRootCauseInstanceOf(HttpServerErrorException.ServiceUnavailable::class.java)

        assertThat(snapshots(retryRows)).isEqualTo(retryBefore)
        assertThat(snapshots(preservedRows)).isEqualTo(preservedBefore)

        val deletedUrl = wireMockServer.allServeEvents.single { it.response.status == 204 }.request.url
        assertThat(deletedUrl).isIn(urls)
        val remainingUrl = urls.single { it != deletedUrl }
        wireMockServer.stubFor(delete(urlEqualTo(deletedUrl)).atPriority(1).willReturn(aResponse().withStatus(404)))
        wireMockServer.stubFor(delete(urlEqualTo(remainingUrl)).atPriority(1).willReturn(aResponse().withStatus(204)))

        mockMvc.delete("/contacts/delete/${TestData.CONTACT_TO_RETRY_DELETE.id}") {
            with(jwt().authorities(adminAuthority))
        }.andExpect { status { isOk() } }

        urls.forEach { url -> wireMockServer.verify(2, deleteRequestedFor(urlEqualTo(url))) }
        assertRowsAbsent(retryRows)
        assertThat(snapshots(preservedRows)).isEqualTo(preservedBefore)
        mockMvc.delete("/contacts/delete/${TestData.CONTACT_TO_RETRY_DELETE.id}") {
            with(jwt().authorities(adminAuthority))
        }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `hard delete returns not found for an unknown contact`() {
        mockMvc.delete("/contacts/delete/-1") {
            with(jwt().authorities(adminAuthority))
        }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `missing alfresco id is rejected before deleting any documents`() {
        mockMvc.delete("/contacts/delete/${TestData.CONTACT_WITH_MISSING_ALFRESCO_ID.id}") {
            with(jwt().authorities(adminAuthority))
        }.andExpect { status { isBadRequest() } }

        wireMockServer.verify(0, deleteRequestedFor(urlPathMatching("/alfresco/deletehard/.*")))
    }

    private data class Row(val table: String, val idColumn: String, val id: Long, val contactColumn: String? = null)

    private fun rowsForHardDelete() =
        listOf(Row("contact", "contact_id", TestData.CONTACT_TO_HARD_DELETE.id)) +
            TestData.CONTACT_TO_HARD_DELETE_DOCUMENTS.map { Row("document", "document_id", it.id, "primary_key_id") } +
            TestData.CONTACT_TO_HARD_DELETE_ALERTS.map {
                Row(
                    "contact_alerts",
                    "contact_alert_id",
                    it.id,
                    "contact_id"
                )
            } +
            TestData.CONTACT_TO_HARD_DELETE_ENFORCEMENTS.map {
                Row(
                    "enforcement",
                    "enforcement_id",
                    it.id,
                    "contact_id"
                )
            }

    private fun rowsToPreserve() = listOf(
        Row("contact", "contact_id", TestData.CONTACT_TO_PRESERVE.id),
        Row("document", "document_id", TestData.CONTACT_TO_PRESERVE_DOCUMENT.id, "primary_key_id"),
        Row("contact_alerts", "contact_alert_id", TestData.CONTACT_TO_PRESERVE_ALERT.id, "contact_id"),
        Row("enforcement", "enforcement_id", TestData.CONTACT_TO_PRESERVE_ENFORCEMENT.id, "contact_id"),
    )

    private fun rowsForRetry() =
        listOf(Row("contact", "contact_id", TestData.CONTACT_TO_RETRY_DELETE.id)) +
            TestData.CONTACT_TO_RETRY_DELETE_DOCUMENTS.map { Row("document", "document_id", it.id, "primary_key_id") } +
            TestData.CONTACT_TO_RETRY_DELETE_ALERTS.map {
                Row(
                    "contact_alerts",
                    "contact_alert_id",
                    it.id,
                    "contact_id"
                )
            } +
            TestData.CONTACT_TO_RETRY_DELETE_ENFORCEMENTS.map {
                Row(
                    "enforcement",
                    "enforcement_id",
                    it.id,
                    "contact_id"
                )
            }

    private fun rowSnapshot(row: Row): List<Map<String, String?>> =
        jdbcTemplate.query("select * from ${row.table} where ${row.idColumn} = ?", { rs, _ ->
            (1..rs.metaData.columnCount).associate { index ->
                rs.metaData.getColumnLabel(index).lowercase() to rs.getString(index)
            }
        }, row.id)

    private fun snapshots(rows: List<Row>) = rows.associateWith { row ->
        val result = rowSnapshot(row)
        assertThat(result).describedAs("${row.table} row ${row.id}").hasSize(1)
        result.single()
    }

    private fun assertAssociatedRows(snapshots: Map<Row, Map<String, String?>>, contactId: Long) {
        snapshots.forEach { (row, values) ->
            row.contactColumn?.let { column ->
                assertThat(values[column]).describedAs("${row.table} row ${row.id} $column")
                    .isEqualTo(contactId.toString())
            }
        }
    }

    private fun assertRowsAbsent(rows: List<Row>) {
        rows.forEach { row ->
            assertThat(rowSnapshot(row)).describedAs("${row.table} row ${row.id}").isEmpty()
        }
    }

    private val adminAuthority = SimpleGrantedAuthority("ROLE_PROBATION_API__ACCREDITED_PROGRAMMES__CASE_ADMIN")
}
