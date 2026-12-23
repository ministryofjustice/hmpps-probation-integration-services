# Calculate Release Dates and Delius

## Business Need

Delius needs to record when a person in custody is excluded from the progression model. This inbound service uses
offence information from the Calculate Release Dates Service (CRDS) to add a Progression Model Exclusion (`PMEX`)
registration where applicable.

## Interfaces

### Inbound Messages

The service consumes HMPPS Domain Events via the `calculate-release-dates-and-delius-queue` SQS queue.

| Business Event                | Message Class      | Message Event Type / Filter                    |
|-------------------------------|--------------------|------------------------------------------------|
| Prisoner release dates change | HMPPS Domain Event | `calculate-release-dates.prisoner.changed`     |
| Bulk exclusion check          | HMPPS Domain Event | `calculate-release-dates.internal.bulk-update` |

Example [messages](./src/dev/resources/messages/) are in the development source tree.

### Calculate Release Dates API

The service calls `GET /operative-sentence-envelope/{prisonerId}` on the
[Calculate Release Dates API](https://calculate-release-dates-api-dev.hmpps.service.justice.gov.uk/swagger-ui/index.html)
using the NOMS number from the inbound event. It reads `containsOffenceExcludedFromProgressionModel` from the response.
A `null` value means CRDS does not know the exclusion status.

### Outbound Messages

| Business Event                    | Outbound Event Type                 |
|-----------------------------------|-------------------------------------|
| Progression Model Exclusion added | `probation-case.registration.added` |

## Workflows

### Add a Progression Model Exclusion Registration

| CRDS exclusion status | Delius action and telemetry                                                                                 |
|-----------------------|-------------------------------------------------------------------------------------------------------------|
| `true`                | Add a `PMEX` registration if the Delius case exists and has no active `PMEX`.                               |
| `false`               | Leave Delius unchanged. Track `ProgressionModelExclusionMismatch` if the case already has an active `PMEX`. |
| `null`                | Leave Delius unchanged and track `ProgressionModelExclusionUnknown`.                                        |

When adding `PMEX`, the service creates an `ERGN` contact using the current offender manager, records the registration
history, and writes the `probation-case.registration.added` event to the Delius outbox in the same transaction.

Note: `PMEX` registrations can also be added manually by users in Delius, so the integration does not remove existing
registrations.
