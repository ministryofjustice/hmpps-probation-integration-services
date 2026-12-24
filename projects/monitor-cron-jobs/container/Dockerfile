FROM alpine:3

# hadolint ignore=DL3018
RUN apk add --no-cache libstdc++ libatomic bash curl ca-certificates jq kubectl
SHELL ["/bin/bash", "-o", "pipefail", "-c"]
RUN curl -fsS https://cli.sentry.dev/install | SENTRY_INSTALL_DIR=/usr/local/bin bash

RUN addgroup -g 1000 appgroup && \
    adduser -u 1000 -G appgroup -D appuser
USER 1000

COPY --chown=appuser:appgroup /scripts /scripts

ENTRYPOINT ["bash"]
