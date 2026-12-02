package uk.gov.justice.digital.hmpps.data.generator

object PersonManagerGenerator {
    val INACTIVE_PERSON_2_MANAGER = PersonGenerator.generatePersonManager(
        person = PersonGenerator.PERSON_2,
        staff = StaffGenerator.DEFAULT_STAFF,
        team = TeamGenerator.DEFAULT_UPW_TEAM,
        active = false,
    )

    val DELETED_PERSON_2_MANAGER = PersonGenerator.generatePersonManager(
        person = PersonGenerator.PERSON_2,
        staff = StaffGenerator.DEFAULT_STAFF,
        team = TeamGenerator.DEFAULT_UPW_TEAM,
        softDeleted = true,
    )
}
