package uk.gov.justice.digital.hmpps.entity

import jakarta.persistence.*
import uk.gov.justice.digital.hmpps.entity.reference.ReferenceData
import uk.gov.justice.digital.hmpps.jpa.GeneratedId
import java.time.ZonedDateTime

@Entity
@SequenceGenerator(name = "domain_event_id_seq", sequenceName = "domain_event_id_seq", allocationSize = 1)
class DomainEvent(
    @Id
    @Column(name = "domain_event_id")
    @GeneratedId(generator = "domain_event_id_seq")
    val id: Long? = null,
    @ManyToOne
    @JoinColumn(name = "domain_event_type_id")
    val type: ReferenceData,
    @Column(columnDefinition = "varchar2(4000)")
    val messageBody: String,
    @Column(columnDefinition = "varchar2(4000)")
    val messageAttributes: String,
) {
    var createdDatetime: ZonedDateTime = ZonedDateTime.now()
}
