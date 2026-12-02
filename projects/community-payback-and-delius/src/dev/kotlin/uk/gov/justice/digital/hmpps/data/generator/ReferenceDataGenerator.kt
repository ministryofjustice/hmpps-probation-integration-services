package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.entity.Dataset
import uk.gov.justice.digital.hmpps.entity.ReferenceData
import uk.gov.justice.digital.hmpps.entity.contact.ContactOutcome
import uk.gov.justice.digital.hmpps.entity.contact.ContactType
import uk.gov.justice.digital.hmpps.entity.contact.EnforcementAction
import uk.gov.justice.digital.hmpps.entity.sentence.DisposalType
import uk.gov.justice.digital.hmpps.entity.sentence.RequirementMainCategory
import uk.gov.justice.digital.hmpps.entity.sentence.RequirementSubCategory
import uk.gov.justice.digital.hmpps.entity.unpaidwork.UnpaidWorkDay
import uk.gov.justice.digital.hmpps.model.Behaviour
import uk.gov.justice.digital.hmpps.model.WorkQuality

object ReferenceDataGenerator {
    val STAFF_GRADE = generateReferenceData(
        code = "PO",
        description = "Probation Officer",
        datasetId = DatasetGenerator.STAFF_GRADE_DATASET.id
    )

    val GROUP_PLACEMENT_PROJECT_TYPE = generateReferenceData(
        code = "G",
        description = "Group Placement",
        datasetId = DatasetGenerator.UPW_PROJECT_TYPE_DATASET.id
    )
    val INDIVIDUAL_PLACEMENT_PROJECT_TYPE = generateReferenceData(
        code = "I",
        description = "Individual Placement",
        datasetId = DatasetGenerator.UPW_PROJECT_TYPE_DATASET.id
    )
    val ELEARNING_PROJECT_TYPE = generateReferenceData(
        code = "ET1",
        description = "ETE - E-Learning",
        datasetId = DatasetGenerator.UPW_PROJECT_TYPE_DATASET.id
    )
    val TRAINING_PROJECT_TYPE = generateReferenceData(
        code = "ET9",
        description = "ETE - Training",
        datasetId = DatasetGenerator.UPW_PROJECT_TYPE_DATASET.id
    )
    val INACTIVE_PROJECT_TYPE = generateReferenceData(
        code = "NA",
        description = "Individual Placement",
        datasetId = DatasetGenerator.UPW_PROJECT_TYPE_DATASET.id,
        selectable = false
    )
    val WORK_QUALITY = WorkQuality.entries.associateWith {
        generateReferenceData(
            code = it.code,
            description = it.name,
            datasetId = DatasetGenerator.UPW_WORK_QUALITY_DATASET.id,
        )
    }
    val BEHAVIOUR = Behaviour.entries.associateWith {
        generateReferenceData(
            code = it.code,
            description = it.name,
            datasetId = DatasetGenerator.UPW_BEHAVIOUR_DATASET.id,
        )
    }
    val NON_WORKING_DAY_CHRISTMAS = generateReferenceData(
        code = "251225",
        description = "Christmas Day",
        datasetId = DatasetGenerator.NON_WORKING_DAYS_DATASET.id,
        selectable = true
    )
    val NON_WORKING_DAY_NEW_YEAR = generateReferenceData(
        code = "010126",
        description = "New Year",
        datasetId = DatasetGenerator.NON_WORKING_DAYS_DATASET.id,
        selectable = true
    )
    val UPW_FREQUENCY_WEEKLY = generateReferenceData(
        code = "WE",
        description = "Weekly",
        datasetId = DatasetGenerator.UPW_FREQUENCY_DATASET.id
    )

    val UPW_APPOINTMENT_TYPE = generateContactType(ContactType.Code.UNPAID_WORK_APPOINTMENT.value)
    val REVIEW_ENFORCEMENT_STATUS_TYPE = generateContactType(ContactType.Code.REVIEW_ENFORCEMENT_STATUS.value)

    val ROM_ENFORCEMENT_ACTION = generateEnforcementAction(
        code = "ROM",
        description = "Refer to Offender Manager",
        responseByPeriod = 7L,
        outstandingContactAction = true,
        contactType = UPW_APPOINTMENT_TYPE
    )

    val ATTENDED_COMPLIED_CONTACT_OUTCOME = generateContactOutcome(
        code = "A",
        description = "Attended - Complied",
        attended = true,
        complied = true,
        enforceable = false,
    )
    val FAILED_TO_ATTEND_CONTACT_OUTCOME = generateContactOutcome(
        code = "F",
        description = "Failed to Attend",
        attended = false,
        complied = false,
        enforceable = true,
    )

    val UPW_RQMNT_MAIN_CATEGORY = generateRequirementMainCategory(
        code = "W",
        description = "Unpaid Work"
    )

