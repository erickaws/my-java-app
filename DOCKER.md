# Docker Instructions — my-java-app

## Overview

A Java HTTP server demo application built with the JDK built-in `com.sun.net.httpserver` library.
It exposes a dashboard UI, a JSON status API, a stress-test endpoint, and a health check endpoint.

| Endpoint        | Description                          |
|-----------------|--------------------------------------|
| `/`             | Dashboard UI                         |
| `/api/status`   | JSON status (memory, uptime, JVM)    |
| `/api/stress`   | CPU/memory stress test               |
| `/health`       | Health check — returns `{"status":"UP"}` |

## Build

The build context must be the root of the extracted source directory (the directory containing `App.java` and `Dockerfile`).

```bash
# From the root of the extracted source archive:
docker build -t my-java-app .
```

## Run

```bash
docker run -p 8080:8080 my-java-app
```

The application will be available at: http://localhost:8080

## Health Check

```bash
curl http://localhost:8080/health
# Expected response: {"status":"UP"}
```

## Environment Variables

No environment variables are required to run this application.

## Notes

- The application runs as a non-root user (`appuser`) for security.
- Port `8080` is the only exposed port.
- No external dependencies (database, messaging, etc.) are required.
- For production secret management, use:
  - **ECS**: [Secrets Manager integration](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/secrets-envvar-secrets-manager.html)
  - **EKS**: [Secrets Manager or KMS encryption](https://docs.aws.amazon.com/eks/latest/userguide/security-k8s.html)
