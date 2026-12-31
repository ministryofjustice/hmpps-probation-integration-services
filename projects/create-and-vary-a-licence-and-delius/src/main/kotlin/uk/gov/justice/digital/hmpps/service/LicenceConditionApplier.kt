package uk.gov.justice.digital.hmpps.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.audit.service.OptimisationTables
import uk.gov.justice.digital.hmpps.integrations.cvl.ActivatedLicence
import uk.gov.justice.digital.hmpps.integrations.cvl.telemetryProperties
import uk.gov.justice.digital.hmpps.integrations.delius.manager.entity.PersonManager
import uk.gov.justice.digital.hmpps.integrations.delius.manager.entity.PersonManagerRepository
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.*
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.LicenceConditionCategory.Companion.BESPOKE_CATEGORY_CODE
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.LicenceConditionCategory.Companion.STANDARD_CATEGORY_CODE
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.ReferenceData.Companion.BESPOKE_SUB_CATEGORY_CODE
import uk.gov.justice.digital.hmpps.integrations.delius.sentence.entity.ReferenceData.Companion.STANDARD_SUB_CATEGORY_CODE
import java.time.LocalDate
import java.time.ZonedDateTime

const val STANDARD_PREFIX = """
    |Licence Condition created automatically from the Create and Vary a licence system to reflect the Standard Licence Condition set as identified below:
""".trimMargin()

const val LIMITED_PREFIX = """
    |Licence Condition created automatically from the Create and Vary a licence system
""".trimMargin()

val CONDITION_PREFIX = "$LIMITED_PREFIX of"

