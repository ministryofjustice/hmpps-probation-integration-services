package uk.gov.justice.digital.hmpps

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import uk.gov.justice.digital.hmpps.data.TestData.PersonData
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = RANDOM_PORT)
internal class InviteEligibilityIntegrationTest @Autowired constructor(private val mockMvc: MockMvc) {
    @Test
    fun `active case with registration flags`() {
        mockMvc.get("/person/${PersonData.DEFAULT.crn}/invite-eligibility") { withToken() }
            .andExpect {
                status { isOk() }
                content {
                    json(
                        """
                        {
                          "crn": "X000001",
                          "active": true,
                          "regionCode": "N07",
                          "pduCode": "N07ABC",
                          "flags": [
                            "RSTO",
                            "SHPO"
                          ]
                        }
                        """.trimIndent(),
                        JsonCompareMode.STRICT
                    )
                }
            }
    }

    @Test
    fun `active case with violent offender disposal flag`() {
        mockMvc.get("/person/${PersonData.VIOLENT_OFFENDER.crn}/invite-eligibility") { withToken() }
            .andExpect {
                status { isOk() }
                content {
                    json(
                        """
                        {
                          "crn": "X000008",
                          "active": true,
                          "regionCode": "N07",
                          "pduCode": "N07ABC",
                          "flags": [
                            "VO"
                          ]
                        }
                        """.trimIndent(),
                        JsonCompareMode.STRICT
                    )
                }
            }
    }

    @Test
    fun `case with no active event and a deceased date`() {
        mockMvc.get("/person/${PersonData.NO_ACTIVE_EVENT.crn}/invite-eligibility") { withToken() }
            .andExpect {
                status { isOk() }
                content {
                    json(
                        """
                        {
                          "crn": "X000009",
                          "active": false,
                          "regionCode": "N07",
                          "pduCode": "N07ABC",
                          "deceasedDate": "2025-06-30",
                          "flags": []
                        }
                        """.trimIndent(),
                        JsonCompareMode.STRICT
                    )
                }
            }
    }

    @Test
    fun `unknown crn returns not found`() {
        mockMvc.get("/person/DOESNOTEXIST/invite-eligibility") { withToken() }
            .andExpect { status { isNotFound() } }
    }
}
