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
) {
    @BeforeEach
    fun resetWireMockRequests() {
        wireMockServer.resetRequests()
        wireMockServer.resetScenarios()
    }

    @Test
    fun `hard delete removes documents from alfresco`() {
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
    }

    @Test
    fun `retry after partial alfresco failure completes contact deletion`() {
        val documents = TestData.CONTACT_TO_RETRY_DELETE_DOCUMENTS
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

        val deletedUrl = wireMockServer.allServeEvents.single { it.response.status == 204 }.request.url
        assertThat(deletedUrl).isIn(urls)
        val remainingUrl = urls.single { it != deletedUrl }
        wireMockServer.stubFor(delete(urlEqualTo(deletedUrl)).atPriority(1).willReturn(aResponse().withStatus(404)))
        wireMockServer.stubFor(delete(urlEqualTo(remainingUrl)).atPriority(1).willReturn(aResponse().withStatus(204)))

        mockMvc.delete("/contacts/delete/${TestData.CONTACT_TO_RETRY_DELETE.id}") {
            with(jwt().authorities(adminAuthority))
        }.andExpect { status { isOk() } }

        urls.forEach { url -> wireMockServer.verify(2, deleteRequestedFor(urlEqualTo(url))) }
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

    private val adminAuthority = SimpleGrantedAuthority("ROLE_PROBATION_API__ACCREDITED_PROGRAMMES__CASE_ADMIN")
}
