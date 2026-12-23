# Knowledge Base and Delius

This integration service enables Knowledge Base to look up staff and their team memberships in Delius.

## Business Need

Knowledge Base needs to know where a member of staff sits in the probation organisation.
This will be used by the service to drive their permissions logic on page load.

## Context Map

```mermaid
flowchart LR
    KB[Knowledge Base] -->|" GET /user/{username} "| Integration[Knowledge Base and Delius]
    Integration -->|Read staff and team data| Delius[Delius]
```

## Authorisation

The endpoint is protected by a role supplied by the HMPPS Auth client.

| API Endpoint           | Required Role                            |
|------------------------|------------------------------------------|
| `GET /user/{username}` | `ROLE_PROBATION_API__KNOWLEDGE_BASE__RO` |