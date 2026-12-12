# Angular and Spring file upload

This project is a small file upload app with an Angular 22 frontend and a Spring Boot 4 backend.

## Requirements

- Java 27
- Node.js 24.15+ or 26 and npm
- Maven 3.10.0 (or use `./mvnw`)

## Run locally

Run the whole app with one command from any directory:

```sh
./start.sh
```

Open <http://localhost:8080>. The script installs the locked frontend dependencies, builds the Angular app and WAR, then starts Spring Boot. It accepts the same extra arguments as `java -jar`.

For frontend development with live reload, start the backend with `./mvnw spring-boot:run`, then run `cd webapp && npm ci && npm start` in another terminal. Open <http://localhost:4200>; the dev server proxies `/api` to port 8080.

To build the Angular frontend into Spring's static resources and package the executable WAR:

```sh
cd webapp && npm run build
cd .. && ./mvnw clean package
```

The built WAR serves the frontend and API from the same origin. The app clears the upload directory whenever the backend starts.

## Run in Docker

Build and run the single-container app:

```sh
docker build -t file-upload-app .
docker run --rm -p 8080:8080 file-upload-app
```

Then open <http://localhost:8080>. This image builds the frontend and backend together and runs the app as a non-root user.

## API

- `POST /api/files`: upload a multipart field named `file`; returns `201` and a resource such as `{ "name": "example.txt", "downloadUrl": "/api/files/example.txt" }`.
- `GET /api/files`: returns the available files as a JSON array of resource objects with `name` and `downloadUrl` fields.
- `GET /api/files/{name}`: downloads the named file as an attachment.

Files larger than 128 KB and invalid uploads return JSON problem details. Missing files return `404`.

## Checks

```sh
cd webapp && npm test
cd webapp && npm run e2e
cd .. && ./mvnw verify
```

The browser test starts the backend and Angular development server automatically. Install the Playwright Chromium browser once with `cd webapp && npx playwright install chromium`.