@Service
class LicenceConditionApplier(
    private val custodyRepository: CustodyRepository,
    private val personManagerRepository: PersonManagerRepository,
    private val cvlMappingRepository: CvlMappingRepository,
    private val licenceConditionCategoryRepository: LicenceConditionCategoryRepository,
    private val referenceDataRepository: ReferenceDataRepository,
    private val licenceConditionService: LicenceConditionService,
    private val contactService: ContactService,
    private val optimisationTables: OptimisationTables,
) {
    @Transactional
    fun applyLicenceConditions(
        crn: String,
        activatedLicence: ActivatedLicence,
        occurredAt: ZonedDateTime
    ): List<ActionResult> {
        val properties = mutableMapOf(
            "crn" to crn,
            "startDate" to activatedLicence.startDate.toString(),
            "occurredAt" to occurredAt.toString()
        )
        val com = personManagerRepository.findByPersonCrnOrPersonNomsNumber(crn)
            ?: return listOf(ActionResult.Ignored("CRN not found", properties))
        val sentences = custodyRepository.findCustodialSentences(crn).filter { custody ->
            custody.keyDates.none { it.type.code == ReferenceData.SENTENCE_EXPIRY_CODE && it.date < LocalDate.now() }
        }
        properties += mapOf("sentenceCount" to sentences.size.toString())
        optimisationTables.rebuild(com.person.id)

        return if (sentences.isEmpty()) {
            listOf(ActionResult.Ignored("No Custodial Sentences", properties))
        } else {
            val latestSentence = sentences.maxBy { it.disposal.expectedEndDate() }
            applyLicenceConditions(
                SentencedCase(
                    com,
                    latestSentence.disposal,
                    licenceConditionService.findByDisposalId(latestSentence.disposal.id)
                ),
                activatedLicence,
                occurredAt
            )
        }
    }

    private fun applyLicenceConditions(
        sentencedCase: SentencedCase,
        activatedLicence: ActivatedLicence,
        occurredAt: ZonedDateTime
    ): List<ActionResult> {
        if (activatedLicence.startDate == null) {
            return listOf(
                ActionResult.Ignored(
                    "No Start Date",
                    activatedLicence.telemetryProperties(sentencedCase.sentence.event.number)
                )
            )
        }
        val standardResult = activatedLicence.standardConditions(sentencedCase)
        val additionalResult = activatedLicence.additionalConditions(sentencedCase)
        val bespokeResult = activatedLicence.bespokeConditions(sentencedCase)
        val results = listOfNotNull(standardResult, additionalResult, bespokeResult)
        if (results.isNotEmpty()) {
            contactService.createContact(sentencedCase.sentence, sentencedCase.com, occurredAt)
        }
        return results.ifEmpty {
            listOf(
                ActionResult.Success(
                    ActionResult.Type.NoChangeToLicenceConditions,
                    activatedLicence.telemetryProperties(sentencedCase.sentence.event.number)
                )
            )
        }
    }

    private fun ActivatedLicence.standardConditions(
        sentencedCase: SentencedCase
    ): ActionResult? {
        val category = licenceConditionCategoryRepository.getByCode(STANDARD_CATEGORY_CODE)
        val subCategory = referenceDataRepository.getLicenceConditionSubCategory(STANDARD_SUB_CATEGORY_CODE)
        val described = conditions.ap.standard
        return if (
            sentencedCase.licenceConditions.none {
                it.mainCategory.code == category.code && it.subCategory.code == subCategory.code && described.isNotEmpty()
            }
        ) {
            licenceConditionService.createLicenceCondition(
                disposal = sentencedCase.sentence,
                startDate = startDate!!,
                category = category,
                subCategory = subCategory,
                prefix = STANDARD_PREFIX,
                cvlText = described.joinToString(System.lineSeparator()) { it.descriptionOrText },
                com = sentencedCase.com
            )
            ActionResult.Success(
                ActionResult.Type.StandardLicenceConditionAdded,
                telemetryProperties(sentencedCase.sentence.event.number)
            )
        } else {
            null
        }
    }

    private fun ActivatedLicence.additionalConditions(
        sentencedCase: SentencedCase
    ): ActionResult? {
        val additions = conditions.ap.additional.mapNotNull { condition ->
            val cvlMapping = when (condition.type) {
                "ELECTRONIC_MONITORING" -> cvlMappingRepository
                    .getByCvlCodeAndModifier(condition.code, condition.restrictions?.firstOrNull()?.modifier)

                else -> cvlMappingRepository.getByCvlCode(condition.code)
            }
            if (
                sentencedCase.licenceConditions.none {
                    it.mainCategory.code == cvlMapping.mainCategory.code && it.subCategory.code == cvlMapping.subCategory.code
                }
            ) {
                licenceConditionService.createLicenceCondition(
                    sentencedCase.sentence,
                    startDate!!,
                    cvlMapping.mainCategory,
                    cvlMapping.subCategory,
                    if (!cvlMapping.populateNotes) LIMITED_PREFIX else CONDITION_PREFIX,
                    if (!cvlMapping.populateNotes) null else condition.descriptionOrText,
                    sentencedCase.com
                )
            } else {
                null
            }
        }
        return if (additions.isNotEmpty()) {
            ActionResult.Success(
                ActionResult.Type.AdditionalLicenceConditionAdded,
                telemetryProperties(sentencedCase.sentence.event.number)
            )
        } else {
            null
        }
    }

    private fun ActivatedLicence.bespokeConditions(
        sentencedCase: SentencedCase
    ): ActionResult? {
        val additions = conditions.ap.bespoke.mapNotNull { condition ->
            val category = licenceConditionCategoryRepository.getByCode(BESPOKE_CATEGORY_CODE)
            val subCategory = referenceDataRepository.getLicenceConditionSubCategory(BESPOKE_SUB_CATEGORY_CODE)
            if (sentencedCase.licenceConditions.none { it.mainCategory.code == category.code && it.subCategory.code == subCategory.code }) {
                licenceConditionService.createLicenceCondition(
                    disposal = sentencedCase.sentence,
                    startDate = startDate!!,
                    category = category,
                    subCategory = subCategory,
                    prefix = CONDITION_PREFIX,
                    cvlText = condition.descriptionOrText,
                    com = sentencedCase.com
                )
            } else {
                null
            }
        }
        return if (additions.isNotEmpty()) {
            ActionResult.Success(
                ActionResult.Type.BespokeLicenceConditionAdded,
                telemetryProperties(sentencedCase.sentence.event.number)
            )
        } else {
            null
        }
    }
}

class SentencedCase(
    val com: PersonManager,
    val sentence: Disposal,
    val licenceConditions: List<LicenceCondition>
)
