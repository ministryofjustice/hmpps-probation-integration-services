package uk.gov.justice.digital.hmpps

import org.junit.jupiter.api.Test
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.get
import uk.gov.justice.digital.hmpps.data.generator.AppointmentGenerator
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator
import uk.gov.justice.digital.hmpps.service.asAppointment
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken

internal class AppointmentIntegrationTest : BaseIntegrationTest() {
    @Test
    fun `can retrieve future appointments successfully`() {
        mockMvc
            .get("/next-appointment-details/${PersonGenerator.DEFAULT_PERSON.crn}") { withToken() }
            .andExpect { status { is2xxSuccessful() } }
            .andExpect {
                content {
                    json(
                        """
                        {
                          "responsibleOfficer": {
                            "name": {
                              "forename": "John",
                              "surname": "Smith"
                            },
                            "telephoneNumber": "07247764536"
                          },
                          "futureAppointments": [
                            {
                              "id": ${AppointmentGenerator.FUTURE_APPOINTMENTS[0].id},
                              "type": {
                                "code": "APPT1",
                                "description": "Description of APPT1"
                              },
                              "datetime": "${AppointmentGenerator.FUTURE_APPOINTMENTS[0].asAppointment().datetime}",
                              "location": {
                                "id": ${AppointmentGenerator.FUTURE_APPOINTMENTS[0].location!!.id},
                                "officeDescription": "Default Office",
                                "buildingNumber": "21",
                                "streetName": "Mantle Place",
                                "townCity": "Hearth",
                                "district": "Nr Fire",
                                "postcode": "H34 7TH"
                              },
                              "officer": {
                                "code": "N01UPWS",
                                "name": {
                                  "forename": "Joe",
                                  "surname": "Bloggs"
                                }
                              }
                            },
                            {
                              "id": ${AppointmentGenerator.FUTURE_APPOINTMENTS[1].id},
                              "type": {
                                "code": "APPT1",
                                "description": "Description of APPT1"
                              },
                              "datetime": "${AppointmentGenerator.FUTURE_APPOINTMENTS[1].asAppointment().datetime}",
                              "location": {
                                "id": ${AppointmentGenerator.FUTURE_APPOINTMENTS[1].location!!.id},
                                "officeDescription": "Default Office",
                                "buildingNumber": "21",
                                "streetName": "Mantle Place",
                                "townCity": "Hearth",
                                "district": "Nr Fire",
                                "postcode": "H34 7TH"
                              },
                              "officer": {
                                "code": "D37TEMA",
                                "name": {
                                  "forename": "John",
                                  "surname": "Smith"
                                }
                              }
                            },
                            {
                              "id": ${AppointmentGenerator.FUTURE_APPOINTMENTS[2].id},
                              "type": {
                                "code": "APPT1",
                                "description": "Description of APPT1"
                              },
                              "datetime": "${AppointmentGenerator.FUTURE_APPOINTMENTS[2].asAppointment().datetime}",
                              "location": {
                                "id": ${AppointmentGenerator.FUTURE_APPOINTMENTS[2].location!!.id},
                                "officeDescription": "Default Office",
                                "buildingNumber": "21",
                                "streetName": "Mantle Place",
                                "townCity": "Hearth",
                                "district": "Nr Fire",
                                "postcode": "H34 7TH"
                              },
                              "officer": {
                                "code": "D37TEMA",
                                "name": {
                                  "forename": "John",
                                  "surname": "Smith"
                                }
                              }
                            }
                          ]
                        }
                    """.trimIndent(), JsonCompareMode.STRICT
                    )
                }
            }
    }
}