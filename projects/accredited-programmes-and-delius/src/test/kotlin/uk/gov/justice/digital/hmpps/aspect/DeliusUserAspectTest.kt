package uk.gov.justice.digital.hmpps.aspect

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.MACSigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import jakarta.persistence.EntityManager
import jakarta.servlet.http.HttpServletRequest
import org.aspectj.lang.ProceedingJoinPoint
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullAndEmptySource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.*
import org.springframework.http.HttpHeaders
import org.springframework.jdbc.core.ConnectionCallback
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.jdbc.datasource.DataSourceTransactionManager
import org.springframework.jdbc.datasource.DataSourceUtils
import uk.gov.justice.digital.hmpps.user.AuditUser
import uk.gov.justice.digital.hmpps.user.AuditUserRepository
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.Statement
import javax.sql.DataSource

internal class DeliusUserAspectTest {
    private val connection = mock<Connection>()
    private val dataSource = mock<DataSource>()
    private val statement = mock<Statement>()
    private val preparedStatement = mock<PreparedStatement>()
    private val request = mock<HttpServletRequest>()
    private val repository = mock<AuditUserRepository>()
    private val entityManager = mock<EntityManager>()
    private val joinPoint = mock<ProceedingJoinPoint>()
    private val jdbcTemplate = JdbcTemplate(dataSource)
    private val aspect = DeliusUserAspect(
        NamedParameterJdbcTemplate(jdbcTemplate),
        jdbcTemplate,
        request,
        repository,
        DataSourceTransactionManager(dataSource),
        entityManager,
    )

    init {
        whenever(dataSource.connection).thenReturn(connection)
        whenever(connection.autoCommit).thenReturn(true)
        whenever(connection.prepareStatement(any<String>())).thenReturn(preparedStatement)
        whenever(connection.createStatement()).thenReturn(statement)
    }

    @AfterEach
    fun clearUserContext() {
        DeliusUserAspect.userContext.remove()
    }

    @Test
    fun `setting identifier work flush and cleanup use one connection before commit`() {
        givenUsername("testuser")
        whenever(repository.findUserByUsername("testuser")).thenReturn(AuditUser(123, "TestUser"))
        whenever(joinPoint.proceed()).thenAnswer {
            assertThat(UserContext.get()).isEqualTo(UserContext("TestUser", 123))
            jdbcTemplate.execute(ConnectionCallback { bound ->
                assertThat(DataSourceUtils.getTargetConnection(bound)).isSameAs(connection)
            })
            "result"
        }

        assertThat(aspect.aroundRequest(joinPoint)).isEqualTo("result")

        verify(dataSource, times(1)).connection
        verify(preparedStatement).setString(1, "testuser")
        inOrder(connection, preparedStatement, repository, joinPoint, entityManager, statement) {
            verify(connection).prepareStatement("call pkg_vpd_ctx.set_client_identifier(?)")
            verify(preparedStatement).executeUpdate()
            verify(repository).findUserByUsername("testuser")
            verify(joinPoint).proceed()
            verify(entityManager).flush()
            verify(statement).execute("call pkg_vpd_ctx.clear_client_identifier()")
            verify(connection).commit()
            verify(connection).close()
        }
        assertThat(UserContext.get()).isNull()
    }

    @Test
    fun `work failure clears identifier before rollback and connection release`() {
        givenUsername("testuser")
        val failure = IllegalStateException("Work failed")
        whenever(joinPoint.proceed()).thenThrow(failure)

        assertThatThrownBy { aspect.aroundRequest(joinPoint) }.isSameAs(failure)

        inOrder(statement, connection) {
            verify(statement).execute("call pkg_vpd_ctx.clear_client_identifier()")
            verify(connection).rollback()
            verify(connection).close()
        }
        verifyNoInteractions(entityManager)
        assertThat(UserContext.get()).isNull()
    }

    @Test
    fun `lookup failure still clears identifier`() {
        givenUsername("testuser")
        val failure = IllegalStateException("Lookup failed")
        whenever(repository.findUserByUsername("testuser")).thenThrow(failure)

        assertThatThrownBy { aspect.aroundRequest(joinPoint) }.isSameAs(failure)

        verify(statement).execute("call pkg_vpd_ctx.clear_client_identifier()")
        verify(connection).rollback()
        verifyNoInteractions(joinPoint)
    }

