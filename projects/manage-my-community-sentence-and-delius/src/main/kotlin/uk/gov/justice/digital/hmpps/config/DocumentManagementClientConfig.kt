package uk.gov.justice.digital.hmpps.config

import org.eclipse.jetty.client.HttpClient
import org.eclipse.jetty.client.ValidatingConnectionPool
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient
import uk.gov.justice.digital.hmpps.client.RestClientUtils.jettyRequestFactory
import uk.gov.justice.digital.hmpps.config.http.interceptor.DocumentManagementInterceptor
import uk.gov.justice.digital.hmpps.config.http.interceptor.UserHeaderInterceptor
import kotlin.time.Duration.Companion.seconds

@Configuration
@ConditionalOnProperty("integrations.document-management.url")
class DocumentManagementClientConfig(
    @Value($$"${integrations.document-management.url}") private val documentManagementBaseUrl: String,
    @Value($$"${integrations.document-management.service-name:manage-my-community-sentence-and-delius}")
    private val serviceName: String,
) {
    @Bean
    fun documentManagementRestClient(): RestClient = RestClient.builder()
        .requestFactory(
            jettyRequestFactory(
                readTimeout = 60.seconds,
                client = HttpClient().also {
                    it.httpClientTransport.connectionPoolFactory = { destination ->
                        ValidatingConnectionPool(destination, it.maxConnectionsPerDestination, it.scheduler, 1000)
                    }
                })
        )
        .requestInterceptor(DocumentManagementInterceptor())
        .requestInterceptor(UserHeaderInterceptor("Service-Name", serviceName))
        .baseUrl(documentManagementBaseUrl)
        .build()
}