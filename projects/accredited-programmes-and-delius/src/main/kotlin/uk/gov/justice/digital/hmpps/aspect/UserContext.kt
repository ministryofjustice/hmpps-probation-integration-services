package uk.gov.justice.digital.hmpps.aspect

import com.nimbusds.jwt.SignedJWT
import jakarta.servlet.http.HttpServletRequest
import jakarta.persistence.EntityManager
import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.annotation.Around
import org.aspectj.lang.annotation.Aspect
import org.springframework.http.HttpHeaders
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import uk.gov.justice.digital.hmpps.user.AuditUserRepository
import java.lang.annotation.Inherited

@Inherited
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class WithDeliusUser

@Aspect
@Component
class DeliusUserAspect(
    private val namedParameterJdbcTemplate: NamedParameterJdbcTemplate,
    private val jdbcTemplate: JdbcTemplate,
    private var httpServletRequest: HttpServletRequest,
    private val aur: AuditUserRepository,
    transactionManager: PlatformTransactionManager,
    private val entityManager: EntityManager,
) {
    private val transaction = TransactionTemplate(transactionManager).apply {
        propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }

    // Wraps controller with db call pkg_vpd_ctx.set_client_identifier so that web application logged-in username is used
    // when updating the user field in notes. Without this wrapper, service name is used in notes.
    @Around("@annotation(uk.gov.justice.digital.hmpps.aspect.WithDeliusUser)")
    fun aroundRequest(joinPoint: ProceedingJoinPoint): Any? {
        val username = getDeliusUsername()
        return transaction.execute {
            var failure: Throwable? = null
            try {
                username?.let {
                    namedParameterJdbcTemplate.update(
                        "call pkg_vpd_ctx.set_client_identifier(:dbName)",
                        MapSqlParameterSource().addValue("dbName", it)
                    )
                    aur.findUserByUsername(it)?.also { user ->
                        userContext.set(UserContext(user.username, user.id))
                    }
                }
                joinPoint.proceed().also {
                    // Execute deferred writes while the Oracle session still identifies the user.
                    entityManager.flush()
                }
            } catch (exception: Throwable) {
                failure = exception
                throw exception
            } finally {
                userContext.remove()
                if (username != null) {
                    clearClientIdentifier(failure)
                }
            }
        }
    }

    private fun clearClientIdentifier(failure: Throwable?) {
        try {
            jdbcTemplate.execute("call pkg_vpd_ctx.clear_client_identifier()")
        } catch (cleanupFailure: Throwable) {
            if (failure == null) throw cleanupFailure
            failure.addSuppressed(cleanupFailure)
        }
    }

    fun getDeliusUsername(): String? {
        return try {
            httpServletRequest.getHeader(HttpHeaders.AUTHORIZATION)?.let {
                val claims = SignedJWT.parse(it.replace("Bearer ", "")).jwtClaimsSet?.claims
                if (claims?.containsKey("user_name") == true) claims["user_name"] as? String else null
            }
        } catch (ignored: Exception) {
            null
        }
    }

    companion object {
        internal val userContext: ThreadLocal<UserContext?> = ThreadLocal<UserContext?>()
    }
}

data class UserContext(val username: String, val userId: Long) {
    companion object {
        fun get(): UserContext? = DeliusUserAspect.userContext.get()
    }
}
