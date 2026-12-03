# Paperless – Document Management System

Semester project for Software Engineering 3 Labor (SWEN3).

## Project Overview

Paperless is a document management system built with Java, Spring Boot, PostgreSQL, React, TypeScript, RabbitMQ, Docker, and Google Gemini. It also includes a React Native + Expo smartphone application.

The project is implemented incrementally across six sprints.

**Sprint 1** focuses on building a REST API, implementing database persistence, writing automated tests, and running the backend and database with Docker Compose.

**Sprint 2** introduces a web frontend built with React and TypeScript, served by Nginx in a separate Docker container. The frontend communicates with the Spring Boot backend through REST API endpoints.

**Sprint 3** introduces RabbitMQ messaging, a separate OCR Worker, real PDF uploads, and error handling.

**Sprint 4** adds OCR text extraction with Tesseract and Ghostscript, Elasticsearch indexing, and full-text search.

**Sprint 5** adds a GenAI Worker, Google Gemini summarization, PostgreSQL summary persistence, a failed-message queue, and an iOS-tested React Native + Expo application.

## Technologies

### Backend

- Java 25
- Spring Boot 4.1.1
- Spring Data JPA / Hibernate
- PostgreSQL 17
- Maven
- JUnit 5 and Mockito
- JaCoCo

### Frontend

- React
- TypeScript
- Vite
- React Router
- Nginx

### Mobile Application

- React Native
- Expo / Expo Go
- TypeScript
- iPhone (iOS) testing

### Generative AI

- Google Gemini API (`gemini-3-flash-preview` during Sprint 5 testing)
- Separate Spring Boot GenAI Worker
- Protected internal REST endpoint for saving summaries

### Infrastructure

- Docker
- Docker Compose
- RabbitMQ
- MinIO-compatible object storage (SILO)
- Elasticsearch 9.2.1
- Tesseract OCR
- Ghostscript

## Sprint 1 Features

- Create, retrieve, update, and delete document metadata
- Persist documents in PostgreSQL
- Create, retrieve, list, and delete document categories
- Assign an existing category to a document
- Validate incoming requests
- Handle missing documents and categories
- Run the backend and PostgreSQL using Docker Compose
- Automated unit tests with mocked repositories

**Note:** Sprint 1 focused on document metadata management. PDF uploads and asynchronous OCR messaging were introduced in Sprint 3. Actual OCR processing and full-text search were implemented in Sprint 4. AI summarization was added in Sprint 5.

## Sprint 2 Features

- React and TypeScript web interface
- Dashboard displaying documents and categories
- Create documents using a web form
- View document details
- Update document metadata
- Delete documents
- Create categories
- Assign categories to documents
- Validate user input in frontend forms
- Navigate between Dashboard and Document Details using React Router
- Communicate with the Spring Boot REST API
- Serve the production frontend using Nginx
- Run frontend, backend, and PostgreSQL as separate Docker Compose services

**Note:** Sprint 2 initially focused on document metadata management. PDF uploads were introduced in Sprint 3 and integrated into the React frontend in Sprint 4.

## Sprint 3 Features

Sprint 3 introduces asynchronous messaging with RabbitMQ and real PDF file uploads.

### RabbitMQ Integration

- Added RabbitMQ as a Docker Compose service.
- The Spring Boot backend publishes OCR requests to a durable RabbitMQ queue.
- OCR messages contain the document ID.
- Messages are published after successful database transactions.

### OCR Worker

- Implemented a separate Spring Boot OCR Worker service.
- The worker consumes messages from the `paperless.ocr.queue` queue.
- The worker logs the received document ID.
- Actual OCR processing was implemented in Sprint 4 using Tesseract and Ghostscript.

### PDF Upload

- Added `POST /api/documents/upload` for multipart PDF uploads.
- PDF files are validated using their content type and file signature.
- Uploaded PDFs are stored in MinIO-compatible object storage (SILO) using unique filenames.
- Document metadata and the stored filename are saved in PostgreSQL.
- PDF uploads are limited to 5 MB per file and 6 MB per HTTP request.

### Error Handling

