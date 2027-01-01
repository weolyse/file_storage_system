# Distributed File Storage and Processing System

A diploma project for storing files, managing file metadata, and processing uploaded files asynchronously through independently running workers.

## Problem statement and target users

File uploads can trigger expensive operations such as metadata extraction and image processing. Performing these operations within an upload request increases response time and ties processing capacity to the API service. The project aims to separate file management from background processing and demonstrate how queued work can be distributed across multiple workers.

The intended users are people who need to upload, download, and organize files, and developers who need a file management and processing API for their applications. These target-user needs are initial assumptions to be validated during requirements analysis.

## Aim, objectives, and expected outcomes

The aim is to develop a backend system that provides a single API for file management and supports scalable, fault-tolerant asynchronous file processing.

The project objectives are to:

- Implement upload, download, file and folder organization, validation, and authorization through a Spring Boot API.
- Store binary contents and generated artifacts in MinIO, and metadata and processing state in PostgreSQL.
- Distribute background jobs through RabbitMQ to independent workers, including retries and recovery after worker failures.
- Demonstrate horizontal worker scaling and asynchronous processing under a controlled workload.
- Prepare containerized deployment, Kubernetes configuration, monitoring, and automated verification.

Expected outcomes include a working backend prototype, reproducible deployment configurations, project documentation and diagrams, automated tests, and evaluation results showing processing throughput, completion time, and recovery behavior as worker count and failure conditions change. These are planned deliverables, not claims of completed functionality.

## Team and supervisor

| Team member         | Group | Role and responsibilities |
|---------------------|---|---|
| Kassymov Abilmansur | SE-2404 | QA and DevOps engineer: Docker configurations for services, Kubernetes cluster setup for application fault tolerance, Prometheus and Grafana monitoring, and Selenium testing where a browser-based scenario is available. |
| Amangeldiev Abdunur | SE-2404 | Backend developer: implementation of the file management API, metadata operations, storage integration, and asynchronous processing logic. |

**Supervisor:** Khaimuldin Askar

## Project scope

The term **distributed** refers to the overall application architecture and its distributed processing capabilities, not the physical distribution of stored files. The project focuses on **distributed file processing, NOT distributed physical storage**.

### In scope

- File upload, download, organization, metadata management, and authorization.
- A single MinIO storage service for original files and generated artifacts.
- Asynchronous metadata extraction, image processing, and background job status tracking.
- Multiple independently running workers that can scale horizontally.
- RabbitMQ coordination of task distribution, retries, and failure recovery, with application and worker logic handling these behaviors.
- Demonstrations of worker scalability, fault tolerance, and asynchronous processing.
- Docker-based local deployment, Kubernetes deployment of application components, monitoring, and testing.

### Out of scope

- Distributed physical file storage clusters.
- Storage replication, sharding, and custom storage algorithms.
- Using Kubernetes to introduce distributed MinIO storage or claim storage-layer fault tolerance.

## Current development status

The project is at the initial analysis, design, and application scaffolding stage. The repository currently contains:

- A Java 21 Spring Boot application skeleton and Maven Wrapper.
- A React + TypeScript frontend for account registration, login and an authenticated dashboard.
- Environment-based PostgreSQL profiles, Flyway migrations for users/folders/files and database integration tests.
- Docker Compose services for PostgreSQL and one MinIO instance, with persistent named volumes and a private development bucket.
- An initial architecture diagram and this project overview.

The backend supports account registration, JWT authentication, a DB readiness endpoint and owner-scoped file upload, listing, metadata lookup, download and deletion. PostgreSQL stores metadata and MinIO stores original bytes.

## Architecture

Binary file contents are stored in S3-compatible MinIO storage, while PostgreSQL stores metadata and processing state. RabbitMQ dispatches background jobs to independent workers so that expensive processing does not block an upload request. Workers read the required objects, perform processing, save generated artifacts, and update processing state.

![Initial system architecture](docs/diagrams/architecture_diagram.png)

### Selected technologies and components

| Component or technology | Responsibility |
|---|---|
| Java 21, Spring Boot, Maven | Backend platform and build tooling; authentication, persistence, validation, authorization and multipart upload |
| React, TypeScript, Vite | Login/register, protected dashboard and API client for the current JWT authentication endpoints |
| PostgreSQL | Users, file and folder metadata, object keys, processing status, and timestamps |
| MinIO | Single storage service for binary file contents and generated artifacts such as thumbnails |
| RabbitMQ | Queueing and distributing processing tasks, supporting retries and failure recovery |
| Worker service | Metadata extraction, image processing, and other background jobs; independently scalable instances |
| Docker / Docker Compose | Service containers and local development environment |
| Kubernetes | Planned deployment and recovery of application components and horizontal worker scaling |
| Prometheus / Grafana | Planned metrics collection and dashboards |
| JUnit / Spring Boot Test | Application-context test scaffold and planned backend automated tests |
| k6 | Planned API load and performance testing |
| Selenium | Planned browser-based testing where an applicable user interface is available; the current scope centers on the backend API |

