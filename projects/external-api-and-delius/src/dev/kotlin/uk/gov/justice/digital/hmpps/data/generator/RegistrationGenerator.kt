package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.ReferenceDataGenerator.DATASET_TYPE_OTHER
import uk.gov.justice.digital.hmpps.integration.delius.entity.*
import uk.gov.justice.digital.hmpps.model.Category
import uk.gov.justice.digital.hmpps.model.Level
import java.time.LocalDate

object RegistrationGenerator {
    val CHILD_CONCERNS_TYPE = generateType(RegisterType.CHILD_CONCERNS_CODE)
    val CHILD_PROTECTION_TYPE = generateType(RegisterType.CHILD_PROTECTION_CODE)
    val SERIOUS_FURTHER_OFFENCE_TYPE = generateType(RegisterType.SERIOUS_FURTHER_OFFENCE_CODE)
    val SUICIDE_SELFHARM_TYPE = generateType(RegisterType.SUICIDE_SELFHARM_CODE)
    val WARRANT_SUMMONS_TYPE = generateType(RegisterType.WARRANT_SUMMONS_CODE)
    val MAPPA_TYPE = generateType(RegisterType.MAPPA_CODE)

    val RISK_TO_CHILDREN_TYPE = generateType(RegisterType.RISK_TO_CHILDREN_CODE)
    val RISK_TO_KNOWN_ADULT_TYPE = generateType(RegisterType.RISK_TO_KNOWN_ADULT_CODE)
    val RISK_TO_PRISONER_TYPE = generateType(RegisterType.RISK_TO_PRISONER_CODE)
    val RISK_TO_PUBLIC_TYPE = generateType(RegisterType.RISK_TO_PUBLIC_CODE)
    val RISK_TO_STAFF_TYPE = generateType(RegisterType.RISK_TO_STAFF_CODE)
    val CSEP_TYPE = generateType(RegisterType.CSEP_CODE)

    val CATEGORIES = Category.entries.map { generateReferenceData(it.name) }.associateBy { it.code }
    val LEVELS = Level.entries.map { generateReferenceData(it.name) }.associateBy { it.code }
    val INVALID_MAPPA_LEVEL = generateReferenceData("L1", "Level 1")
    val TEST_REGISTER_LEVEL = generateReferenceData("L", "Test Level")

    fun generateType(code: String, id: Long = IdGenerator.getAndIncrement()) =
        RegisterType(code, "Description for $code", id)

    fun generate(
        type: RegisterType = MAPPA_TYPE,
        category: ReferenceData? = null,
        level: ReferenceData? = TEST_REGISTER_LEVEL,
        date: LocalDate = LocalDate.now(),
        reviewDate: LocalDate? = null,
        notes: String? = null,
        person: Person = DataGenerator.PERSON,
        deRegistered: Boolean = false,
        softDeleted: Boolean = false,
        id: Long = IdGenerator.getAndIncrement()
    ) = RegistrationEntity(
        person.id,
        type,
        category,
        level,
        date,
        reviewDate,
        notes,
        deRegistered,
        softDeleted,
        id
    )

    fun generateReferenceData(
        code: String,
        description: String = "Description of $code",
        dataset: Dataset = DATASET_TYPE_OTHER,
        id: Long = IdGenerator.getAndIncrement(),
    ) = ReferenceData(code, description, dataset, id)
}