- Invalid PDF uploads return HTTP 400 Bad Request.
- File processing errors return HTTP 500 Internal Server Error.
- Uploaded PDF files are cleaned up when database transactions fail.
- Critical cleanup errors are logged.

### Testing

- Successfully tested the PDF upload, RabbitMQ messaging, and OCR Worker integration.
- All 42 backend automated tests passed.
- Added automated tests for valid PDF uploads, invalid files, empty files, and transaction rollback.

## Sprint 4 Features

Sprint 4 introduces actual OCR processing, MinIO object storage, and Elasticsearch full-text search.

### OCR Processing

- Integrated Tesseract OCR and Ghostscript into the OCR Worker.
- The OCR Worker consumes document IDs from the `paperless.ocr.queue` RabbitMQ queue.
- PDF files are downloaded from MinIO-compatible object storage.
- Extracted text is sent to the `paperless.indexing.queue` RabbitMQ queue.

### Elasticsearch Indexing

- Added Elasticsearch 9.2.1 as a Docker Compose service.
- Implemented a separate Indexing Worker using Spring Data Elasticsearch.
- The Indexing Worker consumes OCR results and indexes extracted text in Elasticsearch.
- Added the `GET /api/search?query=Hello` endpoint for searching document content.

### React Integration

- Added a PDF upload form to the React frontend.
- Added document search functionality to the dashboard.
- Search results display matching document titles and filenames.

### End-to-End Verification

- Successfully built the project using `docker compose build`.
- Started all eight services using Docker Compose.
- Uploaded `HelloWorld.pdf` through the React frontend.
- Searched for `Hello` and found `HelloWorld.pdf` in the results.
- All 42 backend automated tests passed with the required local environment configuration.

## Sprint 5 Features

Sprint 5 integrates generative AI into the OCR processing pipeline and introduces a working smartphone application.

### Gemini AI Summarization

- Added a dedicated `genai-worker/` Spring Boot service to Docker Compose.
- The OCR Worker publishes extracted text to both `paperless.indexing.queue` and `paperless.genai.queue`.
- The GenAI Worker consumes `documentId:extractedText` messages from `paperless.genai.queue`.
- Google Gemini generates a short document summary from the extracted OCR text.
- The worker sends the summary to `PUT /api/documents/{id}/summary` on the Spring Boot backend.
- The backend stores the generated summary in the `documents` table in PostgreSQL (a nullable `TEXT` column).
- `GET /api/documents` and `GET /api/documents/{id}` include the `summary` field; documents without a generated summary return `null`.

### Internal API Authentication

- Summary updates require the `X-Internal-Token` HTTP header.
- The backend and the GenAI Worker read the same `GENAI_INTERNAL_TOKEN` environment variable.
- A missing or incorrect token returns HTTP `401 Unauthorized`.
- The endpoint also returns HTTP `404 Not Found` when a correctly authenticated request refers to a nonexistent document.
- Do not expose the shared token in the React or mobile frontend.

### Error Handling and Logging

- Invalid GenAI messages and errors during summarization or backend updates are caught and logged.
- Failed messages are sent to the durable `paperless.genai.failed.queue` for later inspection.
- Critical steps (summarization started, summary generated, summary saved, failure) are logged by document ID; the GenAI Worker does not log the document text or generated summary.
- The failed queue currently requires **manual inspection or replay**. Automatic retries and publisher-confirm-based delivery guarantees are **not implemented**.
- A deliberately malformed message was tested: it was moved from `paperless.genai.queue` to `paperless.genai.failed.queue`, and the failure appeared in the worker logs.

### Smartphone Application

- Created `mobile-app/` using React Native, TypeScript, and Expo.
- Tested the application on a real iPhone through Expo Go.
- The app fetches document information from the Spring Boot REST API.
- The document list displays titles, filenames, and Gemini-generated summaries.
- Documents without summaries display a placeholder message.
- Added loading/error indicators and pull-to-refresh to reload the document list.
- Basic Gemini Markdown markers such as `**bold**` are removed for plain-text display.

### Sprint 5 End-to-End Verification