### Architecture decisions

- PostgreSQL stores metadata rather than main file bytes, separating relational queries from binary object storage.
- The API records MinIO object keys in PostgreSQL to locate stored files and generated artifacts.
- RabbitMQ separates upload requests from long-running processing. The planned API returns a file/job identifier while workers process jobs asynchronously.
- The API and workers have separate responsibilities, allowing worker capacity to scale independently of API capacity.
- Docker Compose provides PostgreSQL and a single MinIO service for local development. Kubernetes is planned to demonstrate application and worker recovery and scaling; MinIO remains a single storage service.

These are design intentions. Implementation details may evolve through experiments while preserving the scope constraints above.

## Setup, execution, and testing

### Local infrastructure (DP-5)

Install Docker Desktop with Docker Compose v2. Copy `.env.example` to `.env`, replace both database and MinIO password placeholders with different strong random values, and set `JWT_SECRET` to at least 32 cryptographically random bytes encoded in standard Base64 before starting the API. `.env` is ignored by Git; never commit real credentials.

```powershell
Copy-Item .env.example .env
```

Start the services from the repository root:

```sh
docker compose up --build -d
docker compose ps
```

Compose starts PostgreSQL, one MinIO server and a one-shot bucket initializer. PostgreSQL and MinIO images are version-pinned; the MinIO image is built from its pinned upstream release. The MinIO upstream repository was archived in April 2026, so this build is for the local MVP only and must not be treated as a maintained production dependency. PostgreSQL is available at `localhost:5432` by default, MinIO's S3 API at `http://localhost:9000`, and its console at `http://localhost:9001`. Ports are bound to loopback only. The initializer waits for MinIO to be healthy, creates `MINIO_BUCKET` if missing, sets its ACL to private and removes any bucket access policy from the local development bucket. The application reads `.env` when started from the repository root; `DB_URL` and `MINIO_ENDPOINT` point it to the host-published service ports.

Stop the containers without deleting persistent data:

```sh
docker compose down
```

Do not add `-v` when stopping: the named `postgres_data` and `minio_data` volumes hold database and object data. The infrastructure smoke check was performed on the Compose stack and is recorded below.

#### DP-5 smoke verification — 7 December 2026

Docker 29.5.3 / Compose 5.1.4: the MinIO image built from the pinned release; PostgreSQL and MinIO both reached `healthy`, and the bucket initializer exited successfully. The bucket ACL contained only `FULL_CONTROL` for its owner and an anonymous object GET returned HTTP 403. A temporary PostgreSQL row and MinIO object both remained readable after `docker compose restart postgres minio`. The test row and object were removed afterward, and `docker compose down` stopped the services without deleting the named volumes. Host port 5432 was unavailable in this environment, so this run used a temporary `DB_PORT=5433` override.

### Database foundation (DP-6)

