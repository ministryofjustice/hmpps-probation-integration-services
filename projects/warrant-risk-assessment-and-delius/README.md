# Warrant Risk Assessment and Delius

The [HMPPS Warrant Risk Assessment service](https://github.com/ministryofjustice/hmpps-warrant-risk-assessment-ui) is a
service that enables probation practitioners to create a warrant risk assessment document, using case data from NDelius.

## Business Need

This integration service provides an API for read-only access to case data from Delius, to reduce the need for
re-keying in the Warrant Risk Assessment service.

It also accepts inbound events when a warrant risk assessment is created or deleted, to upload/delete the
document into Delius / Alfresco.

## Context Map

![Context Map](../../doc/tech-docs/source/images/warrant-risk-assessment-and-delius-context-map.svg)

## Interfaces

### Message Formats

The service responds to HMPPS Offender Event messages via an
[SQS Queue](https://github.com/ministryofjustice/cloud-platform-environments/blob/main/namespaces/live.cloud-platform.service.justice.gov.uk/hmpps-probation-integration-services-prod/resources/warrant-risk-assessment-and-delius-queue.tf).

Example [messages](./src/dev/resources/messages/) are in the development source tree

## Event Triggers

| Business Event                    | Message Event Type / Filter                    |
|-----------------------------------|------------------------------------------------|
| Warrant risk assessment completed | probation-case.warrant-risk-assessment.created |
| Warrant risk assessment deleted   | probation-case.warrant-risk-assessment.deleted |
