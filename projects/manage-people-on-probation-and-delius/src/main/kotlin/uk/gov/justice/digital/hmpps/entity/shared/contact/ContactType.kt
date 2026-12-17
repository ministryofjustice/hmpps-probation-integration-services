package uk.gov.justice.digital.hmpps.entity.shared.contact

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Immutable
import org.hibernate.type.YesNoConverter
import uk.gov.justice.digital.hmpps.model.request.CreateAppointment

@Entity
@Table(name = "r_contact_type")
@Immutable
class ContactType(
    @Id
    @Column(name = "contact_type_id")
    val id: Long = 0,

    val code: String,

    val description: String,

    @Column(name = "national_standards_contact", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val nationalStandardsContact: Boolean = false,

    @Column(name = "contact_outcome_flag", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val outcomeFlag: Boolean? = null,

    @Column(name = "attendance_contact", columnDefinition = "char(1)")
    @Convert(converter = YesNoConverter::class)
    val attendanceContact: Boolean = false,
) {
    fun isDeliusManaged() = CreateAppointment.Type.entries.none { it.code == code }
}