The backend includes Spring MVC, Bean Validation, Spring Data JPA, PostgreSQL and Flyway. Controller → service → repository → DTO boundaries are present; the readiness endpoint is `GET /api/status`. The application now runs an HTTP server and requires PostgreSQL. See [object storage configuration](#object-storage-dp-8) for the backend credentials required at startup.

Use JDK 21 or a compatible newer JDK and Maven (`mvn`; the existing wrapper also requires its distribution configuration). Create an empty PostgreSQL database and export configuration:

```sh
export SPRING_PROFILES_ACTIVE=local
export DB_URL=jdbc:postgresql://localhost:5432/file_storage
export DB_USERNAME=your_database_user
read -s DB_PASSWORD
export DB_PASSWORD
export JWT_SECRET="$(openssl rand -base64 32)"
mvn spring-boot:run
```

The Compose setup supplies these database variables through `.env`; Spring imports that ignored file when launched from the repository root. For deployment use `SPRING_PROFILES_ACTIVE=prod` and provide all three DB variables through the deployment environment. Never put passwords into commands, JDBC URLs or tracked configuration. Keep JDBC/pool debug logging disabled.

Flyway runs `src/main/resources/db/migration/V1__create_users_folders_files.sql` on first startup, validates its checksum on subsequent starts and tracks versions in flyway_schema_history. There is no Liquibase or alternate schema initializer. Flyway clean is disabled. Do not edit applied migrations; add the next numbered migration instead.

Run integration checks against a **disposable database**, with the same environment variables pointing to it:

```sh
mvn test
mvn test
```

The first run checks clean initialization and context startup; the second checks an existing schema. Tests also call Flyway validate/migrate, require zero newly applied migrations, exercise repository mapping, and check folder cycles and cross-owner placement. They do not exercise MinIO, RabbitMQ or JWT. See the [schema documentation](docs/schema/README.md) and [storage consistency protocol](docs/schema/consistency.md).

## Authentication (DP-7)

Set `JWT_SECRET` to at least 32 cryptographically random bytes encoded in standard Base64. Use the same secret across instances and restarts that should accept the same tokens. Configure `JWT_ISSUER` (default `file-storage`), `JWT_AUDIENCE` (default `file-storage-api`), and `CORS_ALLOWED_ORIGINS` as a comma-separated list of exact frontend origins. An empty list permits same-origin requests only. For React local development set `CORS_ALLOWED_ORIGINS=http://localhost:5173`.

| Endpoint | Request | Success |
|---|---|---|
| POST /api/auth/register | JSON with email, name and password | 201 with id, email, name, role and createdAt |
| POST /api/auth/login | JSON with email and password | 200 with accessToken, tokenType and expiresIn |
| GET /api/auth/me | Authorization: Bearer <accessToken> | 200 with the authenticated user's account information |

Registration normalizes the email, trims the name and assigns USER. Passwords require at least 12 characters and at most 72 UTF-8 bytes and are hashed with BCrypt. Invalid input returns 400, duplicate email returns 409, and incorrect credentials or invalid Bearer tokens return 401. Auth errors use a JSON object with `code` and `message`. Field validation errors also include a `fieldErrors` object, for example `{"email":"Enter a valid email address.","name":"Name is required."}`. Login issues an HS256 JWT with the user UUID as subject and expiresIn of 900 seconds. Spring Security checks the signature, issuer, audience and expiration on protected requests. Use HTTPS outside local development.

The status probe is public. File routes derive the owner ID from the verified JWT subject and return 404 for missing or foreign resources.

## Object storage (DP-8)

The Spring backend uses one S3-compatible MinIO client. Configure `MINIO_ENDPOINT`, `MINIO_BUCKET` and `MINIO_REGION` in the server environment. Their defaults match local Compose. Set `MINIO_ACCESS_KEY` and `MINIO_SECRET_KEY` to credentials scoped to the private bucket. The `local` profile can use the Compose `MINIO_ROOT_USER` and `MINIO_ROOT_PASSWORD` from `.env` for development. Keep these variables on the server.

`ObjectStorageService` allocates a UUID independently of the original filename. The backend records that key before calling `put`. File handlers resolve storage keys from metadata after checking ownership. MinIO object deletion is idempotent.

The REST error handler maps a missing object to `404 OBJECT_NOT_FOUND` and storage failures to `503 DEPENDENCY_UNAVAILABLE` using the shared `ApiError` format.

With local Compose running and `minio-init` successfully finished, run the storage smoke test from the repository root:

```sh
mvn -Dtest=ObjectStorageSmokeTest -Dstorage.smoke=true test
```

The smoke writes a uniquely keyed binary object, compares the downloaded bytes, checks that an anonymous GET is denied, and verifies that the object is missing after deletion. It also checks the exception returned when the endpoint is unreachable.

## File upload (DP-9)

Send a bearer token and a multipart part named `file` to `POST /api/files`. The backend takes the owner from the verified JWT subject. For example, with a login token in `ACCESS_TOKEN`:

```sh
curl -i -H "Authorization: Bearer $ACCESS_TOKEN" -F 'file=@notes.txt;type=text/plain' http://localhost:8080/api/files
```

The file must contain 1 byte to 25 MiB inclusive. The request limit is 26 MiB including multipart framing. Use a filename of up to 255 characters without paths, control characters or surrounding whitespace. The extension and declared MIME type must agree. Supported pairs are UTF-8 TXT (`text/plain`), PDF (`application/pdf`), PNG (`image/png`) and JPG/JPEG (`image/jpeg`). Binary validation checks format markers at both ends of the file. Full document parsing and image decoding are outside this upload step.

Success returns `201 Created`, a `Location` of `/api/files/{id}` and JSON with `id`, `name`, `sizeBytes`, `mediaType`, `state` and `createdAt`. Errors use the shared JSON format with `code` and `message`. Expect 400 for empty or invalid input, 401 for missing or invalid authentication, 413 for size limits, 415 for type mismatches and 503 for dependency failures.

PostgreSQL records the owner, SHA-256, storage coordinates and metadata in an `UPLOADING` row before MinIO receives the original bytes. Only a committed transition to `AVAILABLE` produces success. On failure, the backend conditionally transitions the pending row to `DELETING`, deletes its object and then removes the row.

If cleanup fails, stop uploads and wait for in-flight requests to finish before reconciling. Inspect `SELECT id, bucket, object_key, storage_status FROM files WHERE storage_status IN ('UPLOADING', 'DELETING')`. For each confirmed failed upload, remove its exact object from MinIO, verify absence, then delete the matching row by ID with the same pending-state condition. Resume uploads after reconciliation.

Run `mvn -Dstorage.smoke=true test` with disposable PostgreSQL and MinIO services to include byte comparisons, the 25 MiB boundary and a simulated database failure after object storage.

## Owner file operations (DP-10)

Use the bearer token from login and the file ID returned by the upload. The following example uploads a local TXT file, checks the downloaded bytes and deletes that test file. It requires curl and jq.

```sh
set -e
api=http://localhost:8080/api/files
auth="Authorization: Bearer $ACCESS_TOKEN"
id=$(curl -fsS -H "$auth" -F 'file=@notes.txt;type=text/plain' "$api" | jq -er .id)
curl -fsS -H "$auth" "$api"
curl -fsS -H "$auth" "$api/$id"
copy=$(mktemp)
curl -fsS -H "$auth" "$api/$id/content" -o "$copy"
cmp notes.txt "$copy"
rm "$copy"
curl -fsS -i -H "$auth" -X DELETE "$api/$id"
```

| Endpoint | Result |
|---|---|
| `GET /api/files` | 200 with `{"items":[]}` or the owner's AVAILABLE file DTOs, newest first with descending ID as a tie-breaker |
| `GET /api/files/{id}` | 200 with the same public metadata fields as the upload response |
| `GET /api/files/{id}/content` | 200 with original bytes, stored MIME type, content length and an attachment disposition with a sanitized UTF-8 filename |
| `DELETE /api/files/{id}` | 204 after object and metadata removal |

Missing or invalid authentication returns 401. Another user's UUID and an unknown UUID both return 404 with `FILE_NOT_FOUND`. Only the owner can retry a pending deletion.

DELETE commits the transition from `AVAILABLE` to `DELETING` before contacting MinIO. The pending file disappears from lists, metadata lookup and new downloads. The backend removes the object, then deletes the pending row. A dependency failure returns 503. Retry the same DELETE to resume, including when MinIO already removed the object. After completion, subsequent deletes return 404. For simultaneous deletes only the request that removes the row returns 204.

Run `mvn -Dstorage.smoke=true test` against disposable services to verify two-owner isolation, binary integrity, concurrent deletes and recovery from storage and database failures.

## React frontend (DP-11)

The React and TypeScript application lives in `frontend/`. It implements Login, Register, a protected Dashboard and a shared API client for `POST /api/auth/register`, `POST /api/auth/login` and `GET /api/auth/me`. Registration is followed by a separate sign-in because the backend registration endpoint does not issue a token. The Dashboard shows the authenticated profile and marks file uploads as future functionality in the UI.

The frontend reads its API base URL from `VITE_API_BASE_URL` (default: `http://localhost:8080/api`). Copy `frontend/.env.example` to `frontend/.env.local` to override it. The access token is not put in URLs or logs; the browser keeps the current session in `sessionStorage` and clears it on logout or at the API's 15-minute expiry. On page load, the app verifies the stored token through `/api/auth/me`. This MVP has no refresh-token endpoint.

Start the backend after PostgreSQL and its required local environment variables are configured. In the repository root `.env`, set `CORS_ALLOWED_ORIGINS=http://localhost:5173` so the backend permits the Vite development origin. In a separate PowerShell window:

```powershell
Set-Location frontend
Copy-Item .env.example .env.local
npm install
npm run build
npm run dev
```

Open the local address printed by Vite (normally `http://localhost:5173`). Use Node.js 20.19+ or 22.12+ with npm. `npm install` creates `frontend/package-lock.json`; keep that lockfile in Git for reproducible installs. The production bundle is written to `frontend/dist/`.

The frontend module structure, component ownership, design tokens and browser-preview checks are documented in [`frontend/README.md`](frontend/README.md).

## Verification and evaluation plan

The planned evaluation will cover:

| Area | Planned verification and evidence |
|---|---|
| File management | API tests for upload/download content integrity, metadata, folder operations, validation, and authorization |
| Asynchronous processing | Verify that upload handling returns before background processing completes, and that job state and generated artifacts can be retrieved |
| Worker scalability | Compare a one-worker baseline with multiple workers using the same files, processing operations, infrastructure resources, and workload; record throughput, completion times, queue depth, and resource usage |
| Failure recovery | Stop a worker during processing and check task redelivery/retry, eventual job completion or an explicit terminal failure, and consistency of metadata and generated artifacts |
| Deployment and observability | Verify reproducible service startup, worker recovery in Kubernetes, and visibility of service/worker metrics in Prometheus and Grafana |

Mandatory requirements, numerical acceptance thresholds, workload sizes, retry limits, and measurement conditions still need to be specified before evaluation. No benchmark results or verified user-study findings are available yet.



