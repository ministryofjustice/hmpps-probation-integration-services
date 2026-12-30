# AGENTS Guide

## Big picture

### Tooling

* Code is written in Kotlin, using Spring Boot.
* Built and tested as a multi-project Gradle build
* Unit tests with JUnit 5 and Mockito
* Integration tests with Spring Boot Test, WireMock and H2/Oracle
* Container images built with Jib and pushed to GitHub Packages
* Code formatting by IntelliJ IDEA formatter
* Continuous integration with GitHub Actions

### Repository structure

The directory layout is as follows:

```
├── .github           ~ GitHub actions workflows and configuration
├── .idea             ~ IntelliJ IDEA configuration
├── buildSrc          ~ Gradle build scripts
├── doc               ~ Technical documentation generation
├── libs              ~ Shared Kotlin libraries
├── script            ~ Scripts for automation and maintenance tasks
├── projects          ~ Source code for integration service projects
│   ├── project-1
│   ├── ...
│   └── project-n
└──  templates        ~ Project templates and shared configuration
```

- This Kotlin and Spring Boot repository contains many small integration services.
- Deploy each service separately from `projects/<service-name>`. Refer to `README.md` and `settings.gradle.kts`.
- Most services have only an API, only a message consumer, or both.
- Shared code is available in `libs/*`.
    - Use `libs/commons` for security, configuration, and feature flags.
    - Use `libs/messaging` for SQS and SNS message handling and for domain-event models.
    - Use `libs/dev-tools` for local data loading, WireMock, and test helpers.
    - Use libraries such as `libs/document-management` and `libs/limited-access` for code that services share in a
      specific domain.
- `projects/monitor-cron-jobs`, `projects/person-search-index-from-delius` and `projects/redrive-dead-letter-queues` are
  container projects. They have Dockerfiles and deployment configuration but no Kotlin source set.

## Build, test, and run a service

- Use Gradle tasks with the project name to build or test one project. Refer to `README.md`.
    - Build: `./gradlew <project-name>:build`
    - Run unit tests: `./gradlew <project-name>:test`
    - Run integration tests: `./gradlew <project-name>:integrationTest`
- JVM modules use the same custom source sets: `main`, `dev`, `test`, and `integrationTest`. Refer to
  `buildSrc/.../ClassPathPlugin.kt`.
- When you use `bootRun` with the `dev` profile, Gradle automatically adds `src/dev` to the classpath. Refer to the
  `BootRun` task configuration in `build.gradle.kts`.

## Change the code

### Roles and feature flags

- Put each service's project-specific roles in `oauth2.roles` in its `application.yml`. `PROBATION_INTEGRATION_ADMIN`
  automatically includes all roles in that list. Refer to `libs/commons/.../SecurityConfig.kt`.
- For most endpoints, put `@PreAuthorize("hasRole('PROBATION_API__...')")` on the method or class. Use the same naming
  rules as the existing roles. For an example, refer to `projects/dps-and-delius/.../DocumentController.kt`.
- Use `FeatureFlags.enabled("flag-key")` to read feature flags. Refer to `libs/commons/.../FeatureFlags.kt`.

### Test data and tests

- Most services use H2 in Oracle compatibility mode with the `dev` and `integration-test` profiles. They use Kotlin data
  generators and loaders, not SQL fixtures. Refer to `src/dev/.../DataLoader.kt` and
  `libs/dev-tools/.../BaseDataLoader.kt`.
- Put shared development and integration-test fixtures in a `TestData` object in `src/dev`. Use nested objects to group
  the fixtures by domain. Use `id()` from `IdGenerator` to allocate IDs.
- Use `DataLoader` to save fixtures in dependency order. For an example, refer to
  `projects/calculate-release-dates-and-delius/src/dev/kotlin/uk/gov/justice/digital/hmpps/data`.
- Put WireMock mappings in `src/dev/resources/simulations/mappings`. Put response bodies in
  `src/dev/resources/simulations/__files`. Put reusable domain-event messages in JSON format in
  `src/dev/resources/messages`. For an example, refer to `projects/core-person-record-and-delius/src/dev/resources`.
- Use AssertJ `assertThat` for integration test assertions. In HTTP tests, use MockMvc with the shared `withToken()`
  helper.
- In message consumer tests, use `prepEvent(...)` to wrap a raw domain-event fixture. Use `publishAndWait(...)` to run
  the listener. Then use assertions to check the saved results. For an example, refer to
  `projects/calculate-release-dates-and-delius/.../IntegrationTest.kt`.

### Packages and files

- Use the packages below directly under the service's base package. Do not put these packages under `integration` or
  `integrations`. For an example, refer to `projects/manage-my-community-sentence-and-delius` or
  `projects/calculate-release-dates-and-delius`.
    - `entity` for JPA entities
    - `repository` for repositories
    - `client` for external API clients
    - `service` for business logic
    - `controller` for API endpoints
    - `model` for API models
- Put each repository interface in a separate file. Use the interface name as the file name.
- Put each JPA entity in a separate file. Use the class name as the file name. Group related entities in domain
  subpackages such as `entity.address`, `entity.appointment`, and `entity.registration`. For an example, refer to
  `projects/accredited-programmes-and-delius`.

## Delius persistence