    @Test
    fun `setting identifier failure still attempts cleanup before rollback`() {
        givenUsername("testuser")
        val failure = IllegalStateException("Setting identifier failed")
        whenever(preparedStatement.executeUpdate()).thenThrow(failure)

        assertThatThrownBy { aspect.aroundRequest(joinPoint) }.isSameAs(failure)

        inOrder(statement, connection) {
            verify(statement).execute("call pkg_vpd_ctx.clear_client_identifier()")
            verify(connection).rollback()
            verify(connection).close()
        }
        verifyNoInteractions(repository, joinPoint, entityManager)
    }

    @Test
    fun `flush failure clears identifier and rolls back`() {
        givenUsername("testuser")
        val failure = IllegalStateException("Flush failed")
        doThrow(failure).whenever(entityManager).flush()

        assertThatThrownBy { aspect.aroundRequest(joinPoint) }.isSameAs(failure)

        verify(statement).execute("call pkg_vpd_ctx.clear_client_identifier()")
        verify(connection).rollback()
        assertThat(UserContext.get()).isNull()
    }

    @Test
    fun `cleanup failure rolls back and clears thread context`() {
        givenUsername("testuser")
        whenever(repository.findUserByUsername("testuser")).thenReturn(AuditUser(123, "TestUser"))
        val failure = IllegalStateException("Cleanup failed")
        whenever(statement.execute("call pkg_vpd_ctx.clear_client_identifier()")).thenThrow(failure)

        assertThatThrownBy { aspect.aroundRequest(joinPoint) }.isSameAs(failure)

        verify(connection).rollback()
        assertThat(UserContext.get()).isNull()
    }

    @Test
    fun `cleanup failure does not hide work failure`() {
        givenUsername("testuser")
        val failure = IllegalStateException("Work failed")
        val cleanupFailure = IllegalStateException("Cleanup failed")
        whenever(joinPoint.proceed()).thenThrow(failure)
        whenever(statement.execute("call pkg_vpd_ctx.clear_client_identifier()")).thenThrow(cleanupFailure)

        assertThatThrownBy { aspect.aroundRequest(joinPoint) }.isSameAs(failure)
        assertThat(failure.suppressed).containsExactly(cleanupFailure)
    }

    @Test
    fun `unknown user executes work without a user context`() {
        givenUsername("unknown")
        whenever(joinPoint.proceed()).thenAnswer {
            assertThat(UserContext.get()).isNull()
            "result"
        }

        assertThat(aspect.aroundRequest(joinPoint)).isEqualTo("result")
        verify(statement).execute("call pkg_vpd_ctx.clear_client_identifier()")
    }

    @Test
    fun `absent username does not set or clear database identifier`() {
        aspect.aroundRequest(joinPoint)

        verifyNoInteractions(preparedStatement, statement, repository)
        verify(joinPoint).proceed()
        verify(entityManager).flush()
        verify(connection).commit()
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = ["Bearer invalid-token"])
    fun `ignores absent or malformed authorization header`(header: String?) {
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn(header)
        assertThat(aspect.getDeliusUsername()).isNull()
    }

    @Test
    fun `reads username from bearer token`() {
        givenUsername("TestUser")
        assertThat(aspect.getDeliusUsername()).isEqualTo("TestUser")
    }

    @Test
    fun `ignores missing or non string username claims`() {
        givenUsername(null)
        assertThat(aspect.getDeliusUsername()).isNull()
        givenUsername(123)
        assertThat(aspect.getDeliusUsername()).isNull()
    }

    private fun givenUsername(username: Any?) {
        val claims = JWTClaimsSet.Builder().apply {
            if (username != null) claim("user_name", username)
        }.build()
        val token = SignedJWT(JWSHeader(JWSAlgorithm.HS256), claims).apply {
            sign(MACSigner(ByteArray(32)))
        }.serialize()
        whenever(request.getHeader(HttpHeaders.AUTHORIZATION)).thenReturn("Bearer $token")
    }
}
