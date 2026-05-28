# Stage 1: Build
FROM public.ecr.aws/amazonlinux/amazonlinux:2023 AS builder

RUN dnf update -y && \
    dnf install -y java-17-amazon-corretto-devel findutils shadow-utils && \
    dnf clean all && \
    groupadd -r appuser && useradd -r -g appuser appuser

WORKDIR /builder

COPY --chown=appuser:appuser App.java .

RUN javac App.java

# Stage 2: Runtime
FROM public.ecr.aws/amazonlinux/amazonlinux:2023

RUN dnf update -y && \
    dnf install -y java-17-amazon-corretto-headless findutils shadow-utils && \
    dnf clean all && \
    groupadd -r appuser && useradd -r -g appuser appuser

WORKDIR /app

COPY --chown=appuser:appuser --from=builder /builder/ .

USER appuser

EXPOSE 8080

CMD ["java", "App"]
