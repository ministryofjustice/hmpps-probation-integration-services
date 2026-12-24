package uk.gov.justice.digital.hmpps.client

import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.service.annotation.GetExchange
import org.springframework.web.service.annotation.PostExchange
import uk.gov.justice.digital.hmpps.client.model.CanonicalAddress
import uk.gov.justice.digital.hmpps.client.model.ProbationCreateAddress
import uk.gov.justice.digital.hmpps.client.model.ProbationCreateAddressResponse

interface PersonClient {
    @GetExchange("/person/probation/{crn}/address/{id}")
    fun getAddress(@PathVariable crn: String, @PathVariable id: String): CanonicalAddress

    @PostExchange("/person/probation/{crn}/delius-address")
    fun createAddress(
        @PathVariable crn: String,
        @RequestBody address: ProbationCreateAddress
    ): ProbationCreateAddressResponse
}
