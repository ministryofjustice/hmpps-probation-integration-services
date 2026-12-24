package uk.gov.justice.digital.hmpps.entity

import jakarta.persistence.*
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.hibernate.type.YesNoConverter
import uk.gov.justice.digital.hmpps.entity.staff.CommunityManager
import uk.gov.justice.digital.hmpps.model.Name
import java.time.LocalDate
import java.time.ZonedDateTime

@Entity
@Immutable
@Table(name = "offender")
@SQLRestriction("soft_deleted = 0")
class Person(
    @Id
    @Column(name = "offender_id")
    val id: Long,
    @Column(columnDefinition = "char(7)")
    val crn: String,
    val firstName: String,
    val secondName: String? = null,
    val thirdName: String? = null,
    val surname: String,
    val preferredName: String? = null,
    @Column(name = "date_of_birth_date")
    val dateOfBirth: LocalDate,
    val mobileNumber: String? = null,
    val telephoneNumber: String? = null,
    @Column(name = "e_mail_address")
    val emailAddress: String? = null,
    @ManyToOne
    @JoinColumn(name = "language_id")
    val language: ReferenceData? = null,
    @Column(name = "disability", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val hasDisability: Boolean? = null,
    @ManyToOne
    @JoinColumn(name = "disability_answer_id")
    val disabilityAnswer: ReferenceData? = null,
    @Column(name = "last_updated_datetime")
    val lastUpdatedDatetime: ZonedDateTime,
    @OneToOne(mappedBy = "person")
    val manager: CommunityManager,
    @Column(name = "soft_deleted", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,
) {
    fun name() = Name(firstName, secondName, thirdName, surname)
}
