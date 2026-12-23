package uk.gov.justice.digital.hmpps.messaging

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers
import org.hamcrest.Matchers.*
import org.hamcrest.core.IsEqual.equalTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.*
import uk.gov.justice.digital.hmpps.audit.service.AuditedInteractionService
import uk.gov.justice.digital.hmpps.data.generator.*
import uk.gov.justice.digital.hmpps.integrations.client.OsClient
import uk.gov.justice.digital.hmpps.integrations.delius.entity.*
import uk.gov.justice.digital.hmpps.integrations.delius.person.entity.PersonAddress
import uk.gov.justice.digital.hmpps.integrations.delius.person.entity.PersonAddressRepository
import uk.gov.justice.digital.hmpps.service.PersonService
import uk.gov.justice.digital.hmpps.set
import uk.gov.justice.digital.hmpps.telemetry.TelemetryService

@ExtendWith(MockitoExtension::class)
internal class PersonServiceTest {

    @Mock
    lateinit var auditedInteractionService: AuditedInteractionService

    @Mock
    lateinit var personRepository: PersonRepository

    @Mock
    lateinit var courtRepository: CourtRepository

    @Mock
    lateinit var equalityRepository: EqualityRepository

    @Mock
    lateinit var personManagerRepository: PersonManagerRepository

    @Mock
    lateinit var teamRepository: TeamRepository

    @Mock
    lateinit var staffRepository: StaffRepository

    @Mock
    lateinit var referenceDataRepository: ReferenceDataRepository

    @Mock
    lateinit var personAddressRepository: PersonAddressRepository

    @Mock
    lateinit var osClient: OsClient

    @Mock
    lateinit var telemetryService: TelemetryService

    @InjectMocks
    lateinit var personService: PersonService

    @Test
    fun `insert person saves multiple records`() {
        val person = PersonGenerator.DEFAULT

        mockReferenceData()

        whenever(personRepository.save(any<Person>())).thenReturn(person)
        whenever(courtRepository.findByOuCode(any())).thenReturn(CourtGenerator.UNKNOWN_COURT_N07_PROVIDER)
        whenever(personRepository.getNextCrn()).thenReturn(person.crn)
        whenever(personRepository.getSoundex(any())).thenReturn(person.firstNameSoundex)
        whenever(teamRepository.findByCode(any())).thenReturn(TeamGenerator.UNALLOCATED)
        whenever(staffRepository.findByCode(any())).thenReturn(StaffGenerator.UNALLOCATED)
        whenever(personManagerRepository.save(any<PersonManager>())).thenReturn(PersonManagerGenerator.DEFAULT)
        whenever(equalityRepository.save(any<Equality>())).thenReturn(EqualityGenerator.DEFAULT)
        whenever(osClient.searchByFreeText(any(), any(), any())).thenReturn(OsPlacesResponseGenerator.SINGLE_RESULT)
        whenever(personAddressRepository.save(any<PersonAddress>())).thenReturn(PersonAddressGenerator.MAIN_ADDRESS)

        val savedPerson = personService.insertPerson(
            defendant = DefendantGenerator.DEFAULT,
            courtCode = CourtCentreGenerator.DEFAULT.code
        )

        verify(personRepository).save(any())
        verify(personManagerRepository).save(any())
        verify(equalityRepository).save(any())
        verify(personAddressRepository).save(check {
            assertThat(it.notes, containsString("UPRN:"))
        })

        assertThat(savedPerson.person.id, equalTo(person.id))
        assertThat(savedPerson.personManager.person.id, equalTo(person.id))
        assertThat(savedPerson.equality.personId, equalTo(person.id))
        assertThat(savedPerson.address?.person?.id, equalTo(person.id))
    }

    @Test
    fun `insert person with no address lookup result uses fallback address`() {
        val person = PersonGenerator.DEFAULT

        mockReferenceData()

        whenever(personRepository.save(any<Person>())).thenReturn(person)
        whenever(courtRepository.findByOuCode(any())).thenReturn(CourtGenerator.UNKNOWN_COURT_N07_PROVIDER)
        whenever(personRepository.getNextCrn()).thenReturn(person.crn)
        whenever(personRepository.getSoundex(any())).thenReturn(person.firstNameSoundex)
        whenever(teamRepository.findByCode(any())).thenReturn(TeamGenerator.UNALLOCATED)
        whenever(staffRepository.findByCode(any())).thenReturn(StaffGenerator.UNALLOCATED)
        whenever(personManagerRepository.save(any<PersonManager>())).thenReturn(PersonManagerGenerator.DEFAULT)
        whenever(equalityRepository.save(any<Equality>())).thenReturn(EqualityGenerator.DEFAULT)
        whenever(osClient.searchByFreeText(any(), any(), any())).thenReturn(OsPlacesResponseGenerator.NO_RESULTS)
        whenever(personAddressRepository.save(any<PersonAddress>())).thenReturn(PersonAddressGenerator.MAIN_ADDRESS)

        val savedPerson = personService.insertPerson(
            defendant = DefendantGenerator.DEFAULT,
            courtCode = CourtCentreGenerator.DEFAULT.code
        )

        verify(personRepository).save(any())
        verify(personManagerRepository).save(any())
        verify(equalityRepository).save(any())
        verify(personAddressRepository).save(check {
            assertThat(
                it.notes,
                Matchers.equalTo("This address record was initially created using information from HMCTS Common Platform.")
            )
        })

        assertThat(savedPerson.person.id, equalTo(person.id))
        assertThat(savedPerson.personManager.person.id, equalTo(person.id))
        assertThat(savedPerson.equality.personId, equalTo(person.id))
        assertThat(savedPerson.address?.person?.id, equalTo(person.id))
    }

