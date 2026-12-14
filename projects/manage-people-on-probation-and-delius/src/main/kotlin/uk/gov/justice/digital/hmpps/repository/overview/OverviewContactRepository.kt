package uk.gov.justice.digital.hmpps.repository.overview

import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import uk.gov.justice.digital.hmpps.entity.overview.contact.Contact

interface OverviewContactRepository : JpaRepository<Contact, Long> {
    @Query(
        """
        select c from OverviewContact c
        where c.personId = :personId
          and c.contactType.attendanceContact = true
          and c.contactOutcome is null
          and (
              trunc(c.contactDate, day) > trunc(current_date, day)
              or (
                  trunc(c.contactDate, day) = trunc(current_date, day) 
                  and function('to_char', c.contactStartTime, 'HH24:MI:SS') > function('to_char', current_time, 'HH24:MI:SS')
              )
          )
        order by c.contactDate, c.contactStartTime,
                 c.id
    """
    )
    fun findUpcomingAppointments(
        personId: Long,
        pageable: Pageable = PageRequest.of(0, 1),
    ): List<Contact>

    @Query(
        """
        select c from OverviewContact c
        where c.personId = :personId
        and c.contactType.attendanceContact = true
        and (
              trunc(c.contactDate, day) < trunc(current_date, day)
              or (
                  trunc(c.contactDate, day) = trunc(current_date, day) 
                  and function('to_char', c.contactStartTime, 'HH24:MI:SS') < function('to_char', current_time, 'HH24:MI:SS')
              )
          )
        order by c.contactDate, c.contactStartTime,
                 c.id
    """
    )
    fun findPreviousAppointments(
        personId: Long,
    ): List<Contact>
}
