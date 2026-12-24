package uk.gov.justice.digital.hmpps.service

import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.audit.BusinessInteractionCode.*
import uk.gov.justice.digital.hmpps.audit.service.AuditableService
import uk.gov.justice.digital.hmpps.audit.service.AuditedInteractionService
import uk.gov.justice.digital.hmpps.client.PersonClient
import uk.gov.justice.digital.hmpps.client.model.*
import uk.gov.justice.digital.hmpps.exception.NotFoundException
import uk.gov.justice.digital.hmpps.exception.NotFoundException.Companion.orNotFoundBy
import uk.gov.justice.digital.hmpps.integration.delius.entity.AddressRepository
import uk.gov.justice.digital.hmpps.integration.delius.entity.PersonAddress
import uk.gov.justice.digital.hmpps.integration.delius.entity.PersonRepository
import uk.gov.justice.digital.hmpps.integration.delius.repository.ReferenceDataRepository
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService
import java.util.*

@Service
@Transactional
class AddressService(
    auditedInteractionService: AuditedInteractionService,
    private val telemetryService: TelemetryService,
    private val personClient: PersonClient,
    private val personRepository: PersonRepository,
    private val addressRepository: AddressRepository,
    private val referenceDataRepository: ReferenceDataRepository,
) : AuditableService(auditedInteractionService) {
    fun getAddress(id: Long) = addressRepository.findByIdOrNull(id)?.asAddress().orNotFoundBy("id", id)

    fun getAddress(id: UUID) = addressRepository.findByExternalReference(id.toUrn())?.asAddress().orNotFoundBy("id", id)

    fun createAddress(crn: String, cprId: UUID) = audit(INSERT_ADDRESS) {
        val personId = personRepository.findIdByCrn(crn) ?: throw NotFoundException("Person", "crn", crn)
        addressRepository.findByExternalReference(cprId.toUrn())
            ?.trackEvent("AddressAlreadyExists", "crn" to crn)?.also { return@audit null }
            ?: addressRepository.save(personClient.getAddress(crn, cprId.toString()).toEntity(personId))
                .trackEvent("AddressCreated", "crn" to crn)
    }

    fun updateAddress(crn: String, cprId: UUID) = audit(UPDATE_ADDRESS) {
        val personId = personRepository.findIdByCrn(crn) ?: throw NotFoundException("Person", "crn", crn)
        val existing = addressRepository.findByExternalReference(cprId.toUrn()).orNotFoundBy("id", cprId)
        addressRepository.save(personClient.getAddress(crn, cprId.toString()).toEntity(personId, existing))
            .trackEvent("AddressUpdated", "crn" to crn)
    }

    fun deleteAddress(crn: String, cprId: UUID) = audit(DELETE_ADDRESS) {
        addressRepository.findByExternalReference(cprId.toUrn())
            ?.also { addressRepository.delete(it) }
            ?.trackEvent("AddressDeleted", "crn" to crn)
            ?: run {
                telemetryService.trackEvent("AddressNotFound", mapOf("crn" to crn, "cprAddressId" to cprId.toString()))
                null
            }
    }

    fun linkAddress(crn: String, deliusId: Long) {
        val existing = addressRepository.findByIdOrNull(deliusId).orNotFoundBy("id", deliusId)
        if (existing.externalReference == null) {
            val (cprAddressId) = personClient.createAddress(crn, existing.toRequest())
            existing.externalReference = UUID.fromString(cprAddressId).toUrn()
            existing.trackEvent("AddressLinkedToCorePerson", "crn" to crn)
        } else existing.trackEvent("AddressAlreadyLinkedToCorePerson", "crn" to crn)
    }

    private fun CanonicalAddress.toEntity(personId: Long, existing: PersonAddress? = null) =
        existing?.also { existing ->
            existing.addressNumber = buildingNumber
            existing.buildingName = listOfNotNull(subBuildingName, buildingName).joinToString(" ").truncate()
            existing.streetName = thoroughfareName?.truncate()
            existing.townCity = postTown
            existing.county = county
            existing.district = dependentLocality?.truncate()
            existing.postcode = postcode
            existing.uprn = uprn?.toLongOrNull()
            existing.noFixedAbode = noFixedAbode ?: false
            existing.notes = listOfNotNull(existing.notes, comment).takeIf { it.isNotEmpty() }?.joinToString("\n\n")
            existing.startDate = requireNotNull(startDateTime) { "Address provided without required start date" }
            existing.endDate = endDateTime
            existing.status = status.toEntity()
            existing.type = usages.toEntity()
            existing.typeVerified = typeVerified
            existing.externalReference = UUID.fromString(cprAddressId).toUrn()
        } ?: PersonAddress(
            personId = personId,
            addressNumber = buildingNumber,
            buildingName = listOfNotNull(subBuildingName, buildingName).joinToString(" ").truncate(),
            streetName = thoroughfareName?.truncate(),
            townCity = postTown,
            county = county,
            district = dependentLocality?.truncate(),
            postcode = postcode,
            telephoneNumber = null,
            uprn = uprn?.toLongOrNull(),
            noFixedAbode = noFixedAbode ?: false,
            notes = comment?.takeIf { it.isNotEmpty() },
            startDate = requireNotNull(startDateTime) { "Address provided without required start date" },
            endDate = endDateTime,
            status = status.toEntity(),
            type = usages.toEntity(),
            typeVerified = typeVerified,
            externalReference = UUID.fromString(cprAddressId).toUrn()
        )

    private fun CanonicalAddressStatus.toEntity() =
        requireNotNull(code?.let { referenceDataRepository.getAddressStatus(it) }) { "Address status is required" }

    private fun List<CanonicalAddressUsage>.toEntity() =
        filter { it.isActive }.apply { require(size <= 1) { "Cannot handle multiple address types" } }
            .singleOrNull()?.usageCode?.code?.let { referenceDataRepository.getAddressType(it) }

    fun PersonAddress.toRequest() = ProbationCreateAddress(
        deliusAddressId = id,
        noFixedAbode = noFixedAbode,
        startDate = startDate,
        endDate = endDate,
        postcode = postcode,
        uprn = uprn?.toString(),
        subBuildingName = null,
        buildingName = buildingName,
        buildingNumber = addressNumber,
        thoroughfareName = streetName,
        dependentLocality = district,
        postTown = townCity,
        county = county,
        comment = notes,
        statusCode = status.code,
        typeVerified = typeVerified,
        usage = type?.code?.let { typeCode ->
            ProbationCreateAddressUsage(
                usageCode = typeCode,
                isActive = true
            )
        },
        contacts = emptyList()
    )

    private fun String.truncate(maxLength: Int = 80) =
        if (length > maxLength) "${take(maxLength - 1)}…" else this

    private fun PersonAddress.trackEvent(name: String, vararg properties: Pair<String, String>) = also {
        telemetryService.trackEvent(
            name, properties.toMap() + mapOf(
                "deliusAddressId" to id.toString(),
                "cprAddressId" to externalReference?.removePrefix(URN_NAMESPACE),
                "addressStatus" to status.code,
                "addressType" to type?.code,
                "startDate" to startDate.toString(),
                "endDate" to endDate?.toString(),
            )
        )
    }

    private fun UUID.toUrn() = "$URN_NAMESPACE$this"

    companion object {
        const val URN_NAMESPACE = "urn:uk:gov:hmpps:person:address:"
    }
}
