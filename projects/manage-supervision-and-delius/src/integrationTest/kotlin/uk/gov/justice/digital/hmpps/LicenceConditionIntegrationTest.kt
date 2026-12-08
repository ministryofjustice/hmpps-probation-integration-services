package uk.gov.justice.digital.hmpps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import uk.gov.justice.digital.hmpps.api.model.sentence.LicenceCondition
import uk.gov.justice.digital.hmpps.api.model.sentence.LicenceConditionNoteDetail
import uk.gov.justice.digital.hmpps.api.model.sentence.NoteDetail
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LC_WITH_NOTES
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LIC_COND_MAIN_CAT
import uk.gov.justice.digital.hmpps.data.generator.LicenceConditionGenerator.LIC_COND_SUB_CAT
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator
import uk.gov.justice.digital.hmpps.service.toSummary
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.contentAsJson
import uk.gov.justice.digital.hmpps.test.MockMvcExtensions.withToken
import java.time.LocalDate

class LicenceConditionIntegrationTest : IntegrationTestBase() {

    @Test
    fun `unauthorized status returned`() {
        mockMvc.get("/sentence/${PersonGenerator.OVERVIEW.crn}/licence-condition/1/note/1")
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `licence condition not found`() {
        val response =
            mockMvc.get("/sentence/${PersonGenerator.OVERVIEW.crn}/licence-condition/1/note/6") { withToken() }
                .andExpect { status { isOk() } }
                .andReturn().response.contentAsJson<LicenceConditionNoteDetail>()

        val expected = LicenceConditionNoteDetail(PersonGenerator.OVERVIEW.toSummary())

        assertEquals(expected, response)
    }

    @Test
    fun `note not found`() {
        val response = mockMvc
            .get("/sentence/${PersonGenerator.OVERVIEW.crn}/licence-condition/${LC_WITH_NOTES.id}/note/7") {
                withToken()
            }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<LicenceConditionNoteDetail>()

        val expected = LicenceConditionNoteDetail(
            PersonGenerator.OVERVIEW.toSummary(),
            LicenceCondition(
                LC_WITH_NOTES.id,
                LIC_COND_MAIN_CAT.code,
                LIC_COND_MAIN_CAT.description,
                LIC_COND_SUB_CAT.description,
                LocalDate.now().minusDays(7),
                LocalDate.now(),
                active = true,
                subcode = LIC_COND_SUB_CAT.code
            )
        )

        assertEquals(expected, response)
    }

    @Test
    fun `get note for licence condition`() {
        val response = mockMvc
            .get("/sentence/${PersonGenerator.OVERVIEW.crn}/licence-condition/${LC_WITH_NOTES.id}/note/1") {
                withToken()
            }
            .andExpect { status { isOk() } }
            .andReturn().response.contentAsJson<LicenceConditionNoteDetail>()

        val expected = LicenceConditionNoteDetail(
            PersonGenerator.OVERVIEW.toSummary(),
            LicenceCondition(
                LC_WITH_NOTES.id,
                LIC_COND_MAIN_CAT.code,
                LIC_COND_MAIN_CAT.description,
                LIC_COND_SUB_CAT.description,
                LocalDate.now().minusDays(7),
                LocalDate.now(),
                licenceConditionNote = NoteDetail(
                    1,
                    "CVL Service",
                    LocalDate.of(2024, 4, 22),
                    """
                   ${LicenceConditionGenerator.LONG_NOTE}
                """.trimIndent()
                ),
                active = true,
                subcode = LIC_COND_SUB_CAT.code
            )
        )

        assertEquals(expected, response)
    }
}