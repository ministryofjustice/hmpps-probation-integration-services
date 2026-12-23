package uk.gov.justice.digital.hmpps.data

import org.springframework.stereotype.Component
import uk.gov.justice.digital.hmpps.data.generator.UserGenerator
import uk.gov.justice.digital.hmpps.data.loader.BaseDataLoader
import uk.gov.justice.digital.hmpps.data.manager.DataManager

@Component
class DataLoader(dataManager: DataManager) : BaseDataLoader(dataManager) {
    override fun systemUser() = UserGenerator.AUDIT_USER

    override fun setupData() {
        saveAll(
            TestData.TeamData.PROVIDER,
            TestData.TeamData.PROBATION_DELIVERY_UNIT,
            TestData.TeamData.LOCAL_ADMIN_UNIT,
            *TestData.TeamData.TEAMS.toTypedArray(),
            TestData.UserData.STAFF_WITH_TEAMS,
            TestData.UserData.STAFF_WITHOUT_TEAMS,
            TestData.UserData.USER,
            TestData.UserData.USER_WITHOUT_TEAMS,
        )
    }
}
