package uk.gov.justice.digital.hmpps.data.generator

import uk.gov.justice.digital.hmpps.data.generator.IdGenerator.id
import uk.gov.justice.digital.hmpps.entity.shared.Person.Person

object PersonGenerator {
    val PERSON_1 = Person(id(), "X000001", "Test", "Test", "Test", "Test")
    val PERSON_2 = Person(id(), "X000002", "Test", null, null, "Test")
    val OVERVIEW = Person(id(), "X000003", "Overview", null, null, "Example")
    val EMPTY_OVERVIEW = Person(id(), "X000004", "Empty", null, null, "Example")
    val CURRENT_ORDER_ONLY = Person(id(), "X000005", "Current", null, null, "Example")
}
