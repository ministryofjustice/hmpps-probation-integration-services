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
internal class PersonalDetailsIntegrationTest @Autowired constructor(private val mockMvc: MockMvc) {
    @Test
    fun `unknown crn returns not found`() {
        mockMvc.get("/person/DOESNOTEXIST/name") { withToken() }
            .andExpect {
                status { isNotFound() }
                jsonPath("$.message") { value("Person with CRN of DOESNOTEXIST not found") }
            }
    }

    @Test
    fun `unsuitable case returns forbidden`() {
        mockMvc.get("/person/${PersonData.SUSPENDED.crn}/personal-details") { withToken() }
            .andExpect {
                status { isForbidden() }
                jsonPath("$.status") { value(403) }
                jsonPath("$.message") { value("${PersonData.SUSPENDED.crn} does not meet the eligibility criteria") }
            }
    }

    @Test
    fun `get person name`() {
        mockMvc.get("/person/${PersonData.DEFAULT.crn}/name") { withToken() }
            .andExpect {
                status { isOk() }
                content { json("""{"forename":"Test","middleName":"Middle Name","surname":"One"}""") }
            }
    }

    @Test
    fun `get personal details`() {
        mockMvc.get("/person/${PersonData.DEFAULT.crn}/personal-details") { withToken() }
            .andExpect {
                status { isOk() }
                content {
                    json(
                        """
                        {
                          "name": {
                            "forename": "Test",
                            "middleName": "Middle Name",
                            "surname": "One"
                          },
                          "preferredName": "Tester",
                          "dateOfBirth": "1990-01-01",
                          "lastUpdatedAt": "2025-05-01T10:15:00+01:00",
                          "mainAddress": {
                            "houseNumber": "1",
                            "buildingName": "My Building",
                            "street": "My Street",
                            "town": "My Town",
                            "district": "My District",
                            "county": "My County",
                            "postcode": "TE1 1ST",
                            "lastUpdatedAt": "2025-04-12T12:15:00+01:00"
                          },
                          "telephoneNumber": "01000000001",
                          "mobileNumber": "07111111111",
                          "emailAddress": "person.one@example.com",
                          "emergencyContacts": [
                            {
                              "name": {
                                "forename": "Joe",
                                "surname": "Bloggs"
                              },
                              "relationship": "Sister",
                              "mobileNumber": "07333333333",
                              "emailAddress": "joe.bloggs@example.com",
                              "lastUpdatedAt": "2025-03-10T14:30:00Z"
                            }
                          ],
                          "preferredLanguage": {
                            "code": "102",
                            "description": "Welsh"
                          },
                          "hasDisability": true,
                          "disabilityAnswer": {
                            "code": "OPT01",
                            "description": "Yes additional need, disability, long term condition/illness"
                          },
                          "practitioner": {
                            "code": "N01S001",
                            "name": {
                              "forename": "Test",
                              "surname": "Staff"
                            },
                            "telephoneNumber": "07000000000",
                            "team": {
                              "telephoneNumber": "01000000001",
                              "officeAddresses": [
                                {
                                  "houseNumber": "123",
                                  "buildingName": "Building name",
                                  "street": "High Street",
                                  "town": "Test Town",
                                  "district": "Test District",
                                  "county": "Test County",
                                  "postcode": "TE1 1ST",
                                  "telephoneNumber": "01219991234",
                                  "code": "N01OFF1"
                                }
                              ]
                            },
                            "pdu": {
                              "code": "N07ALL",
                              "description": "All London"
                            },
                            "region": {
                              "code": "N07",
                              "description": "London"
                            }
                          }
                        }
                        """.trimIndent(),
                        JsonCompareMode.STRICT
                    )
                }
            }
    }

    @Test
    fun `person with no main address has null main address in response`() {
        mockMvc.get("/person/${PersonData.BASIC.crn}/personal-details") { withToken() }.andExpect {
            status { isOk() }
            jsonPath("$.mainAddress") { doesNotExist() }
            jsonPath("$.emergencyContacts.length()") { value(0) }
            jsonPath("$.practitioner.telephoneNumber") { isNotEmpty() }
            jsonPath("$.lastUpdatedAt") { isNotEmpty() }
        }
    }

    @Test
    fun `LAO restricted case returns forbidden`() {
        mockMvc.get("/person/${PersonData.LAO_RESTRICTED.crn}/personal-details") { withToken() }.andExpect {
            status { isForbidden() }
            jsonPath("$.status") { value(403) }
            jsonPath("$.message") { value("${PersonData.LAO_RESTRICTED.crn} does not meet the eligibility criteria") }
        }
    }
}
