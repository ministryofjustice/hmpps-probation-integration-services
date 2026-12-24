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
import uk.gov.justice.digital.hmpps.data.TestData.PersonData
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = RANDOM_PORT)
internal class AppointmentIntegrationTest @Autowired constructor(private val mockMvc: MockMvc) {
    @Test
    fun `unknown crn returns not found`() {
        mockMvc.get("/person/DOESNOTEXIST/future-appointments") { withToken() }
            .andExpect {
                status { isNotFound() }
                jsonPath("$.message") { value("Person with CRN of DOESNOTEXIST not found") }
            }
    }

    @Test
    fun `unsuitable case returns forbidden`() {
        mockMvc.get("/person/${PersonData.SUSPENDED.crn}/future-appointments") { withToken() }
            .andExpect {
                status { isForbidden() }
                jsonPath("$.message") { value("${PersonData.SUSPENDED.crn} does not meet the eligibility criteria") }
            }
        mockMvc.get("/person/${PersonData.SUSPENDED.crn}/past-appointments") { withToken() }
            .andExpect {
                status { isForbidden() }
                jsonPath("$.message") { value("${PersonData.SUSPENDED.crn} does not meet the eligibility criteria") }
            }
    }

    @Test
    fun `get future appointments`() {
        mockMvc.get("/person/${PersonData.DEFAULT.crn}/future-appointments") { withToken() }
            .andExpect {
                status { isOk() }
                content {
                    json(
                        """
                        {
                          "content": [
                            {
                              "id": ${TestData.AppointmentData.FUTURE_APPOINTMENT.id},
                              "date": "2050-01-01",
                              "startTime": "09:00:00",
                              "endTime": "09:30:00",
                              "type": "Office Appointment",
                              "typeCode": "COF",
                              "practitioner": {
                                "name": {
                                  "forename": "Test",
                                  "surname": "Staff"
                                }
                              },
                              "location": {
                                "houseNumber": "123",
                                "buildingName": "Building name",
                                "street": "High Street",
                                "town": "Test Town",
                                "district": "Test District",
                                "county": "Test County",
                                "postcode": "TE1 1ST",
                                "telephoneNumber": "01219991234",
                                "code": "N01OFF1"
                              },
                              "nationalStandards": false,
                              "lastUpdatedAt": "2024-01-01T00:00:00Z",
                              "licenceCondition": {
                                "id": ${TestData.LicenceConditionData.LICENCE_CONDITION.id},
                                "mainCategory": {
                                  "code": "ALC",
                                  "description": "Alcohol Monitoring (Electronic Monitoring)"
                                },
                                "subCategory": {
                                  "code": "ALC",
                                  "description": "You must not drink any alcohol until [END DATE]. You will need to wear an electronic tag all the time so we can check this."
                                }
                              }
                            },
                            {
                              "id": ${TestData.AppointmentData.FUTURE_NO_LOCATION.id},
                              "date": "2050-01-01",
                              "startTime": "12:00:00",
                              "endTime": "13:30:00",
                              "type": "Office Appointment",
                              "typeCode": "COF",
                              "practitioner": {
                                "name": {
                                  "forename": "Test",
                                  "surname": "Staff"
                                }
                              },
                              "nationalStandards": false,
                              "lastUpdatedAt": "2024-01-01T00:00:00Z"
                            },
                            {
                            "id": ${TestData.AppointmentData.FUTURE_UPW_CONTACT.id},
                              "date": "2050-01-01",
                              "startTime": "12:30:00",
                              "endTime": "13:15:00",
                              "type": "Office Appointment",
                              "typeCode": "COF",
                              "practitioner": {
                                "name": {
                                  "forename": "Test",
                                  "surname": "Staff"
                                }
                              },
                              "location": {
                                "houseNumber": "123",
                                "buildingName": "Building name",
                                "street": "High Street",
                                "town": "Test Town",
                                "district": "Test District",
                                "county": "Test County",
                                "postcode": "TE1 1ST",
                                "telephoneNumber": "01219991234",
                                "code": "N01OFF1"
                              },
                              "attended": false,
                              "complied": false,
                              "nationalStandards": false,
                              "lastUpdatedAt": "2024-01-01T00:00:00Z",
                              "unpaidWork": {
                                "pickUpLocation": {
                                  "houseNumber": "123",
                                  "buildingName": "Building name",
                                  "street": "High Street",
                                  "town": "Test Town",
                                  "district": "Test District",
                                  "county": "Test County",
                                  "postcode": "TE1 1ST",
                                  "telephoneNumber": "01219991234",
                                  "code": "N01OFF1"
                                },
                                "project": {
                                  "code": "PRJ1",
                                  "description": "Project 1",
                                  "address": {
                                    "houseNumber": "1",
                                    "buildingName": "Building Name",
                                    "street": "Street",
                                    "town": "Town",
                                    "district": "District",
                                    "county": "County",
                                    "postcode": "NE1 2SW"
                                  }
                                }
                              }
                            }
                          ],
                          "page": {
                            "size": 10,
                            "number": 0,
                            "totalElements": 3,
                            "totalPages": 1
                          }
                        }
                        """.trimIndent(),
                        JsonCompareMode.STRICT
                    )
                }
            }
    }

