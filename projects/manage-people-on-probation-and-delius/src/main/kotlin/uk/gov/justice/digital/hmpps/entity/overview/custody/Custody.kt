package uk.gov.justice.digital.hmpps.entity.overview.custody

import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import jakarta.persistence.Column
import jakarta.persistence.OneToOne
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.Convert
import org.hibernate.type.NumericBooleanConverter
import uk.gov.justice.digital.hmpps.entity.overview.event.Disposal


@Immutable
@Table(name = "custody")
@Entity(name = "OverviewCustody")
@SQLRestriction("soft_deleted = 0")
class Custody(
    @Id
    @Column(name = "custody_id")
    val id: Long,

    @OneToOne
    @JoinColumn(name = "disposal_id")
    val disposal: Disposal,

    @OneToMany(mappedBy = "custody")
    @SQLRestriction("key_date_type_id = (select sed.standard_reference_list_id from r_standard_reference_list sed where sed.code_value = 'SED')")
    val sentenceExpiryDate: Set<KeyDate> = emptySet(),

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean = false
)