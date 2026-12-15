package uk.gov.justice.digital.hmpps.entity.overview.Registration

import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.hibernate.annotations.Fetch
import org.hibernate.annotations.FetchMode
import org.hibernate.annotations.Immutable
import org.hibernate.annotations.SQLRestriction
import org.hibernate.type.NumericBooleanConverter
import uk.gov.justice.digital.hmpps.entity.overview.reference.ReferenceData
import java.time.ZonedDateTime

@Entity(name = "OverviewRegistration")
@Table(name = "registration")
@SQLRestriction("soft_deleted = 0 and deregistered = 0")
@Immutable
class Registration(
    @Id
    @Column(name = "registration_id")
    val id: Long = 0,

    @Column(name = "offender_id")
    val personId: Long,

    @ManyToOne
    @Fetch(FetchMode.JOIN)
    @JoinColumn(name = "register_type_id")
    val type: RegisterType,

    @Column(name = "deregistered", columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val deRegistered: Boolean,

    @ManyToOne
    @JoinColumn(name = "register_level_id")
    val level: ReferenceData,

    @ManyToOne
    @JoinColumn(name = "register_category_id")
    val category: ReferenceData? = null,

    @Column(columnDefinition = "number")
    @Convert(converter = NumericBooleanConverter::class)
    val softDeleted: Boolean,

    @Column(name = "last_updated_datetime")
    val lastUpdated: ZonedDateTime,
)

@Entity
@Table(name = "r_register_type")
@Immutable
class RegisterType(
    val code: String,

    val description: String,

    @Id
    @Column(name = "register_type_id")
    val id: Long,
)