    @Test
    fun `get past appointments`() {
        mockMvc.get("/person/${PersonData.DEFAULT.crn}/past-appointments") { withToken() }
            .andExpect {
                status { isOk() }
                content {
                    json(
                        """
                        {
                          "content": [
                            {
                            "id": ${TestData.AppointmentData.PAST_ATTENDED.id},
                              "date": "2020-01-01",
                              "startTime": "15:00:00",
                              "endTime": "15:30:00",
                              "type": "Office Appointment",
                              "typeCode": "COF",
                              "practitioner": {
                                "name": {
                                  "forename": "Test",
                                  "surname": "Staff"
                                }
                              },
                              "location": {
                                "houseNumber": "123",
                                "buildingName": "Building name",
                                "street": "High Street",
                                "town": "Test Town",
                                "district": "Test District",
                                "county": "Test County",
                                "postcode": "TE1 1ST",
                                "telephoneNumber": "01219991234",
                                "code": "N01OFF1"
                              },
                              "attended": true,
                              "complied": true,
                              "outcome": "Attended - Complied",
                              "nationalStandards": false,
                              "lastUpdatedAt": "2024-01-01T00:00:00Z"
                            },
                            {
                            "id": ${TestData.AppointmentData.PAST_NO_EVENT.id},
                              "date": "2020-01-01",
                              "startTime": "15:00:00",
                              "endTime": "15:30:00",
                              "type": "Office Appointment",
                              "typeCode": "COF",
                              "practitioner": {
                                "name": {
                                  "forename": "Test",
                                  "surname": "Staff"
                                }
                              },
                              "location": {
                                "houseNumber": "123",
                                "buildingName": "Building name",
                                "street": "High Street",
                                "town": "Test Town",
                                "district": "Test District",
                                "county": "Test County",
                                "postcode": "TE1 1ST",
                                "telephoneNumber": "01219991234",
                                "code": "N01OFF1"
                              },
                              "nationalStandards": false,
                              "lastUpdatedAt": "2024-01-01T00:00:00Z"
                            },
                            {
                            "id": ${TestData.AppointmentData.PAST_UPW_CONTACT.id},
                              "date": "2020-01-01",
                              "startTime": "12:30:00",
                              "endTime": "13:15:00",
                              "type": "Office Appointment",
                              "typeCode": "COF",
                              "practitioner": {
                                "name": {
                                  "forename": "Test",
                                  "surname": "Staff"
                                }
                              },
                              "location": {
                                "houseNumber": "123",
                                "buildingName": "Building name",
                                "street": "High Street",
                                "town": "Test Town",
                                "district": "Test District",
                                "county": "Test County",
                                "postcode": "TE1 1ST",
                                "telephoneNumber": "01219991234",
                                "code": "N01OFF1"
                              },
                              "attended": false,
                              "complied": false,
                              "nationalStandards": false,
                              "lastUpdatedAt": "2024-01-01T00:00:00Z",
                              "unpaidWork": {
                                "pickUpLocation": {
                                  "houseNumber": "123",
                                  "buildingName": "Building name",
                                  "street": "High Street",
                                  "town": "Test Town",
                                  "district": "Test District",
                                  "county": "Test County",
                                  "postcode": "TE1 1ST",
                                  "telephoneNumber": "01219991234",
                                  "code": "N01OFF1"
                                },
                                "project": {
                                  "code": "PRJ1",
                                  "description": "Project 1",
                                  "address": {
                                    "houseNumber": "1",
                                    "buildingName": "Building Name",
                                    "street": "Street",
                                    "town": "Town",
                                    "district": "District",
                                    "county": "County",
                                    "postcode": "NE1 2SW"
                                  }
                                }
                              }
                            },
                            {
                            "id": ${TestData.AppointmentData.PAST_NOT_ATTENDED.id},
                              "date": "2020-01-01",
                              "startTime": "10:00:00",
                              "endTime": "10:45:00",
                              "type": "Office Appointment",
                              "typeCode": "COF",
                              "practitioner": {
                                "name": {
                                  "forename": "Test",
                                  "surname": "Staff"
                                }
                              },
                              "location": {
                                "houseNumber": "123",
                                "buildingName": "Building name",
                                "street": "High Street",
                                "town": "Test Town",
                                "district": "Test District",
                                "county": "Test County",
                                "postcode": "TE1 1ST",
                                "telephoneNumber": "01219991234",
                                "code": "N01OFF1"
                              },
                              "attended": false,
                              "complied": false,
                              "nationalStandards": false,
                              "lastUpdatedAt": "2024-01-01T00:00:00Z",
                              "licenceCondition": {
                                "id": ${TestData.LicenceConditionData.LICENCE_CONDITION.id},
                                "mainCategory": {
                                  "code": "ALC",
                                  "description": "Alcohol Monitoring (Electronic Monitoring)"
                                },
                                "subCategory": {
                                  "code": "ALC",
                                  "description": "You must not drink any alcohol until [END DATE]. You will need to wear an electronic tag all the time so we can check this."
                                }
                              }
                            }
                          ],
                          "page": {
                            "size": 10,
                            "number": 0,
                            "totalElements": 4,
                            "totalPages": 1
                          }
                        }
                        """.trimIndent(),
                        JsonCompareMode.STRICT
                    )
                }
            }
    }