- Successfully ran `docker compose build` for all five buildable application services.
- Successfully started all nine containers using `docker compose up -d`.
- Uploaded an actual text-based PDF (`Hello_2`, document ID `13`) through the React web frontend.
- Confirmed in worker logs that Gemini generated the summary and the backend saved it.
- Confirmed that the backend returned the stored summary: `The document consists of a single greeting: "**Hello**."`
- Confirmed that the same summary appeared in the iPhone app.
- Tested the summary endpoint without a token (`401`) and with a valid token for a nonexistent document (`404`).
- Verified that `npx tsc --noEmit` completed successfully for the mobile app.
- **Automated backend tests have not yet been rerun as a complete suite after the Sprint 5 changes.** Earlier Sprint 4 verification passed 42 tests with the required local environment variables.

## Project Setup

### Requirements

- Docker Desktop
- Docker Compose
- A Google Gemini API key (for AI summaries)

Java, Maven, and Node.js are not required on the host when running the Docker Compose services. **Node.js and npm are required separately for running the Expo mobile app.**

### Environment Configuration

Create a `.env` file in the project root.

Add the following environment variables:

```env
POSTGRES_PASSWORD=replace_with_your_secure_password
RABBITMQ_PASSWORD=replace_with_your_secure_password
MINIO_PASSWORD=replace_with_your_secure_password
GEMINI_API_KEY=replace_with_your_google_gemini_api_key
GENAI_INTERNAL_TOKEN=replace_with_a_long_random_shared_secret
```

Replace all example values with your own credentials and secrets. Obtain `GEMINI_API_KEY` from Google AI Studio. Use a separate, long, randomly generated secret for `GENAI_INTERNAL_TOKEN`.

Docker Compose passes the required values to PostgreSQL, RabbitMQ, the backend, OCR Worker, and GenAI Worker. Both the backend and GenAI Worker use `GENAI_INTERNAL_TOKEN` to authenticate summary updates.

**Do not commit the `.env` file to Git.** It is excluded using `.gitignore`.

### Run the Application

Open a terminal in the project root and run:

```bash
docker compose up -d --build
```

This command builds and starts nine Docker Compose services:

- PostgreSQL database
- RabbitMQ message broker
- Spring Boot backend
- React frontend served by Nginx
- OCR Worker
- Indexing Worker
- GenAI Worker
- Elasticsearch
- MinIO-compatible object storage (SILO)

Verify that the containers are running:

```bash
docker compose ps
```

### Application URLs

The application will be available at:

- **Frontend:** http://localhost/
- **Documents REST API:** http://localhost/api/documents
- **Categories REST API:** http://localhost/api/categories
- **PDF Upload API:** `POST http://localhost/api/documents/upload`
- **RabbitMQ Management UI:** http://localhost:15672/

The frontend is served by Nginx on port 80. Requests beginning with `/api/` are forwarded to the Spring Boot backend.

The backend is published on port `8080`. **The current development `docker-compose.yml` binds this port to the development computer's Wi-Fi IP (`192.168.0.225`) rather than `127.0.0.1`.** Change the `backend` service's `ports` binding to your own computer's current LAN IP before starting the stack on another machine. To use the backend only on the host computer, change that binding back to `127.0.0.1:8080:8080`. The Nginx-hosted web frontend remains available at `http://localhost/` on the host computer.

The mobile application also contains a development API URL in `mobile-app/App.tsx`; update it to match the host computer's reachable LAN IP and port. The iPhone must be able to access that address on the same trusted local network. An Expo tunnel serves JavaScript bundles but **does not tunnel the Spring Boot backend**.

**Security:** The document-listing API is not protected by end-user login. Only expose the backend on a trusted private network for development, not on the public internet. The internal token protects the summary-update endpoint only.

RabbitMQ uses port 5672 for messaging and port 15672 for its management interface.

PostgreSQL is exposed to the host on port 5433.

### Worker Logs and RabbitMQ Queues

```bash
docker compose logs --tail=30 ocr-worker
docker compose logs --tail=30 indexing-worker
docker compose logs --tail=30 genai-worker
docker exec paperless-rabbitmq rabbitmqctl list_queues name messages_ready messages_unacknowledged
```

The GenAI Worker uses `paperless.genai.queue` and `paperless.genai.failed.queue`. Failed messages are retained for manual investigation; they are not automatically retried.

