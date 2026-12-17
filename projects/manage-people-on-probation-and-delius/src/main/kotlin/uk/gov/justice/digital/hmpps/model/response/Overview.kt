package uk.gov.justice.digital.hmpps.model.response

import uk.gov.justice.digital.hmpps.model.shared.CodeDescription
import java.time.LocalDate

data class Overview(
    val sentences: List<OverviewSentence>,
    val nextAppointment: OverviewNextAppointment?,
    val previousOrders: OverviewPreviousOrders,
    val compliance: OverviewCompliance,
    val activity: OverviewActivity,
    val registrations: List<CodeDescription>,
    val mappa: OverviewMappa,
)

data class OverviewSentence(
    val eventNumber: String,
    val order: OverviewOrder?,
    val mainOffenceDescription: String?,
    val additionalOffences: List<String>?,
    val rarDescription: String?,
)

data class OverviewOrder(
    val description: String?,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val length: String?,
)

data class OverviewNextAppointment(
    val date: LocalDate,
    val description: String,
)

data class OverviewPreviousOrders(
    val count: Int,
    val breaches: Int,
)

data class OverviewCompliance(
    val breachStarted: Boolean,
    val breachesOnCurrentOrderCount: Int,
    val priorBreachesOnCurrentOrderCount: Int,
)

data class OverviewActivity(
    val nationalStandardAppointmentCount: Int,
    val acceptableAbsenceCount: Int,
    val rescheduledCount: Int,
    val compliedAppointmentsCount: Int,
    val outcomeNotRecordedCount: Int,
)

data class OverviewMappa(
    val level: String?,
    val category: String?,
    val lastUpdated: LocalDate?,
)

data class BreachCounts(
    val total: Long,
    val active: Long,
    val inactive: Long,
)