    @ParameterizedTest
    @MethodSource("addressFieldsWith35CharacterLimit")
    fun `insert address does not save when any address field is too large`(field: String) {
        val address = PersonAddressGenerator.generate(person = PersonGenerator.DEFAULT).apply {
            set(field, "a".repeat(36))
        }
        val savedAddress = personService.insertAddress(address)

        assertThat(savedAddress, nullValue())
        verify(personAddressRepository, never()).save(any<PersonAddress>())
        verify(telemetryService).trackEvent(
            eq("AddressDataTooLarge"),
            check { assertThat(it[field], equalTo("36")) },
            any()
        )
    }

    @ParameterizedTest
    @MethodSource("addressFieldsWith35CharacterLimit")
    fun `insert address saves when any address field is not too large`(field: String) {
        val address = PersonAddressGenerator.generate(person = PersonGenerator.DEFAULT).apply {
            set(field, "a".repeat(35))
        }
        whenever(personAddressRepository.save(any<PersonAddress>())).thenReturn(address)
        val savedAddress = personService.insertAddress(address)

        assertThat(savedAddress, notNullValue())
        verify(personAddressRepository).save(any<PersonAddress>())
        verify(telemetryService, never()).trackEvent(eq("AddressDataTooLarge"), any(), any())
    }

    @ParameterizedTest
    @MethodSource("addressFieldsWith80CharacterLimit")
    fun `insert address does not save when any 80 character address field is too large`(field: String) {
        val address = PersonAddressGenerator.generate(person = PersonGenerator.DEFAULT).apply {
            set(field, "a".repeat(81))
        }
        val savedAddress = personService.insertAddress(address)

        assertThat(savedAddress, nullValue())
        verify(personAddressRepository, never()).save(any<PersonAddress>())
        verify(telemetryService).trackEvent(
            eq("AddressDataTooLarge"),
            check { assertThat(it[field], equalTo("81")) },
            any()
        )
    }

    @ParameterizedTest
    @MethodSource("addressFieldsWith80CharacterLimit")
    fun `insert address saves when any 80 character address field is not too large`(field: String) {
        val address = PersonAddressGenerator.generate(person = PersonGenerator.DEFAULT).apply {
            set(field, "a".repeat(80))
        }
        whenever(personAddressRepository.save(any<PersonAddress>())).thenReturn(address)
        val savedAddress = personService.insertAddress(address)

        assertThat(savedAddress, notNullValue())
        verify(personAddressRepository).save(any<PersonAddress>())
        verify(telemetryService, never()).trackEvent(eq("AddressDataTooLarge"), any(), any())
    }

    companion object {
        @JvmStatic
        fun addressFieldsWith35CharacterLimit() = listOf(
            "addressNumber",
            "town",
            "county",
            "postcode",
            "telephoneNumber"
        )

        @JvmStatic
        fun addressFieldsWith80CharacterLimit() = listOf(
            "buildingName",
            "streetName",
            "district"
        )
    }

    private fun mockReferenceData() {
        whenever(
            referenceDataRepository.findByCodeAndDatasetCode(
                ReferenceData.GenderCode.MALE.deliusValue,
                DatasetCode.GENDER
            )
        )
            .thenReturn(ReferenceDataGenerator.GENDER_MALE)

        whenever(
            referenceDataRepository.findByCodeAndDatasetCode(
                ReferenceData.StandardRefDataCode.INITIAL_ALLOCATION.code,
                DatasetCode.OM_ALLOCATION_REASON
            )
        )
            .thenReturn(ReferenceDataGenerator.INITIAL_ALLOCATION)

        whenever(
            referenceDataRepository.findByCodeAndDatasetCode(
                ReferenceData.StandardRefDataCode.ADDRESS_MAIN_STATUS.code,
                DatasetCode.ADDRESS_STATUS
            )
        )
            .thenReturn(ReferenceDataGenerator.MAIN_ADDRESS_STATUS)

        whenever(
            referenceDataRepository.findByCodeAndDatasetCode(
                ReferenceData.StandardRefDataCode.AWAITING_ASSESSMENT.code,
                DatasetCode.ADDRESS_TYPE
            )
        )
            .thenReturn(ReferenceDataGenerator.AWAITING_ASSESSMENT)
    }
}
