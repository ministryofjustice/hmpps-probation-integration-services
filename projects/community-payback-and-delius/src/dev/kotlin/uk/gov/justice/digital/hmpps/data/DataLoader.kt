package uk.gov.justice.digital.hmpps.data

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.appointments.audit.BusinessInteractionCode
import uk.gov.justice.digital.hmpps.audit.BusinessInteraction
import uk.gov.justice.digital.hmpps.data.generator.*
import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.data.loader.BaseDataLoader
import uk.gov.justice.digital.hmpps.data.manager.DataManager
import uk.gov.justice.digital.hmpps.entity.contact.ContactTypeOutcome
import java.sql.Date
import java.time.ZonedDateTime

@Component
class DataLoader(dataManager: DataManager, private val jdbcTemplate: JdbcTemplate) : BaseDataLoader(dataManager) {
    override fun systemUser() = UserGenerator.AUDIT_USER

    override fun setupData() {
        loadProviders()
        loadPdus()
        loadLaus()
        loadTeams()
        loadStaff()
        loadUsers()
        loadProbationAreaUsers()
        loadPeople()
        loadPersonalCircumstances()
        loadDisabilities()
        loadReferenceData()
        loadOffenderManagers()
        loadUnpaidWorkData()
        loadLimitedAccessData()
        loadLinkedListData()
        loadRegistrations()
    }

    fun loadUsers() {
        save(UserGenerator.DEFAULT_USER)
    }

    fun loadPeople() {
        save(PersonGenerator.DEFAULT_PERSON)
        save(PersonGenerator.SECOND_PERSON)
        save(PersonGenerator.EXCLUDED_PERSON)
        save(PersonGenerator.RESTRICTED_PERSON)
        save(PersonGenerator.PERSON_2)
        save(PersonGenerator.ADJUSTMENT_PERSON)
    }

    fun loadPersonalCircumstances() {
        save(PersonalCircumstancesGenerator.TYPE)
        save(PersonalCircumstancesGenerator.SUBTYPE)
        save(PersonalCircumstancesGenerator.TYPE2)
        save(PersonalCircumstancesGenerator.TYPE3)
        save(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE1)
        save(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE2)
        save(PersonalCircumstancesGenerator.PERSONALCIRCUMSTANCE3)
    }

    fun loadDisabilities() {
        save(DisabilityGenerator.DATASET)
        save(DisabilityGenerator.TYPE)
        save(DisabilityGenerator.CONDITION)
        save(DisabilityGenerator.DIAGNOSED)
        save(DisabilityGenerator.COMPLETE)
        save(DisabilityGenerator.OPTIONAL_FIELDS_MISSING)
        save(DisabilityGenerator.TYPE_MISSING)
        save(DisabilityGenerator.DELETED)
        save(DisabilityGenerator.OTHER_PERSON)
    }

    fun loadProviders() {
        save(ProviderGenerator.DEFAULT_PROVIDER)
        save(ProviderGenerator.SECOND_PROVIDER)
        save(ProviderGenerator.UNSELECTABLE_PROVIDER)
    }

    fun loadProbationAreaUsers() {
        save(ProbationAreaUserGenerator.DEFAULT_PROBATION_AREA_USER)
        save(ProbationAreaUserGenerator.SECOND_DEFAULT_PROBATION_AREA_USER)
        save(ProbationAreaUserGenerator.DEFAULT_USER_UNSELECTABLE_PROBATION_AREA)
    }

    fun loadPdus() {
        save(PduGenerator.DEFAULT_PROVIDER_PDU)
        save(PduGenerator.SECOND_PROVIDER_PDU)
    }

    fun loadLaus() {
        save(LauGenerator.DEFAULT_PROVIDER_LOCAL_ADMIN_UNIT)
        save(LauGenerator.SECOND_PROVIDER_LOCAL_ADMIN_UNIT)
    }