- Start with the data that the client needs. Map only the columns and relationships that the endpoint needs for its
  response, lookups, filters, and business rules.
- Use the default JPA mapping settings unless the entity needs different values. Omit `@Column` if the default column
  name is correct and you need no other column settings. Omit `@Table` if the default table name is correct and you need
  no other table settings.
- Use Kotlin `val` unless the property must change. Set a default value if it is valid for new entities when the caller
  does not supply a value (e.g. `val softDeleted = false`).
- Fetch the data for each endpoint in as few queries as possible. Use `@EntityGraph` on the repository method to fetch
  the necessary relationships in the same query when possible. Avoid adding `fetch = FetchType.LAZY` to entity mappings.
  Avoid N+1 queries: do not run a separate query for each record in a result. Use a small number of bounded queries if
  joining collections would return too many rows.
- Use a repository projection to select only the values you need, such as an ID, a name, or a count. Do not load the
  full entity for these lookups. For an example, refer to `findIdByCrn` in
  `projects/manage-my-community-sentence-and-delius/.../PersonRepository.kt`.
- Use Hibernate `@SQLRestriction` on entities for visibility rules that always apply. Examples include soft deletion and
  active flags. Do not repeat these predicates in repositories. Remove the restriction if there is a requirement to
  fetch inactive or deleted records - use the repository instead (e.g. `val findByIdAndSoftDeletedFalse(...)`).
- For the current offender manager, map `Person.manager` with `@OneToOne(mappedBy = "person")`. Put the `active_flag`
  and soft-deletion filters on the manager entity.
- Map database relationships as JPA associations, such as `ReferenceData.dataset`. For simple predicates on these
  associations, use derived finders when possible.
- Put `getByCode` methods in repository interfaces. Implement them with `findByCode(...).orNotFoundBy("code", code)` or
  the equivalent dataset-scoped finder. For an example, refer to
  `projects/single-accommodation-and-delius/.../ContactTypeRepository.kt`.
- Use `@Immutable` for read-only entities. On each writable entity, map `@Version` and the Spring Data audit fields that
  its table supports. These fields record creation and last modification. Map them on the entity itself, not on a shared
  superclass. Annotate the class with `@EntityListeners(AuditingEntityListener.class)` to enable the audit fields.
- Put reference-data codes on the type that owns them. One example is `RegisterType.PROGRESSION_MODEL_EXCLUDED`. Select
  the code in the workflow. Then pass it to the generic write service.

## Messaging and external integrations

### Message consumers and publishers

- Most SQS consumers implement `NotificationHandler<T>`. The shared `AwsNotificationListener` manages retries,
  visibility extension, telemetry span setup, and Sentry capture. Refer to
  `libs/messaging/.../AwsNotificationListener.kt`.
- `DomainEventDetailService` checks domain-event detail URLs against the allow-lists in `messaging.consumer.detail.urls`
  before it fetches the details.
- To publish SNS or SQS messages, use a `NotificationPublisher` implementation with a `Notification<HmppsDomainEvent>`
  payload. For an example, refer to `projects/manage-supervision-and-delius/.../Notifier.kt`.
- Most messaging services use AsyncAPI annotations in handlers or notifiers to document channels. These annotations
  include `@Channel`, `@Publish`, and `@Subscribe`.
- When applicable, use the triggering event's `occurredAt` for effective dates and outgoing events. Keep `occurredAt`
  separate from the audit timestamps that JPA manages.

### Delius outbox events and telemetry

- For Delius outbox events, use a dedicated `DomainEventService` to construct, serialize, and save events. Call it in
  the same transaction. For an example, refer to `projects/accredited-programmes-and-delius/.../DomainEventService.kt`.
- Only consider the Delius outbox pattern for event types starting with `probation-case.`. Do not mix patterns in the
  same service.
- After the transactional call returns, use the shared `TelemetryService` to record the write outcome. Record a new
  write and an idempotent no-op as different outcomes.

### Client base URLs

- Use named Spring properties for client base URLs. One example is `calculate-release-dates-api.url`. Do not read an
  environment variable directly. Do not add the `integrations` prefix.
- Set the local WireMock defaults in `application.yml`. Override these defaults in the Helm values. One example is
  `CALCULATE-RELEASE-DATES-API_URL`.

## Deployment and database access

- Make sure that each service's `delius.db.username` in `application.yml` agrees with
  `projects/<service>/deploy/database/access.yml`. This is a deployment requirement.
- Add any writable database tables or packages used by the project to the `access.yml` file.
- Put shared deployment values in `deploy/values.yaml`. Put environment overrides in `deploy/values-<env>.yml`. Refer to
  `README.md`.

## Find information about a service

| Information                   | Location                                                |
|-------------------------------|---------------------------------------------------------|
| Service function and roles    | `projects/<service>/README.md`                          |
| Runtime behavior and profiles | `projects/<service>/src/main/resources/application.yml` |
| API endpoints                 | `projects/<service>/src/main/kotlin/**/controller`      |
| Message handlers              | `projects/<service>/src/main/kotlin/**/messaging`       |
| Local test data and mocks     | `projects/<service>/src/dev/**`                         |
| Integration test coverage     | `projects/<service>/src/integrationTest/**`             |
