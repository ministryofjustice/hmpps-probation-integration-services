FROM amazon/aws-cli:2.44.6

USER root
SHELL ["/bin/bash", "-o", "pipefail", "-c"]
# hadolint ignore=DL3033
RUN yum update -y && \
    yum install -y shadow-utils jq && \
    yum clean all && \
    useradd --uid 1000 --create-home --system app && \
    curl -fsS https://cli.sentry.dev/install | SENTRY_INSTALL_DIR=/usr/local/bin bash

USER 1000

COPY --chown=app /scripts /scripts

ENTRYPOINT ["bash"]
