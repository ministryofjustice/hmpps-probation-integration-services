package uk.gov.justice.digital.hmpps.entity.overview.contact

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable
import org.hibernate.type.YesNoConverter

@Entity(name = "OverviewContactOutcomeType")
@Table(name = "r_contact_outcome_type")
@Immutable
class ContactOutcome(
    @Id
    @Column(name = "contact_outcome_type_id")
    val id: Long = 0,

    @Column(name = "outcome_compliant_acceptable", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val compliantAcceptable: Boolean? = null,

    @Column(name = "outcome_attendance", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val attendance: Boolean? = null,

    val code: String,
)