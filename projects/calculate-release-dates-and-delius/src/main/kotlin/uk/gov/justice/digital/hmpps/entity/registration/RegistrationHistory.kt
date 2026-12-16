package uk.gov.justice.digital.hmpps.entity.registration

import jakarta.persistence.*
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import uk.gov.justice.digital.hmpps.jpa.GeneratedId
import java.time.LocalDate
import java.time.ZonedDateTime

@Entity
@Table(name = "reg_category_level_history")
@EntityListeners(AuditingEntityListener::class)
@SQLRestriction("soft_deleted = 0")
@SequenceGenerator(
    name = "reg_cat_level_history_id_seq",
    sequenceName = "reg_cat_level_history_id_seq",
    allocationSize = 1
)
class RegistrationHistory(
    @Id
    @Column(name = "reg_category_level_history_id")
    @GeneratedId(generator = "reg_cat_level_history_id_seq")
    val id: Long? = null,
    val startDate: LocalDate,
    @ManyToOne
    @JoinColumn(name = "registration_id")
    val registration: Registration,
    @Convert(converter = NumericBooleanConverter::class)
    @Column(columnDefinition = "number")
    val softDeleted: Boolean = false,
) {
    @Version
    @Column(name = "row_version")
    var version: Long = 0

    @CreatedDate
    var createdDatetime: ZonedDateTime = ZonedDateTime.now()

    @CreatedBy
    var createdByUserId: Long = 0

    @LastModifiedDate
    var lastUpdatedDatetime: ZonedDateTime = ZonedDateTime.now()

    @LastModifiedBy
    var lastUpdatedUserId: Long = 0
}
