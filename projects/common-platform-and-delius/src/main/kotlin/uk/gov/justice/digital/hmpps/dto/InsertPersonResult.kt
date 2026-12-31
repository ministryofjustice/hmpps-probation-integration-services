package uk.gov.justice.digital.hmpps.dto

import uk.gov.justice.digital.hmpps.integrations.delius.entity.Equality
import uk.gov.justice.digital.hmpps.integrations.delius.entity.Person
import uk.gov.justice.digital.hmpps.integrations.delius.entity.PersonAddress
import uk.gov.justice.digital.hmpps.integrations.delius.entity.PersonManager

data class InsertPersonResult(
    val person: Person,
    val personManager: PersonManager,
    val equality: Equality,
    var address: PersonAddress?
)