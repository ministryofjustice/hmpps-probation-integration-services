package uk.gov.justice.digital.hmpps.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.client.RestClient
import uk.gov.justice.digital.hmpps.client.CalculateReleaseDatesClient
import uk.gov.justice.digital.hmpps.client.RestClientUtils.createClient

@Configuration
class RestClientConfig(private val oauth2Client: RestClient) {
    @Bean
    fun calculateReleaseDatesClient(@Value($$"${calculate-release-dates-api.url}") apiBaseUrl: String) =
        createClient<CalculateReleaseDatesClient>(oauth2Client.mutate().baseUrl(apiBaseUrl).build())
}
