package uk.gov.justice.digital.hmpps.entity.overview.event

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.OneToOne
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import uk.gov.justice.digital.hmpps.entity.shared.offence.AdditionalOffence
import uk.gov.justice.digital.hmpps.entity.shared.offence.MainOffence
import uk.gov.justice.digital.hmpps.entity.shared.person.Person

@Entity(name = "OverviewEvent")
@Table(name = "event")
@SQLRestriction("soft_deleted = 0")
@Immutable
class Event(
    @Id
    @Column(name = "event_id")
    val id: Long = 0,

    @Column(name = "event_number")
    val number: String,

    @ManyToOne
    @JoinColumn(name = "offender_id")
    val person: Person,

    @OneToOne(mappedBy = "event")
    val disposal: Disposal? = null,

    @OneToOne(mappedBy = "event")
    val mainOffence: MainOffence? = null,

    @OneToMany(mappedBy = "event")
    val additionalOffences: List<AdditionalOffence> = emptyList(),

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val activeFlag: Boolean,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false,
) {
    fun sentenceExpiryDate() = disposal?.custody?.sentenceExpiryDate?.firstOrNull()?.date
        ?: disposal?.enteredNotionalEndDate ?: disposal?.notionalEndDate
}
