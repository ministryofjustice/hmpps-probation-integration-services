# manage-my-community-sentence-and-delius

// TODO Describe the service

`GET /person/{crn}/invite-eligibility` returns whether the person has at least one active event (`active`), the region
(provider) and PDU (borough) codes from their active community manager's team, their deceased date if recorded, and
any flags.

Flags: `SHPO`, `SPO`, `RSTO` are active registrations with the matching register type code, and `VO` is an active
event with a "Violent Offender Ext Supn" (`317`) disposal.

The document management client's `Service-Name` header defaults to
`manage-my-community-sentence-and-delius`. Set the Spring property
`integrations.document-management.service-name` to override it.

Event-detail requests use HMPPS Auth client credentials. Deployments must provide
the `manage-my-community-sentence-and-delius-client-credentials` secret with
`CLIENT_ID` and `CLIENT_SECRET` for a client authorized to access event details.