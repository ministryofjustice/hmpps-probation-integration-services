package uk.gov.justice.digital.hmpps.data

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.data.generator.HomepageGenerator
import uk.gov.justice.digital.hmpps.data.generator.OverviewGenerator
import uk.gov.justice.digital.hmpps.data.generator.PersonGenerator
import uk.gov.justice.digital.hmpps.data.generator.SharedGenerator
import uk.gov.justice.digital.hmpps.data.generator.UserGenerator
import uk.gov.justice.digital.hmpps.data.loader.BaseDataLoader
import uk.gov.justice.digital.hmpps.data.manager.DataManager

@Component
class DataLoader(dataManager: DataManager) : BaseDataLoader(dataManager) {
    override fun systemUser() = UserGenerator.AUDIT_USER

    override fun setupData() {
        saveAll(
            HomepageGenerator.Users.STAFF,
            HomepageGenerator.Users.USER,
            HomepageGenerator.Users.USER_WITHOUT_STAFF,
            HomepageGenerator.UserPerson.PERSON_1,
            HomepageGenerator.UserPerson.PERSON_2,
            HomepageGenerator.Caseload.CASELOAD_FOR_PERSON_1,
            HomepageGenerator.Caseload.CASELOAD_FOR_PERSON_2,
            HomepageGenerator.UserOfficeLocation.DEFAULT,
            HomepageGenerator.UserProvider.DEFAULT,
            HomepageGenerator.Teams.DEFAULT,
            SharedGenerator.Category.RAR,
            SharedGenerator.Category.UPW,
            SharedGenerator.Contact.Outcome.COMPLIED,
            OverviewGenerator.EVENT,
            OverviewGenerator.DISPOSAL_TYPE,
            OverviewGenerator.DISPOSAL,
            HomepageGenerator.Requirement.EVENT,
            HomepageGenerator.Requirement.DISPOSAL_TYPE,
            HomepageGenerator.Requirement.DISPOSAL,
            HomepageGenerator.Requirement.RAR,
            HomepageGenerator.Requirement.UNPAID_WORK,
            HomepageGenerator.Contact.Type.PLANNED_OFFICE_VISIT,
            HomepageGenerator.Contact.Type.DRUG_TEST_APPOINTMENT,
            HomepageGenerator.Contact.Type.EMAIL_TEXT_FROM_POP,
            HomepageGenerator.Contact.Outcome.NOT_COMPLIED,
            HomepageGenerator.Contact.UPCOMING_1,
            HomepageGenerator.Contact.UPCOMING_2,
            *HomepageGenerator.Contact.REQUIRING_OUTCOME.toTypedArray(),
            *HomepageGenerator.Contact.WITH_OUTCOME.toTypedArray(),
            PersonGenerator.OVERVIEW,
            PersonGenerator.EMPTY_OVERVIEW,
            PersonGenerator.CURRENT_ORDER_ONLY,
            OverviewGenerator.PREVIOUS_EVENT,
            OverviewGenerator.ENDED_DISPOSAL_EVENT,
            OverviewGenerator.CURRENT_ONLY_EVENT,
            OverviewGenerator.UNSENTENCED_EVENT,
            OverviewGenerator.DELETED_EVENT,
            OverviewGenerator.PREVIOUS_DISPOSAL,
            OverviewGenerator.ENDED_DISPOSAL,
            OverviewGenerator.CURRENT_ONLY_DISPOSAL,
            OverviewGenerator.MAIN_TYPE,
            OverviewGenerator.ADDITIONAL_TYPE,
            OverviewGenerator.MAIN_OFFENCE,
            OverviewGenerator.PREVIOUS_MAIN_OFFENCE,
            OverviewGenerator.ADDITIONAL_OFFENCE,
            OverviewGenerator.RAR,
            OverviewGenerator.RAR_WITHOUT_CONTACTS,
            OverviewGenerator.DELETED_RAR,
            OverviewGenerator.PREVIOUS_UNPAID_WORK,
            OverviewGenerator.UNPAID_WORK,
            OverviewGenerator.BREACH_TYPE,
            OverviewGenerator.OTHER_NSI_TYPE,
            OverviewGenerator.ACTIVE_BREACH,
            OverviewGenerator.INACTIVE_BREACH,
            OverviewGenerator.ACTIVE_PREVIOUS_BREACH,
            OverviewGenerator.ANOTHER_PREVIOUS_BREACH,
            OverviewGenerator.INACTIVE_CURRENT_BREACH,
            OverviewGenerator.DELETED_PREVIOUS_BREACH,
            OverviewGenerator.OTHER_PREVIOUS_NSI,
            OverviewGenerator.CURRENT_ONLY_BREACH,
            OverviewGenerator.OTHER_NSI,
            OverviewGenerator.ATTENDANCE_TYPE,
            OverviewGenerator.OTHER_CONTACT_TYPE,
            OverviewGenerator.ABSENCE_OUTCOME,
            OverviewGenerator.RESCHEDULED_OUTCOME,
            OverviewGenerator.UPCOMING,
            OverviewGenerator.LATER_UPCOMING,
            OverviewGenerator.NOT_ATTENDANCE,
            OverviewGenerator.ALREADY_OUTCOMED,
            OverviewGenerator.DELETED_CONTACT,
            OverviewGenerator.PREVIOUS_WITHOUT_OUTCOME,
            OverviewGenerator.PREVIOUS_COMPLIED,
            OverviewGenerator.PREVIOUS_ABSENCE,
            OverviewGenerator.PREVIOUS_RESCHEDULED,
            OverviewGenerator.MAPPA_TYPE,
            OverviewGenerator.OTHER_REGISTER_TYPE,
            OverviewGenerator.MAPPA_ONE,
            OverviewGenerator.MAPPA_TWO,
            OverviewGenerator.OLDER_MAPPA,
            OverviewGenerator.CURRENT_MAPPA,
            OverviewGenerator.OTHER_REGISTRATION,
        )
    }
}
