package uk.gov.justice.digital.hmpps.api.resource

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.service.AddressService
import java.util.*

@RestController
@PreAuthorize("hasRole('PROBATION_API__CORE_PERSON__CASE_DETAIL')")
class AddressResource(private val addressService: AddressService) {
    @GetMapping(value = ["/address/{id:[0-9]+}"])
    @Deprecated("Pass the Core Person Address ID instead of the Delius ID", ReplaceWith("getAddress(cprAddressId)"))
    fun getAddress(@PathVariable id: Long) = addressService.getAddress(id)

    @GetMapping(value = ["/address/{uuid:[0-9a-fA-F-]{36}}"])
    fun getAddress(@PathVariable uuid: UUID) = addressService.getAddress(uuid)
}
