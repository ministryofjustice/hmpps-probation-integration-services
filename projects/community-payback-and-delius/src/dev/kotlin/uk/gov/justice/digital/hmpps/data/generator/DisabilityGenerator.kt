package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.entity.person.Disability
import java.time.LocalDate

object DisabilityGenerator {
    val DATASET = DatasetGenerator.generateDataset(code = "DISABILITY TEST DATA")
    val TYPE = ReferenceDataGenerator.generateReferenceData(
        code = "D1",
        description = "Disability type",
        datasetId = DATASET.id
    )
    val CONDITION =
        ReferenceDataGenerator.generateReferenceData(code = "C1", description = "Condition", datasetId = DATASET.id)
    val DIAGNOSED =
        ReferenceDataGenerator.generateReferenceData(code = "Y", description = "Diagnosed", datasetId = DATASET.id)

    val COMPLETE = Disability(
        id = IdGenerator.getAndIncrement(),
        person = PersonGenerator.DEFAULT_PERSON,
        type = TYPE,
        condition = CONDITION,
        diagnosed = DIAGNOSED,
        startDate = LocalDate.of(2020, 1, 2),
        endDate = LocalDate.of(2021, 3, 4),
        notes = "Disability notes"
    )
    val OPTIONAL_FIELDS_MISSING = Disability(
        id = IdGenerator.getAndIncrement(),
        person = PersonGenerator.DEFAULT_PERSON,
        type = TYPE,
        condition = null,
        diagnosed = null,
    )
    val TYPE_MISSING = Disability(
        id = IdGenerator.getAndIncrement(),
        person = PersonGenerator.DEFAULT_PERSON,
        type = null,
        condition = null,
        diagnosed = null,
        notes = "Type not recorded"
    )
    val DELETED = Disability(
        id = IdGenerator.getAndIncrement(),
        person = PersonGenerator.DEFAULT_PERSON,
        type = TYPE,
        condition = CONDITION,
        diagnosed = DIAGNOSED,
        softDeleted = true,
    )
    val OTHER_PERSON = Disability(
        id = IdGenerator.getAndIncrement(),
        person = PersonGenerator.SECOND_PERSON,
        type = TYPE,
        condition = CONDITION,
        diagnosed = DIAGNOSED,
    )
}
