# Calculate Release Dates and Delius

## Business Need

Delius needs to record when a person in custody is excluded from the progression model. This inbound service uses
offence information from the Calculate Release Dates Service (CRDS) to add a Progression Model Exclusion (`PMEX`)
registration where applicable.

## Interfaces

### Inbound Messages

The service consumes HMPPS Domain Events via the `calculate-release-dates-and-delius-queue` SQS queue.

| Business Event                | Message Class      | Message Event Type / Filter                |
|-------------------------------|--------------------|--------------------------------------------|
| Prisoner release dates change | HMPPS Domain Event | `calculate-release-dates.prisoner.changed` |

Example [messages](./src/dev/resources/messages/) are in the development source tree.

### Calculate Release Dates API

The service calls [
`GET /has-offences-excluded-from-progression-model/{prisonerId}`](https://calculate-release-dates-api-dev.hmpps.service.justice.gov.uk/swagger-ui/index.html#/source-data-proxy-controller/hasOffencesExcludedFromProgressionModel)
with the prisoner identifier stored in Delius.
The check is based on the offences recorded against the latest prison booking.

### Outbound Messages

| Business Event                    | Outbound Event Type                 |
|-----------------------------------|-------------------------------------|
| Progression Model Exclusion added | `probation-case.registration.added` |

## Workflows

### Add a Progression Model Exclusion Registration

1. Read the prisoner identifier from the event and check for excluded offences in CRDS.
2. If CRDS returns a negative result, leave Delius unchanged.
3. If CRDS returns a positive result, find the Delius case by prisoner identifier and check for an active `PMEX`
   registration.
4. If there is no active `PMEX`, create the registration and an `ERGN` contact using the current offender manager.
5. Send a `probation-case.registration.added` outbound domain event.

Note: `PMEX` registrations can also be added manually by users in Delius, so the integration does not remove existing
registrations.
