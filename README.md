# FadeDrop

Share up to 1 MiB (1,048,576 UTF-8 bytes) of text through a link. No account or file upload is involved. The Maven modules use Spring Boot 4.2.0 with Java 25 LTS and Vue 3 with Vite. Each message lives in a private Azure blob. Local development uses Azurite and requires no separate database.

## Run with Docker Compose

Choose one Compose file. Both start Azurite, Spring Boot and Nginx. Open [FadeDrop](http://127.0.0.1:8081) on the Docker host. Set `FADEDROP_PORT` to change the frontend port. For external access, put an HTTPS reverse proxy in front of this loopback address.

### Build from local sources

From the repository root, run

```sh
docker compose up --wait
```

[compose.yaml](compose.yaml) builds both modules from the current checkout using the Docker build cache. It also exposes Azurite on `127.0.0.1:10000` for local development. Set `AZURITE_PORT` to change this port. Stop the stack with `docker compose down`.

### Run the latest GitHub Packages images

Copy [compose.ghcr.yaml](compose.ghcr.yaml) to the Docker host. This file works on its own. Run the same command for the first start and subsequent updates.

```sh
docker compose -f compose.ghcr.yaml up --wait
```

Compose pulls `ghcr.io/sematrix/fadedrop-backend:latest` and `ghcr.io/sematrix/fadedrop-frontend:latest` on each start with `up`. Azurite is accessible only inside the Compose network. Stop the stack with `docker compose -f compose.ghcr.yaml down`.

### Keep stored messages

Both variants mount the named volume `azurite-data` at `/data`. On the same Docker host, keep the same Compose project name when updating or switching between files to reuse the volume. By default, Compose derives the project name from the directory. Avoid `down -v` if you want to keep the messages.

## Build the Docker images

Run both builds from the repository root so Docker can access the parent `pom.xml` and `docker/nginx.conf`.

```sh
docker build -f backend/Dockerfile -t fadedrop-backend .
docker build -f frontend/Dockerfile -t fadedrop-frontend .
```

Docker Compose and the [Docker Publish workflow](.github/workflows/docker-publish.yml) use the same Dockerfiles. On `main`, the workflow publishes both images to GitHub Container Registry with the `latest` and commit SHA tags.

## Develop with IntelliJ IDEA or Maven

Start storage with `docker compose up -d --wait azurite` on the default port. Open [pom.xml](pom.xml) as a Maven project, select JDK 25 and run the **FadeDrop** configuration. It starts both modules. Open [the Vite development server](http://127.0.0.1:5173). Vite proxies API requests to port 8080.

Alternatively, run the following commands in separate terminals with Maven and JDK 25.

```sh
mvn -pl backend spring-boot:run
```

```sh
mvn -pl frontend generate-sources frontend:npm@dev-server
```

Build both modules with `mvn clean package`. Maven installs Node.js locally. The executable Spring Boot JAR is under `backend/target/`. The frontend build is under `frontend/target/dist/` and in the frontend JAR.

## Message lifecycle

All three endpoints expect a single JSON object. Duplicate fields, unknown fields and incorrect JSON types return HTTP 400. For example, `"days": 7` is valid, while `"days": "7"` and `"days": "null"` are rejected.

* **Create** encrypts the text in the browser and sends Base64 ciphertext and the required encryption metadata to `POST /api/messages`. Omit `days` or send `null` for single use. An integer from 1 to 30 allows repeated reads for that many 24-hour periods. Spring and Nginx limit JSON requests to 2 MiB.
* **Share** uses a random UUID v4 as the message ID. The browser sends the UUID in the JSON field `token` to `POST /api/messages/inspect` to get the expiry time and encryption parameters. A preview or inspection leaves the message intact.
* **Create & copy link** also copies the complete link to the clipboard. A notification confirms the copy or explains how to copy manually if the browser blocks clipboard access. The password stays out of the clipboard.
* **Open** calls `POST /api/messages/open` after the reader clicks **Open message**. For single use, the server must successfully delete the blob with its original ETag before returning the content. Only one concurrent request can win. If the connection fails after deletion the message cannot be recovered.
* **Expire** blocks all reads at the deadline, including unread single-use messages at 30 days. The cleanup job runs on startup and every minute. It removes expired blobs on the next successful pass, including after downtime. Copies already saved by a recipient are outside FadeDrop’s control.

## Message API errors

| HTTP status | Meaning |
| --- | --- |
| 400 | Invalid JSON or message data |
| 403 | Missing or invalid access proof |
| 404 | Invalid link, expired or missing message, or a concurrent change to the requested version |
| 406 | The client does not accept a JSON response |
| 413 | The message or request exceeds its size limit |
| 500 | Unexpected internal error |
| 503 | Storage unavailable, including a missing container or a failed storage connection |

For 500 and 503 responses, the backend sends an empty body and a generated `X-Request-Id` header. Use it to find the corresponding log entry. The handler omits the original exception text from its logs.

The storage client uses a two-second connection timeout, five-second I/O timeouts and one retry after 500 ms for retryable failures. Opening a single-use message involves separate requests to check metadata, read content and delete the blob.

## Encryption

The browser encrypts every new message with AES-256-GCM. Use HTTPS or localhost. The browser never falls back to uploading plaintext when Web Crypto is unavailable.

* **Without a password**, the browser generates a new 256-bit random secret for each message. The link format is `#<uuid>.<secret>`. The client sends only the UUID for inspection. Keep the full link private, including copies in chat or browser history. Anyone with the full link can open the message.
* **With a password**, the link contains only `#<uuid>`. The browser derives the secret using PBKDF2-SHA-256 with 600,000 iterations. Send a strong password separately.

HKDF derives a distinct AES key and access proof from the secret. The server stores the ciphertext, salt, IV, key source and a hash of the proof. It checks the proof before deletion. An incorrect password or an incomplete or altered key cannot consume a single-use message.

## Run the unit test

Run the following command from the project root with Maven and JDK 25, locally or in a GitHub Actions step.

```sh
mvn -B -pl backend -DfailIfNoTests=true test
```

The test checks that a message is valid just before its deadline and expired at the deadline. It runs without Docker, Azurite or credentials. Maven fails if it finds no tests.

## Deploy with Azure Blob Storage

Use HTTPS and a dedicated storage account. [The ARM template](deploy/storage.json) creates an account for the resource group, disables public blob access, blob and container soft delete, versioning, change feed and point-in-time restore. It creates no backup jobs. Use a new resource group dedicated to FadeDrop. Verify that external policies do not add backups, snapshots, retention locks or replication to other accounts. See the [Azure Blob service settings](https://learn.microsoft.com/en-us/azure/templates/microsoft.storage/2023-05-01/storageaccounts/blobservices).

```sh
az deployment group create --resource-group <new-fadedrop-group> --template-file deploy/storage.json
```

Provide the Azure HTTPS connection string to the backend as the secret `AZURE_STORAGE_CONNECTION_STRING` in your production deployment. The local Compose file supplies emulator credentials explicitly. The backend creates the private container `fadedrop-messages` by default. Override its name with `FADEDROP_CONTAINER`. Avoid logging request or response bodies. Serve the frontend at the public HTTPS origin that recipients will use.
