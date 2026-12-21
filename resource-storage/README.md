# Resource Storage

Independent Spring Boot service for uploading, processing and delivering images. It builds its own JAR and Docker image. Standalone mode has its own PostgreSQL database and Flyway history. It can run without any Movie services, accounts, or JWT secrets.

From this folder, run `docker compose up --build -d --wait`. The Compose YAML supplies a development database password and a separate operator key. An environment file is optional. The default local port is 8490. If Swagger is enabled, visit [Swagger UI](http://localhost:8490/swagger-ui/index.html).

Use `SPRING_PROFILES_ACTIVE=local`, `dev`, or `prod` in the service environment. The standalone Compose setup defaults to `local`. The `dev` profile stores new image bytes in PostgreSQL. Local and production use the mounted file directory by default. The production profile requires `STORAGE_DB_URL`, which standalone Compose already sets, and defaults Swagger to off. Each profile file lists its database connection, image storage mode, and multipart limits. The 10 MB per-image limit and 82 MB request limit allow batches of up to eight full-size images. `application.yml` selects the default profile and contains shared Spring behavior. See the [profile matrix](../deploy/README.md#spring-profiles) for overrides.

## Feature boundaries

- `features/projectkey` handles project identity, credentials, credential rotation and project retirement.
- `features/storage` handles image uploads, delivery, and soft deletion.
- `shared/domain/BaseUUIDEntity` supplies the UUID, creation timestamp, and deletion flag for projects and image assets. PostgreSQL stores them in `media_projects` and `media_assets`.

## Project access

Open the Resource Storage home page, enter the deployment's operator key, and select **Show projects**. Use **Create project** to issue a key and copy it to the other app's server. The console keeps the operator key in memory until you lock or reload the page.


- Provision a project with `POST /api/v1/admin/media/projects`, header `X-Storage-Admin-Key`, and JSON such as `{"name":"My App"}`. The response contains the generated code, such as `my-app`, and the project key. Store the key securely on that app's server.
- Send `X-Project-Key` to `/api/v1/media/...` for uploads, listing, metadata validation, and deletion. Upload a supported image in the multipart `file` field, or use repeated `files` at `/upload-multiple`. Resolve the returned `/media/{project}/{YYYY-MM}/{id}` path against the storage origin.
- A key grants management of its own project. Treat public image URLs as public content. Rotate or revoke a project key through the operator API.
- File storage writes one JPEG to `{project}/{YYYY-MM}/{id}.jpg` below the mounted directory. Database mode stores the JPEG as Base64 in `media_asset_data`. Back up the database and mount together.

## ShadowMovies integration

The Movie backend authenticates its users and checks permissions before calling Resource Storage with its own project key. The Movie browser receives image URLs. For remote storage, set `MEDIA_MIDDLEWARE_URL` to the service URL and `MEDIA_KEY` to the provisioned project key on the Movie backend. The frontend needs the storage URL for public reads.

The bundled Movie Compose setup runs the same independent Resource Storage binary with a compatibility database connection. The migration keeps the preferred stored variant for each asset, using the large version when available. For an external instance, provision a fresh project and transfer existing assets and references before cutover.

Start Movie against an already running external instance from the Movie repository root after configuring the URL and project credentials in its .env file.

```sh
docker compose --env-file .env -f deploy/docker-compose.yml \
  -f deploy/docker-compose.external-storage.yml up --build -d --wait
```

The storage URL must be reachable from both Movie containers. An address on the host can use host.docker.internal on compatible Docker Desktop installations. Use a service network or HTTPS ingress for a remote deployment.

### Project keys and removing a project

Project responses include `id`, `code`, `name`, `createdAt`, and the current `projectKey` when one is assigned. Operators can fetch a project or update its name at `/api/v1/admin/media/projects/{id}`. The migration discards hashed credentials. The bootstrap key is restored from deployment configuration at startup. Rotate keys for other existing projects to provision replacement credentials.

The project UUID is the primary key. The project code is the first directory segment and the unique ownership field referenced by stored assets. Projects share the service database and have isolated rows. The codes images, metadata, photos, and videos are reserved for legacy storage. Use `DELETE /api/v1/admin/media/projects/{id}` with the project UUID to soft-delete a project. The endpoint returns HTTP 200 with the project record. The project key stops authorizing requests immediately, and the project disappears from the active list. The project record, its code, and its stored assets are retained.

## Key-only API and errors

Send `X-Project-Key` for project-scoped management. Resource Storage selects the project from the active key.

| Operation | Endpoint |
| --- | --- |
| Upload one compressed image | `POST /api/v1/media/upload` |
| Upload a batch with three sizes per image | `POST /api/v1/media/upload-multiple` |
| Get a paginated project list | `GET /api/v1/media` |
| Get metadata for one image | `GET /api/v1/media/{id}` |
| Delete one image | `DELETE /api/v1/media/{id}` |
| Delete the images under the current key | `DELETE /api/v1/media` |

Fetch image bytes from the returned public path. Batch responses include `smallUrl` for the 320 px JPEG, `largeUrl` for the 1600 px JPEG, and `originalUrl` for the original upload. These limits apply to the longest side. `mediumUrl` and `?size=medium` remain aliases for Large. Short query aliases `sm` and `md` select Small and Large. Existing images keep their stored resolution. Upload and metadata responses include the stored byte counts as `smallBytes`, `mediumBytes`, and `originalBytes`. For new images, the corresponding Width and Height fields give the stored pixel dimensions. Each derivative preserves aspect ratio and avoids upscaling. A single upload stores a compressed JPEG. Single uploads can still select `SMALL` for an avatar. Existing one-size images remain readable, and their original URL returns 404 if an original was never retained.

Upload success means the files and metadata were written. Console logs use a bounded asynchronous queue, and project and media operations continue to run transactionally.

Both image deletion endpoints return HTTP 200 and hide the affected assets from reads and listings. Single-image deletion returns the asset metadata. Bulk deletion returns the number deleted in `data.queued` and their metadata in `data.items`. Stored payloads are retained. Project endpoints return the same project fields, including the project UUID in `id`. Only project creation and key rotation include the issued credential in `data.key`.

The project console also manages rotation, revocation, and retirement. Deployment-managed keys, including the bundled Movie key, use the deployment configuration. To provision that key automatically in a standalone Resource Storage deployment, supply the same secret in `STORAGE_BOOTSTRAP_PROJECT_KEY` as Movie uses in `MEDIA_KEY` and keep `MEDIA_PROJECT=movie`.

API failures include `success: false`, a readable `message`, and `data.errorCode`. Validation failures can also include `data.fields` for forms. The persistence layer uses Spring Data JPA. Project bootstrap uses a PostgreSQL upsert.

## Reusing the API error handler

Copy `shared/error`, `shared/constant/HttpErrorCode.java`, `shared/dto/ApiResponse.java`, and `shared/dto/ErrorDetails.java` into another Spring Boot service and update the packages. Keep a single `@RestControllerAdvice` subclass of `ApiErrorHandler`. Override `errorCode` and `errorMessage` to customize codes or localize messages. Movie does this for public English and Khmer responses.

Throw `ApiException` when a feature needs an explicit error code or field details. For example, the batch size check returns HTTP 400 with `VALIDATION_FAILED` and a `files` field message. The handler also covers Spring binding, malformed JSON and multipart requests, data conflicts, and unexpected errors. Use its `write` method for Spring Security responses. `ApiErrorController` applies the same JSON format to servlet error dispatches.
