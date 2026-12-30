package uk.gov.justice.digital.hmpps

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import uk.gov.justice.digital.hmpps.data.TestData
import uk.gov.justice.digital.hmpps.data.generator.UserGenerator
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = RANDOM_PORT)
internal class IntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
) {
    @Test
    fun `returns staff details for user`() {
        mockMvc.get("/user/${TestData.UserData.USER.username}") { withToken() }.andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {
                      "username": "${TestData.UserData.USER.username}",
                      "staff": {
                        "code": "N01S001",
                        "teams": [
                          {
                            "code": "N01T01",
                            "description": "Example Team One",
                            "localAdminUnit": {
                              "code": "N01LAU",
                              "description": "Example LAU",
                              "probationDeliveryUnit": {
                                "code": "N01PDU",
                                "description": "Example PDU",
                                "provider": { "code": "N01", "description": "Example Provider" }
                              }
                            }
                          },
                          {
                            "code": "N01T02",
                            "description": "Example Team Two",
                            "localAdminUnit": {
                              "code": "N01LAU",
                              "description": "Example LAU",
                              "probationDeliveryUnit": {
                                "code": "N01PDU",
                                "description": "Example PDU",
                                "provider": { "code": "N01", "description": "Example Provider" }
                              }
                            }
                          }
                        ]
                      }
                    }
                    """.trimIndent(),
                    JsonCompareMode.STRICT,
                )
            }
        }
    }

    @Test
    fun `returns an empty teams array for staff without teams`() {
        mockMvc.get("/user/${TestData.UserData.USER_WITHOUT_TEAMS.username}") { withToken() }.andExpect {
            status { isOk() }
            content {
                json(
                    """
                    {
                      "username": "${TestData.UserData.USER_WITHOUT_TEAMS.username}", 
                      "staff": {"code":"N01S002", "teams":[]}
                    }
                    """.trimIndent(),
                    JsonCompareMode.STRICT
                )
            }
        }
    }

    @Test
    fun `returns not found for an unknown username`() {
        mockMvc.get("/user/UNKNOWN") { withToken() }
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `returns no staff for a user without a staff record`() {
        mockMvc.get("/user/${UserGenerator.AUDIT_USER.username}") { withToken() }.andExpect {
            status { isOk() }
            content { json("""{"username": "${UserGenerator.AUDIT_USER.username}"}""", JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `requires authentication`() {
        mockMvc.get("/user/${TestData.UserData.USER.username}")
            .andExpect { status { isUnauthorized() } }
    }
}