### Stop the Application

```bash
docker compose down
```

Docker Compose named volumes are retained when using this command. **Do not run `docker compose down -v` unless you deliberately want to delete persisted data.**

## Mobile App Development

The iOS-tested Expo project is located in `mobile-app/` and is **not** started by Docker Compose.

### Prerequisites

- Node.js and npm
- Expo Go installed on an iPhone (or another compatible development device)
- An Expo account if required by Expo Go / Expo CLI
- A running Spring Boot backend reachable from the phone

### Run the Mobile App

From the project root:

```bash
cd mobile-app
npm install
npx expo start
```

Scan the QR code using the device's camera / Expo Go. If local Expo discovery fails, stop the Expo server and try:

```bash
npx expo start --tunnel
```

Expo Go may require signing in to Expo Go and the CLI (`npx expo login`). The iPhone and the computer must be able to reach the backend through the local network even when Expo uses tunnel mode.

### Verify TypeScript

```bash
cd mobile-app
npx tsc --noEmit
```

**Mobile API address:** The development app currently uses `http://192.168.0.225:8080/api/documents` in `mobile-app/App.tsx`. Update this value if the computer's IP address changes. Do not use `localhost` as the backend host on a physical phone.

## Frontend Development

The frontend source code is located in the `frontend/` directory.

For local development, Node.js and npm are required.

### Install Dependencies

```bash
cd frontend
npm install
```

### Start the Development Server

```bash
npm run dev
```

The development frontend is available at:

http://localhost:5173/

The Vite development server forwards `/api` requests to the Spring Boot backend running on port 8080.

### Build the Frontend for Production

```bash
npm run build
```

## Automated Tests

Run all backend tests using the Maven Wrapper.

### Windows

```powershell
.\mvnw.cmd clean verify
```

### Linux/macOS

```bash
./mvnw clean verify
```

The Spring Boot application context test requires PostgreSQL to be running. When running Maven tests locally, configure the following environment variables:

- `POSTGRES_PASSWORD`
- `RABBITMQ_PASSWORD`
- `MINIO_PASSWORD`

These variables can be loaded from the local `.env` file into the terminal environment before running Maven. Docker Compose reads `.env` automatically, but Maven does not.

At the end of Sprint 4, all 42 backend tests passed with the required environment configuration. During Sprint 5, Maven compilation was checked with `-DskipTests`; the complete backend test suite still needs to be rerun before final submission.

Unit tests for services and controllers use Mockito.

### Sprint 3 PDF Upload Tests

Sprint 3 includes automated tests for PDF uploads, including:

- Rejecting non-PDF files
- Rejecting empty PDF files
- Saving valid PDF files using unique filenames
- Publishing OCR requests after successful transactions
- Deleting uploaded PDFs after transaction rollback

**Sprint 3/4 recorded test results:** 42 tests passed, 0 failures, 0 errors, 0 skipped. The full Sprint 5 regression result is still pending.

## Code Coverage

JaCoCo generates an HTML coverage report after running `verify`.

**Report location:**

```text
target/site/jacoco/index.html
```

The latest measured instruction coverage for Sprint 1 is 97%.

## Additional Use Case – Document Categories

Categories are implemented as an additional Sprint 1 use case.

The Category entity stores a unique category name. Documents can optionally reference a category using a many-to-one relationship.

Examples include University, Invoices, and Work.

## Future Development

Sprints 1–4 have been completed. Sprint 5 has a working Gemini summarization pipeline and a tested iPhone application; final regression testing and submission preparation remain.

The remaining development roadmap is:

- **Sprint 5 finishing work:** Regression testing, additional negative-path testing, review of failed-message delivery/retry behavior, and final documentation.
- **Sprint 6:** Integration testing and scheduled XML batch processing.

## Repository

**GitHub:** https://github.com/serkorr/paperless-swen3

**Development branches:**

- Sprint 2: `sprint-2-frontend`
- Sprint 3: `sprint-3-rabbitmq`
- Sprint 4: `sprint-4-ocr-minio-elasticsearch`
- Sprint 5: `sprint-5-genai-mobile`