    val UPW_RQMNT_SUB_CATEGORY = generateRequirementSubCategory(
        codeValue = "UPW001",
        codeDescription = "Unpaid Work Hours",
        datasetId = DatasetGenerator.UPW_PROJECT_CATEGORY_DATASET.id
    )

    val DEFAULT_DISPOSAL_TYPE = generateDisposalType(
        code = "100",
        description = "Community Order",
        ftcLimit = 0
    )

    val UPW_DAY_MONDAY = generateUpwDay(
        weekDay = "MONDAY"
    )

    val ETE_PROJECT_TYPE = generateReferenceData(
        code = "ETE",
        description = "ETE",
        datasetId = DatasetGenerator.UPW_PROJECT_CATEGORY_DATASET.id
    )

    val UPW_ADJUSTMENT_REASON_OTHER = generateReferenceData(
        code = "OT",
        description = "Other",
        datasetId = DatasetGenerator.UPW_ADJUSTMENT_REASON.id
    )

    val UPW_STATUS_WORKING = generateReferenceData(
        code = "WK",
        description = "Working",
        datasetId = DatasetGenerator.UPW_STATUS.id
    )

    val UPW_STATUS_HOURS_COMPLETED = generateReferenceData(
        code = "HC",
        description = "Hours Completed",
        datasetId = DatasetGenerator.UPW_STATUS.id
    )

    val UPW_STATUS_UNALLOCATED = generateReferenceData(
        code = "UN",
        description = "Unallocated",
        datasetId = DatasetGenerator.UPW_STATUS.id
    )

    fun generateReferenceData(
        id: Long = IdGenerator.getAndIncrement(),
        code: String,
        description: String,
        datasetId: Long,
        selectable: Boolean = true
    ) = ReferenceData(id, code, description, datasetId, selectable)

    fun generateEnforcementAction(
        id: Long = IdGenerator.getAndIncrement(),
        code: String,
        description: String,
        responseByPeriod: Long,
        outstandingContactAction: Boolean,
        contactType: ContactType
    ) = EnforcementAction(id, code, description, responseByPeriod, outstandingContactAction, contactType)

    fun generateContactType(
        code: String,
        id: Long = IdGenerator.getAndIncrement(),
        nationalStandards: Boolean = true
    ) = ContactType(
        code,
        id,
        nationalStandards = nationalStandards
    )

    fun generateContactOutcome(
        code: String,
        description: String,
        attended: Boolean?,
        complied: Boolean?,
        enforceable: Boolean?,
        id: Long = IdGenerator.getAndIncrement(),
    ) = ContactOutcome(code, description, attended, complied, enforceable, id)

    fun generateRequirementMainCategory(
        id: Long = IdGenerator.getAndIncrement(),
        code: String,
        description: String,
    ) = RequirementMainCategory(id, code, description)

    fun generateRequirementSubCategory(
        id: Long = IdGenerator.getAndIncrement(),
        codeValue: String,
        codeDescription: String,
        datasetId: Long,
        selectable: Boolean = true,
    ) = RequirementSubCategory(id, codeValue, codeDescription, datasetId, selectable)

    fun generateDisposalType(
        id: Long = IdGenerator.getAndIncrement(),
        code: String,
        description: String,
        ftcLimit: Long? = 3,
    ) = DisposalType(id, code, description, ftcLimit)

    fun generateUpwDay(
        id: Long = IdGenerator.getAndIncrement(),
        weekDay: String
    ) = UnpaidWorkDay(id, weekDay)
}

object DatasetGenerator {
    val STAFF_GRADE_DATASET = generateDataset(code = "STAFF GRADE")
    val UPW_PROJECT_TYPE_DATASET = generateDataset(code = Dataset.UPW_PROJECT_TYPE)
    val UPW_WORK_QUALITY_DATASET = generateDataset(code = Dataset.UPW_WORK_QUALITY)
    val UPW_BEHAVIOUR_DATASET = generateDataset(code = Dataset.UPW_BEHAVIOUR)
    val NON_WORKING_DAYS_DATASET = generateDataset(code = Dataset.NON_WORKING_DAYS)
    val UPW_FREQUENCY_DATASET = generateDataset(code = Dataset.UPW_FREQUENCY)
    val UPW_PROJECT_CATEGORY_DATASET = generateDataset(code = Dataset.UPW_PROJECT_CATEGORY)
    val UPW_STATUS = generateDataset(code = Dataset.UPW_STATUS)
    val UPW_ADJUSTMENT_REASON = generateDataset(code = Dataset.UPW_ADJUSTMENT_REASON)
    fun generateDataset(
        id: Long = IdGenerator.getAndIncrement(),
        code: String
    ) = Dataset(id, code)
}