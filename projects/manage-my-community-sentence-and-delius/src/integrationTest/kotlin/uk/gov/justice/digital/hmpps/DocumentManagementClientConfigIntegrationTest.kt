package uk.gov.justice.digital.hmpps

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.ok
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration.options
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.web.client.RestClient
import uk.gov.justice.digital.hmpps.config.DocumentManagementClientConfig

class DocumentManagementClientConfigIntegrationTest {
    @Test
    fun `does not create the client without a document management URL`() {
        ApplicationContextRunner()
            .withUserConfiguration(DocumentManagementClientConfig::class.java)
            .run { context ->
                assertThat(context).hasNotFailed()
                assertThat(context).doesNotHaveBean("documentManagementRestClient")
            }
    }

    @Test
    fun `uses the default service name when none is configured`() {
        verifyServiceName("manage-my-community-sentence-and-delius")
    }

    @Test
    fun `uses the configured service name`() {
        verifyServiceName("custom-service", "integrations.document-management.service-name=custom-service")
    }

    private fun verifyServiceName(expected: String, vararg properties: String) {
        val server = WireMockServer(options().dynamicPort())
        server.start()
        try {
            server.stubFor(get(urlEqualTo("/document")).willReturn(ok()))
            ApplicationContextRunner()
                .withUserConfiguration(DocumentManagementClientConfig::class.java)
                .withPropertyValues("integrations.document-management.url=${server.baseUrl()}", *properties)
                .run { context ->
                    assertThat(context).hasNotFailed()
                    context.getBean("documentManagementRestClient", RestClient::class.java)
                        .get().uri("/document").retrieve().toBodilessEntity()
                    server.verify(
                        getRequestedFor(urlEqualTo("/document"))
                            .withHeader("Service-Name", equalTo(expected))
                    )
                }
        } finally {
            server.stop()
        }
    }
}
