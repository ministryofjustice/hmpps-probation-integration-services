package uk.gov.justice.digital.hmpps.api.model.overview

import uk.gov.justice.digital.hmpps.api.model.risk.MappaDetail
import uk.gov.justice.digital.hmpps.api.model.risk.MappaDetailSlim

data class Overview(
    val appointmentsWithoutOutcome: Int = 0,
    val absencesWithoutEvidence: Int = 0,
    val activity: ActivityCount?,
    val compliance: Compliance?,
    val personalDetails: OverviewPersonalDetails,
    val previousOrders: PreviousOrders,
    val schedule: OverviewSchedule,
    val sentences: List<OverviewSentence>,
    val registrations: List<String>,
    val mappa: MappaDetail? = null
)

data class OverviewSlim(
    val appointmentsWithoutOutcome: Int = 0,
    val absencesWithoutEvidence: Int = 0,
    val activity: ActivityCountSlim?,
    val compliance: ComplianceSlim?,
    val personalDetails: OverviewPersonalDetailsSlim,
    val previousOrders: PreviousOrdersSlim,
    val schedule: AppointmentSlim,
    val sentences: List<OverviewSentenceSlim>,
    val registrations: List<String>,
    val mappa: MappaDetailSlim? = null
)