    @Test
    fun `exclude unpaid work appointments by project code`() {
        mockMvc
            .get("/person/${PersonData.DEFAULT.crn}/future-appointments?excludeUnpaidWorkProjects=${TestData.UnpaidWorkData.UNPAID_WORK_PROJECT_1.code}") { withToken() }
            .andExpect {
                status { isOk() }
                jsonPath("$.content.length()") { value(2) }
                jsonPath("$.page.totalElements") { value(2) }
                jsonPath("$.content[*].unpaidWork") { doesNotExist() }
            }
        mockMvc
            .get("/person/${PersonData.DEFAULT.crn}/past-appointments?excludeUnpaidWorkProjects=${TestData.UnpaidWorkData.UNPAID_WORK_PROJECT_1.code}") { withToken() }
            .andExpect {
                status { isOk() }
                jsonPath("$.content.length()") { value(3) }
                jsonPath("$.page.totalElements") { value(3) }
                jsonPath("$.content[*].unpaidWork") { doesNotExist() }
            }
    }

    @Test
    fun `supports pagination`() {
        mockMvc.get("/person/${PersonData.DEFAULT.crn}/future-appointments?page=1&size=1") { withToken() }
            .andExpect {
                status { isOk() }
                content {
                    json(
                        """
                        {
                          "content": [
                            {
                              "id": ${TestData.AppointmentData.FUTURE_NO_LOCATION.id},
                              "date": "2050-01-01",
                              "startTime": "12:00:00",
                              "endTime": "13:30:00",
                              "type": "Office Appointment",
                              "typeCode": "COF",
                              "practitioner": {
                                "name": {
                                  "forename": "Test",
                                  "surname": "Staff"
                                }
                              },
                              "nationalStandards": false,
                              "lastUpdatedAt": "2024-01-01T00:00:00Z"
                            }
                          ],
                          "page": {
                            "size": 1,
                            "number": 1,
                            "totalElements": 3,
                            "totalPages": 3
                          }
                        }
                        """.trimIndent(),
                        JsonCompareMode.STRICT
                    )
                }
            }
    }

    @Test
    fun `person with no appointments has empty list in response`() {
        mockMvc.get("/person/${PersonData.BASIC.crn}/future-appointments") { withToken() }
            .andExpect {
                status { isOk() }
                content {
                    json(
                        """
                        {
                          "content": [],
                          "page": {
                            "size": 10,
                            "number": 0,
                            "totalElements": 0,
                            "totalPages": 0
                          }
                        }
                        """.trimIndent(),
                        JsonCompareMode.STRICT
                    )
                }
            }
    }
}
