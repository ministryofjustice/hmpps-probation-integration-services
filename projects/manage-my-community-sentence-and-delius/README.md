# manage-my-community-sentence-and-delius

// TODO Describe the service

The document management client's `Service-Name` header defaults to
`manage-my-community-sentence-and-delius`. Set the Spring property
`integrations.document-management.service-name` to override it.

Event-detail requests use HMPPS Auth client credentials. Deployments must provide
the `manage-my-community-sentence-and-delius-client-credentials` secret with
`CLIENT_ID` and `CLIENT_SECRET` for a client authorized to access event details.