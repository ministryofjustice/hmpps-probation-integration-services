package uk.gov.justice.digital.hmpps.aspect

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.MACSigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import jakarta.servlet.http.HttpServletRequest
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullAndEmptySource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.http.HttpHeaders
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import uk.gov.justice.digital.hmpps.user.AuditUser
import uk.gov.justice.digital.hmpps.user.AuditUserRepository

@ExtendWith(MockitoExtension::class)
internal class DeliusUserAspectTest {
    @Mock
    lateinit var namedParameterJdbcTemplate: NamedParameterJdbcTemplate

    @Mock
    lateinit var jdbcTemplate: JdbcTemplate

    @Mock
    lateinit var request: HttpServletRequest

    @Mock
    lateinit var auditUserRepository: AuditUserRepository

    @InjectMocks
    lateinit var aspect: DeliusUserAspect

    @AfterEach
    fun clearUserContext() {
        DeliusUserAspect.userContext.remove()
    }

    @Test
    fun `reads username from bearer token`() {
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer ${token("TestUser")}")

        assertThat(aspect.getDeliusUsername()).isEqualTo("TestUser")
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = ["Bearer invalid-token"])
    fun `ignores absent or malformed authorization header`(header: String?) {
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn(header)

        assertThat(aspect.getDeliusUsername()).isNull()
    }

    @Test
    fun `ignores token without username claim`() {
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer ${token(null)}")

        assertThat(aspect.getDeliusUsername()).isNull()
    }

    @Test
    fun `ignores username claim that is not a string`() {
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer ${token(123)}")

        assertThat(aspect.getDeliusUsername()).isNull()
    }

    @Test
    fun `sets database identifier and context for known user`() {
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer ${token("testuser")}")
        whenever(auditUserRepository.findUserByUsername("testuser")).thenReturn(AuditUser(123, "TestUser"))

        aspect.beforeRequest()

        val parameters = argumentCaptor<MapSqlParameterSource>()
        verify(namedParameterJdbcTemplate).update(
            eq("call pkg_vpd_ctx.set_client_identifier(:dbName)"),
            parameters.capture(),
        )
        assertThat(parameters.firstValue.getValue("dbName")).isEqualTo("testuser")
        assertThat(UserContext.get()).isEqualTo(UserContext("TestUser", 123))
    }

    @Test
    fun `sets database identifier but no context for unknown user`() {
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer ${token("unknown")}")

        aspect.beforeRequest()

        val parameters = argumentCaptor<MapSqlParameterSource>()
        verify(namedParameterJdbcTemplate).update(
            eq("call pkg_vpd_ctx.set_client_identifier(:dbName)"),
            parameters.capture(),
        )
        assertThat(parameters.firstValue.getValue("dbName")).isEqualTo("unknown")
        verify(auditUserRepository).findUserByUsername("unknown")
        assertThat(UserContext.get()).isNull()
    }

    @Test
    fun `does not set database identifier without username`() {
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer ${token(null)}")

        aspect.beforeRequest()

        verifyNoInteractions(namedParameterJdbcTemplate, jdbcTemplate, auditUserRepository)
        assertThat(UserContext.get()).isNull()
    }

    @Test
    fun `clears context and database identifier after request`() {
        DeliusUserAspect.userContext.set(UserContext("TestUser", 123))
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer ${token("TestUser")}")

        aspect.afterRequest()

        assertThat(UserContext.get()).isNull()
        verify(jdbcTemplate).execute("call pkg_vpd_ctx.clear_client_identifier()")
    }

    @Test
    fun `clears context without database call when username is absent`() {
        DeliusUserAspect.userContext.set(UserContext("TestUser", 123))

        aspect.afterRequest()

        assertThat(UserContext.get()).isNull()
        verifyNoInteractions(jdbcTemplate, namedParameterJdbcTemplate, auditUserRepository)
    }

    @Test
    fun `clears context even if clearing database identifier fails`() {
        DeliusUserAspect.userContext.set(UserContext("TestUser", 123))
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer ${token("TestUser")}")
        val failure = IllegalStateException("Database unavailable")
        org.mockito.kotlin.doThrow(failure).whenever(jdbcTemplate)
            .execute("call pkg_vpd_ctx.clear_client_identifier()")

        assertThatThrownBy { aspect.afterRequest() }.isSameAs(failure)
        assertThat(UserContext.get()).isNull()
    }

    private fun token(username: Any?): String {
        val claims = JWTClaimsSet.Builder().apply {
            if (username != null) claim("user_name", username)
        }.build()
        return SignedJWT(JWSHeader(JWSAlgorithm.HS256), claims).apply {
            sign(MACSigner(ByteArray(32)))
        }.serialize()
    }
}