    fun loadTeams() {
        save(TeamGenerator.DEFAULT_UPW_TEAM)
        save(TeamGenerator.SECOND_UPW_TEAM)
        save(TeamGenerator.NON_UPW_TEAM)
        save(TeamGenerator.END_DATED_TEAM)
        save(TeamGenerator.OTHER_PROVIDER_TEAM)
        save(TeamGenerator.DEFAULT_TEAM_PICKUP_LOCATION)
    }

    fun loadStaff() {
        save(StaffGenerator.DEFAULT_STAFF)
        save(StaffGenerator.SECOND_STAFF)
        save(StaffGenerator.OTHER_PROVIDER_STAFF)
        save(StaffGenerator.UNALLOCATED_STAFF)
    }

    fun loadOffenderManagers() {
        save(OffenderManagerGenerator.MANAGER_STAFF)
        val managers = listOf(
            OffenderManagerGenerator.PERSON_2_OFFENDER_MANAGER,
            OffenderManagerGenerator.INACTIVE_PERSON_2_MANAGER,
            OffenderManagerGenerator.DELETED_PERSON_2_MANAGER,
            PersonGenerator.DEFAULT_PERSON_MANAGER,
        ) + listOf(
            PersonGenerator.SECOND_PERSON,
            PersonGenerator.EXCLUDED_PERSON,
            PersonGenerator.RESTRICTED_PERSON,
            PersonGenerator.ADJUSTMENT_PERSON,
        ).map { person ->
            PersonGenerator.generatePersonManager(
                personId = person.id,
                staff = StaffGenerator.DEFAULT_STAFF,
                team = TeamGenerator.DEFAULT_UPW_TEAM,
            )
        }
        managers.forEach { manager ->
            jdbcTemplate.update(
                """
                insert into offender_manager
                    (offender_manager_id, offender_id, allocation_staff_id, team_id,
                     trust_provider_flag, staff_employee_id, active_flag, soft_deleted, end_date)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                manager.id,
                manager.personId,
                manager.staff.id,
                manager.team.id,
                if (manager.trustProviderFlag) 1 else 0,
                manager.staffEmployeeId,
                if (manager.active) 1 else 0,
                if (manager.softDeleted) 1 else 0,
                manager.endDate?.let(Date::valueOf),
            )
        }
    }

    fun loadReferenceData() {
        save(BusinessInteraction(id(), BusinessInteractionCode.ADD_CONTACT.code, ZonedDateTime.now()))
        save(BusinessInteraction(id(), BusinessInteractionCode.UPDATE_CONTACT.code, ZonedDateTime.now()))
        save(DatasetGenerator.UPW_PROJECT_TYPE_DATASET)
        save(DatasetGenerator.UPW_WORK_QUALITY_DATASET)
        save(DatasetGenerator.UPW_BEHAVIOUR_DATASET)
        save(DatasetGenerator.NON_WORKING_DAYS_DATASET)
        save(DatasetGenerator.UPW_FREQUENCY_DATASET)
        save(DatasetGenerator.UPW_PROJECT_CATEGORY_DATASET)
        save(DatasetGenerator.UPW_STATUS)
        save(DatasetGenerator.UPW_ADJUSTMENT_REASON)
        save(DatasetGenerator.STAFF_GRADE_DATASET)
        save(ReferenceDataGenerator.STAFF_GRADE)
        save(ReferenceDataGenerator.GROUP_PLACEMENT_PROJECT_TYPE)
        save(ReferenceDataGenerator.INDIVIDUAL_PLACEMENT_PROJECT_TYPE)
        save(ReferenceDataGenerator.ETE_PROJECT_TYPE)
        save(ReferenceDataGenerator.INACTIVE_PROJECT_TYPE)
        save(ReferenceDataGenerator.UPW_APPOINTMENT_TYPE)
        save(ReferenceDataGenerator.REVIEW_ENFORCEMENT_STATUS_TYPE)
        save(ReferenceDataGenerator.ROM_ENFORCEMENT_ACTION)
        save(ReferenceDataGenerator.ATTENDED_COMPLIED_CONTACT_OUTCOME)
        save(ReferenceDataGenerator.FAILED_TO_ATTEND_CONTACT_OUTCOME)
        save(
            ContactTypeOutcome(
                ReferenceDataGenerator.UPW_APPOINTMENT_TYPE,
                ReferenceDataGenerator.ATTENDED_COMPLIED_CONTACT_OUTCOME
            )
        )
        saveAll(ReferenceDataGenerator.WORK_QUALITY.values)
        saveAll(ReferenceDataGenerator.BEHAVIOUR.values)
        save(ReferenceDataGenerator.UPW_RQMNT_MAIN_CATEGORY)
        save(ReferenceDataGenerator.DEFAULT_DISPOSAL_TYPE)
        save(ReferenceDataGenerator.NON_WORKING_DAY_CHRISTMAS)
        save(ReferenceDataGenerator.NON_WORKING_DAY_NEW_YEAR)
        save(ReferenceDataGenerator.UPW_DAY_MONDAY)
        save(ReferenceDataGenerator.UPW_FREQUENCY_WEEKLY)
        save(ReferenceDataGenerator.UPW_STATUS_WORKING)
        save(ReferenceDataGenerator.UPW_STATUS_HOURS_COMPLETED)
        save(ReferenceDataGenerator.UPW_STATUS_UNALLOCATED)
        save(ReferenceDataGenerator.UPW_ADJUSTMENT_REASON_OTHER)
        save(RegistrationGenerator.VULNERABLE_REGISTRATION_TYPE)
        save(RegistrationGenerator.SELF_HARM_REGISTRATION_TYPE)
    }

    fun loadUnpaidWorkData() {
        save(UPWGenerator.DEFAULT_ADDRESS)
        save(UPWGenerator.DEFAULT_OFFICE_LOCATION)
        save(UPWGenerator.SECOND_PROVIDER_OFFICE_LOCATION)
        save(UPWGenerator.EXPIRED_OFFICE_LOCATION)
        save(TeamGenerator.DEFAULT_TEAM_PICKUP_LOCATION)
        save(TeamGenerator.EXPIRED_TEAM_PICKUP_LOCATION)
        save(UPWGenerator.UPW_PROJECT_1)
        save(UPWGenerator.UPW_PROJECT_2)
        save(UPWGenerator.UPW_PROJECT_3)
        save(UPWGenerator.COMPLETED_UPW_PROJECT)
        save(UPWGenerator.UPW_PROJECT_AVAILABILITY_1)
        save(UPWGenerator.UPW_PROJECT_AVAILABILITY_2)
        save(UPWGenerator.DEFAULT_COURT)
        save(UPWGenerator.DEFAULT_OFFENCE)
        save(UPWGenerator.EVENT_1)
        save(UPWGenerator.EVENT_2)
        save(UPWGenerator.EVENT_3)
        save(UPWGenerator.EVENT_4)
        save(UPWGenerator.EVENT_5)
        save(UPWGenerator.EVENT_6)
        save(UPWGenerator.EVENT_7)
        save(UPWGenerator.EVENT_ADJUSTMENT)
        save(UPWGenerator.EVENT_1_MAIN_OFFENCE)
        save(UPWGenerator.EVENT_2_MAIN_OFFENCE)
        save(UPWGenerator.EVENT_3_MAIN_OFFENCE)
        save(UPWGenerator.EVENT_4_MAIN_OFFENCE)
        save(UPWGenerator.EVENT_5_MAIN_OFFENCE)
        save(UPWGenerator.EVENT_6_MAIN_OFFENCE)
        save(UPWGenerator.EVENT_7_MAIN_OFFENCE)
        save(UPWGenerator.DISPOSAL_1)
        save(UPWGenerator.DISPOSAL_2)
        save(UPWGenerator.DISPOSAL_3)
        save(UPWGenerator.DISPOSAL_4)
        save(UPWGenerator.DISPOSAL_5)
        save(UPWGenerator.DISPOSAL_6)
        save(UPWGenerator.DISPOSAL_7)
        save(UPWGenerator.DISPOSAL_ADJUSTMENT)
        save(UPWGenerator.UPW_DETAILS_1)
        save(UPWGenerator.UPW_DETAILS_2)
        save(UPWGenerator.UPW_DETAILS_3)
        save(UPWGenerator.UPW_DETAILS_4)
        save(UPWGenerator.UPW_DETAILS_5)
        save(UPWGenerator.UPW_DETAILS_6)
        save(UPWGenerator.UPW_DETAILS_7)
        save(UPWGenerator.UPW_DETAILS_8)
        save(UPWGenerator.UPW_DETAILS_ADJUSTMENT)
        save(UPWGenerator.DEFAULT_UPW_ALLOCATION)
        save(UPWGenerator.DEFAULT_CONTACT)
        save(UPWGenerator.DEFAULT_ENFORCEMENT)
        save(UPWGenerator.CONTACT_NO_ENFORCEMENT)
        save(UPWGenerator.CONTACT_NO_ENFORCEMENT_ADJUSTMENT)
        save(UPWGenerator.DEFAULT_UPW_APPOINTMENT)
        save(UPWGenerator.UPW_APPOINTMENT_WITHOUT_PICKUP)
        save(UPWGenerator.UPW_APPOINTMENT_NO_ENFORCEMENT)
        saveAll(UPWGenerator.UPW_APPOINTMENT_TO_UPDATE)
        save(UPWGenerator.OVERDUE_APPOINTMENT)
        save(UPWGenerator.DEFAULT_RQMNT)
        save(UPWGenerator.SECOND_RQMNT)
        save(UPWGenerator.THIRD_RQMNT)
        save(UPWGenerator.FOURTH_RQMNT)
        save(UPWGenerator.SIXTH_RQMNT)
        save(UPWGenerator.SEVENTH_RQMNT)
        save(UPWGenerator.ADJUSTMENT_RQMNT)
        save(UPWGenerator.LAO_EXCLUDED_UPW_APPOINTMENT)
        save(UPWGenerator.LAO_RESTRICTED_UPW_APPOINTMENT)
        save(UPWGenerator.DEFAULT_UPW_DETAILS_ADJUSTMENT_NEGATIVE)
        save(UPWGenerator.DEFAULT_UPW_DETAILS_ADJUSTMENT_POSITIVE)
        save(UPWGenerator.GET_ADJUSTMENT_NEGATIVE)
        save(UPWGenerator.ADJUSTMENT_NEGATIVE_FOR_ADJUSTMENT_PERSON)
    }

    fun loadLimitedAccessData() {
        save(LimitedAccessGenerator.FULL_ACCESS_USER)
        save(LimitedAccessGenerator.LIMITED_ACCESS_USER)
        save(LimitedAccessGenerator.EXCLUDED_CASE)
        save(LimitedAccessGenerator.RESTRICTED_CASE)
        save(
            LimitedAccessGenerator.generateExclusion(
                LimitedAccessGenerator.EXCLUDED_CASE
            )
        )
        save(
            LimitedAccessGenerator.generateRestriction(
                LimitedAccessGenerator.RESTRICTED_CASE
            )
        )
    }

    fun loadLinkedListData() {
        save(LinkedListGenerator.ELEARNING_ETE_LINKED_LIST)
        save(LinkedListGenerator.TRAINING_ETE_LINKED_LIST)
    }

    fun loadRegistrations() {
        save(RegistrationGenerator.DEFAULT_PERSON_VULNERABLE_REGISTRATION)
        save(RegistrationGenerator.DEFAULT_PERSON_SELF_HARM_REGISTRATION)
    }
}
