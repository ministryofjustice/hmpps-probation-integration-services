package uk.gov.justice.digital.hmpps.config.http.interceptor

import org.springframework.http.HttpRequest
import org.springframework.http.client.ClientHttpRequestExecution
import org.springframework.http.client.ClientHttpRequestInterceptor

class UserHeaderInterceptor(
    private val headerName: String,
    private val headerValue: String? = null,
) : ClientHttpRequestInterceptor {
    override fun intercept(
        request: HttpRequest,
        body: ByteArray,
        execution: ClientHttpRequestExecution
    ): org.springframework.http.client.ClientHttpResponse {
        request.headers[headerName] = headerValue
        return execution.execute(request, body)
    }
}