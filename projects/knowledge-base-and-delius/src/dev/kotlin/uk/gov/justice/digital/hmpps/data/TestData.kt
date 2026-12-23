package uk.gov.justice.digital.hmpps.data

import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.staff.*

object TestData {
    object TeamData {
        val PROVIDER = Provider(id(), "N01", "Example Provider")
        val PROBATION_DELIVERY_UNIT = ProbationDeliveryUnit(id(), "N01PDU", "Example PDU", PROVIDER)
        val LOCAL_ADMIN_UNIT = LocalAdminUnit(id(), "N01LAU", "Example LAU", PROBATION_DELIVERY_UNIT)
        val TEAMS = listOf(
            Team(id(), "N01T02", "Example Team Two", LOCAL_ADMIN_UNIT),
            Team(id(), "N01T01", "Example Team One", LOCAL_ADMIN_UNIT),
        )
    }

    object UserData {
        val STAFF_WITH_TEAMS = Staff(id(), "N01S001", TeamData.TEAMS)
        val USER = User(id(), "EXAMPLE_USER", STAFF_WITH_TEAMS)
        val STAFF_WITHOUT_TEAMS = Staff(id(), "N01S002")
        val USER_WITHOUT_TEAMS = User(id(), "NO_TEAMS", STAFF_WITHOUT_TEAMS)
    }
}
