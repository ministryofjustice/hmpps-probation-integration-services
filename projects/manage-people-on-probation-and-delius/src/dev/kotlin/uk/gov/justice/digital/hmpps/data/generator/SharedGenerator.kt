package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.shared.contact.ContactOutcome
import uk.gov.justice.digital.hmpps.entity.shared.requirement.RequirementMainCategory

object SharedGenerator {
    object Category {
        val RAR = RequirementMainCategory(id(), "F", "Rehabilitation activity")
        val UPW = RequirementMainCategory(id(), "W", "Unpaid work")
    }

    object Contact {
        object Outcome {
            val COMPLIED = ContactOutcome(
                id = id(),
                code = "ATTC",
                attendance = true,
                compliantAcceptable = true,
            )
        }
    }
}