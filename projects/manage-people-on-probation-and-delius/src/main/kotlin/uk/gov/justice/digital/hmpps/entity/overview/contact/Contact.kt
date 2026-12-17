package uk.gov.justice.digital.hmpps.entity.overview.contact

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.hibernate.type.YesNoConverter
import uk.gov.justice.digital.hmpps.entity.shared.contact.ContactOutcome
import uk.gov.justice.digital.hmpps.entity.shared.contact.ContactType
import java.time.LocalDate
import java.time.LocalTime

@Entity(name = "OverviewContact")
@Table(name = "contact")
@SQLRestriction("soft_deleted = 0")
@Immutable
class Contact(
    @Id
    @Column(name = "contact_id")
    val id: Long = 0,

    @Column(name = "soft_deleted", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,

    @Column(name = "contact_date")
    val date: LocalDate,

    @Column(name = "contact_start_time")
    val startTime: LocalTime?,

    @Column(columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val complied: Boolean? = null,

    @Column(columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val attended: Boolean? = null,

    val description: String?,

    @ManyToOne
    @JoinColumn(name = "contact_type_id")
    val type: ContactType,

    @Column(name = "rqmnt_id")
    val requirementId: Long? = null,

    @ManyToOne
    @JoinColumn(name = "contact_outcome_type_id")
    val outcome: ContactOutcome? = null,

    @Column(name = "offender_id")
    val personId: Long,
)
