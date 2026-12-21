import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { readFileSync, statSync } from "node:fs";
import { setTimeout as delay } from "node:timers/promises";

import { loadVerificationEnvironment } from "./verification-environment.mjs";

const credentials = loadVerificationEnvironment();
assert.equal(
  process.env.COMPOSE_PROJECT_NAME,
  "movie-verification",
  "Use the isolated verification stack",
);
const jpg = (path) =>
  (process.env.MOVIE_STORAGE || "backend/storage") +
  path.slice("/media".length) +
  ".jpg";
const front = "http://localhost:" + (process.env.FRONTEND_PORT || "3300");
const backend = "http://localhost:" + (process.env.BACKEND_PORT || "8381");
const media = "http://localhost:" + (process.env.MEDIA_PORT || "8390");
const mediaApi = "/api/v1/media";
const suffix = Date.now();
const fixture = (name) => readFileSync("tests/fixtures/images/" + name);
const video = readFileSync("tests/fixtures/sample.mp4");
let authorization;
let accessExpiresAt = 0;
let adminCookie;
const cleanup = [];
const stages = [];
const compose = (...args) =>
  execFileSync("deploy/scripts/compose.sh", args, {
    encoding: "utf8",
    stdio: ["ignore", "pipe", "pipe"],
  });

const sql = (statement) =>
  compose(
    "exec",
    "-T",
    "postgres",
    "psql",
    "-U",
    "movie",
    "-d",
    "movie",
    "-v",
    "ON_ERROR_STOP=1",
    "-tA",
    "-c",
    statement,
  ).trim();

async function request(
  url,
  code,
  { method = "GET", headers = {}, body, admin = false } = {},
) {
  const requestHeaders = new Headers(headers);
  if (admin) {
    if (adminCookie && Date.now() + 5000 >= accessExpiresAt) {
      const refresh = await fetch(front + "/api/v1/auth/refresh", {
        method: "POST",
        headers: { Cookie: adminCookie, "X-Requested-With": "ShadowMovies" },
      });
      assert.equal(refresh.status, 200);
      const { data } = await refresh.json();
      authorization = "Bearer " + data.accessToken;
      accessExpiresAt = Date.now() + data.expiresIn * 1000;
      adminCookie = refresh.headers.get("set-cookie").split(";")[0];
    }
    requestHeaders.set("Authorization", authorization);
  }
  if (
    body &&
    typeof body === "object" &&
    !(body instanceof FormData) &&
    !Buffer.isBuffer(body)
  ) {
    body = JSON.stringify(body);
    requestHeaders.set("Content-Type", "application/json");
  }
  const response = await fetch(url, {
    method,
    headers: requestHeaders,
    body,
    redirect: "manual",
    signal: AbortSignal.timeout(15000),
  });
  assert.ok(
    [code].flat().includes(response.status),
    method + " " + url + " returned " + response.status + ", expected " + code,
  );
  return response;
}

async function json(url, code, options) {
  const result = await (await request(url, code, options)).json();
  if (!new URL(url).pathname.startsWith("/api/v1/")) return result;
  assert.ok(
    Object.hasOwn(result, "data"),
    "versioned API must return an envelope",
  );
  return result.data;
}
async function stage(name, run) {
  await run();
  stages.push(name);
  console.log("PASS " + name);
}

async function waitUntil(predicate, message, tries = 25) {
  for (let attempt = 0; attempt < tries; attempt++) {
    if (await predicate()) return;
    await delay(1200);
  }
  assert.fail(message);
}

async function main() {
  await stage("1. Docker health and startup logs", async () => {
    for (const name of [
      "redis",
      "postgres",
      "media-storage",
      "backend",
      "frontend",
    ]) {
      const id = compose("ps", "-q", name).trim();
      assert.ok(id, name + " container is absent");
      const state = JSON.parse(
        execFileSync("docker", ["inspect", id], { encoding: "utf8" }),
      )[0];
      assert.equal(state.State.Status, "running", name);
      assert.equal(state.State.Health.Status, "healthy", name);
      assert.equal(state.RestartCount, 0, name + " restart count");
    }
    assert.doesNotMatch(
      compose("logs", "--no-color"),
      /APPLICATION FAILED TO START|UnhandledPromiseRejection|FATAL:|Error starting ApplicationContext|Connection refused/i,
    );
    await request(backend + "/actuator/health", 200);
    await request(media + "/actuator/health", 200);
    const forbidden = await request(media + "/api/v1/media", 403);
    assert.equal((await forbidden.json()).data.errorCode, "FORBIDDEN");
    await request(front + "/internal/media/references", [401, 403, 404], {
      method: "POST",
      body: { path: "/media/example" },
    });
    await request(backend + "/api/movies/home", [401, 403, 404]);
  });

  await stage(
    "2. PostgreSQL migrations, legacy archive and seed data",
    async () => {
      assert.equal(
        sql(
          "SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_name IN ('users','categories','movies','media_projects','media_assets','media_asset_data','flyway_schema_history','video_providers','movie_video_sources','video_provider_health','video_playback_events','legacy_video_sources')",
        ),
        "12",
      );
      assert.equal(
        sql(
          "SELECT string_agg(version, ',' ORDER BY installed_rank) FROM flyway_schema_history WHERE success",
        ),
        "1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26,27,28",
      );
      assert.equal(
        sql(
          "SELECT count(*) FROM information_schema.columns WHERE table_name='movies' AND column_name IN ('youtube','local_video','trailer','primary_source')",
        ),
        "0",
      );
      assert.equal(
        sql(
          "SELECT string_agg(provider_code, ',' ORDER BY priority) FROM video_providers",
        ),
        "DAILYMOTION,RUMBLE,PEERTUBE",
      );
      assert.ok(
        Number(
          sql("SELECT count(*) FROM users WHERE role='ADMIN' AND enabled"),
        ) >= 1,
      );
      assert.ok(Number(sql("SELECT count(*) FROM genres")) >= 5);
      assert.ok(Number(sql("SELECT count(*) FROM ads")) >= 3);
      assert.equal(
        sql("SELECT count(*) FROM movies WHERE needs_video_migration"),
        sql("SELECT count(*) FROM legacy_video_sources"),
      );
    },
  );

  await stage(
    "3. JWT login, write protection and role enforcement",
    async () => {
      const authenticated = await request(front + "/api/v1/auth/login", 200, {
        method: "POST",
        headers: { "X-Requested-With": "ShadowMovies" },
        body: {
          email: process.env.APP_ADMIN_EMAIL,
          password: credentials.adminPassword,
        },
      });
      const { data: response } = await authenticated.json();
      assert.equal(response.user.role, "ADMIN");
      assert.match(response.accessToken, /^[\w-]+\.[\w-]+\.[\w-]+$/);
      authorization = "Bearer " + response.accessToken;
      adminCookie = authenticated.headers.get("set-cookie").split(";")[0];
      accessExpiresAt = Date.now() + response.expiresIn * 1000;
      for (const name of ["movies", "ads", "users", "genres"]) {
        for (const method of ["POST", "PUT", "DELETE"]) {
          await request(
            backend + "/api/v1/admin/" + name + (method === "POST" ? "" : "/1"),
            [401, 403],
            { method },
          );
        }
      }
      const deniedUpload = new FormData();
      deniedUpload.set("file", new Blob([fixture("poster.png")]), "denied.png");
      await request(media + mediaApi + "/upload", [401, 403], {
        method: "POST",
        body: deniedUpload,
      });
      const email = "editor-" + suffix + "@movie.local";
      const password = "integration-" + suffix;
      const user = await json(backend + "/api/v1/admin/users", 201, {
        method: "POST",
        admin: true,
        body: {
          email,
          password,
          role: "EDITOR",
          displayName: "Integration editor",
        },
      });
      cleanup.push(() =>
        request(backend + "/api/v1/admin/users/" + user.id, [200, 404], {
          method: "DELETE",
          admin: true,
        }),
      );
      const editor = await json(backend + "/api/v1/auth/login", 200, {
        method: "POST",
        headers: { "X-Requested-With": "ShadowMovies" },
        body: { email, password },
      });
      const headers = { Authorization: "Bearer " + editor.accessToken };
      await request(backend + "/api/v1/admin/movies/all", 200, {
        method: "POST",
        headers,
        body: {},
      });
      await request(backend + "/api/v1/admin/users/all", 403, {
        method: "POST",
        headers,
        body: {},
      });
      await request(backend + "/api/v1/admin/users/" + user.id, 200, {
        method: "PUT",
        admin: true,
        body: { status: "INACTIVE" },
      });
      await request(backend + "/api/v1/admin/movies/all", 401, {
        method: "POST",
        headers,
        body: {},
      });
      const rolePath = backend + "/api/v1/admin/roles";
      const role = await json(rolePath, 201, {
        method: "POST",
        admin: true,
        body: { code: "VERIFY_" + suffix, name: "Verification" },
      });
      assert.match(role.id, /^[0-9a-f-]{36}$/);
      const updatedRole = await json(rolePath + "/" + role.id, 200, {
        method: "PUT",
        admin: true,
        body: { name: "Updated verification" },
      });
      const deletedRole = await json(rolePath + "/" + role.id, 200, {
        method: "DELETE",
        admin: true,
      });
      assert.equal(deletedRole.id, updatedRole.id);
      assert.equal(deletedRole.name, "Updated verification");
    },
  );

  const upload = async (name, via = front, headers = {}) => {
    const form = new FormData();
    form.set("file", new Blob([fixture(name)]), name);
    return json(via + mediaApi + "/upload", 201, {
      method: "POST",
      admin: true,
      body: form,
      headers,
    });
  };
  let poster, banner, thumbnail, adImage, shared;
  await stage(
    "4. Spring media: JPEG variants, scoped project keys, pagination, and validation",
    async () => {
      poster = (await upload("poster.png")).path;
      banner = (await upload("banner.webp")).path;
      thumbnail = (await upload("thumbnail.jpg")).path;
      adImage = (await upload("advertisement.png")).path;
      shared = (await upload("transparent.png")).path;
      for (const path of [poster, banner, thumbnail, adImage, shared]) {
        assert.match(path, /^\/media\/movie\/\d{4}-\d{2}\/[0-9a-f-]{36}$/);
        const decoded = readFileSync(jpg(path));
        assert.deepEqual([...decoded.subarray(0, 3)], [255, 216, 255]);
        for (const base of [media, front]) {
          const response = await request(base + path, 200, {
            headers: { Origin: process.env.PUBLIC_SITE_URL || front },
          });
          assert.equal(response.headers.get("content-type"), "image/jpeg");
          assert.equal(
            response.headers.get("x-content-type-options"),
            "nosniff",
          );
          assert.deepEqual(Buffer.from(await response.arrayBuffer()), decoded);
          const etag = response.headers.get("etag");
          assert.ok(etag);
          await request(base + path, 304, {
            headers: { "If-None-Match": etag },
          });
          await request(base + path, 200, { method: "HEAD" });
        }
      }
      const small = await request(front + poster + "?size=small", 200);
      assert.deepEqual(
        Buffer.from(await small.arrayBuffer()),
        readFileSync(jpg(poster)),
      );
      // rejections
      const bad = async (blob, code, headers) => {
        const form = new FormData();
        form.set("file", blob, "x");
        await request(front + mediaApi + "/upload", code, {
          method: "POST",
          admin: !headers,
          body: form,
          headers,
        });
      };
      await bad(new Blob([video]), 415);
      await bad(new Blob(["not an image"]), 415);
      const uploadLimit = 10 * 1024 * 1024;
      const paddedPoster = (size) => {
        const posterBytes = fixture("poster.png");
        return new Blob(
          [posterBytes, Buffer.alloc(size - posterBytes.length)],
          {
            type: "image/png",
          },
        );
      };

      const atLimit = new FormData();
      atLimit.set("file", paddedPoster(uploadLimit), "at-limit.png");
      const boundaryAsset = await json(front + mediaApi + "/upload", 201, {
        method: "POST",
        admin: true,
        body: atLimit,
      });
      cleanup.push(() =>
        request(front + mediaApi + "/" + boundaryAsset.id, [200, 404], {
          method: "DELETE",
          admin: true,
        }),
      );

      for (const base of [front, media]) {
        const tooLarge = new FormData();
        tooLarge.set("file", paddedPoster(uploadLimit + 1), "over-limit.png");
        const rejected = await request(base + mediaApi + "/upload", 413, {
          method: "POST",
          admin: base === front,
          headers:
            base === media ? { "X-Project-Key": credentials.mediaKey } : {},
          body: tooLarge,
        });
        assert.equal(
          (await rejected.json()).data.errorCode,
          "UPLOAD_TOO_LARGE",
        );
      }
      const keyOnly = front + "/api/v1/media";
      const dynamic = new FormData();
      dynamic.set("file", new Blob([fixture("poster.png")]), "poster.png");
      const dynamicImage = await json(keyOnly + "/upload", 201, {
        method: "POST",
        admin: true,
        body: dynamic,
      });
      assert.match(
        dynamicImage.path,
        /^\/media\/movie\/\d{4}-\d{2}\/[0-9a-f-]{36}$/,
      );
      const dynamicList = await json(keyOnly + "/all", 200, {
        method: "POST",
        admin: true,
        body: { search: dynamicImage.id },
      });
      assert.ok(
        dynamicList.content.some((item) => item.id === dynamicImage.id),
      );

      const invalid = new FormData();
      invalid.set("variants", "SMALL");
      const rejected = await request(keyOnly + "/upload", 400, {
        method: "POST",
        admin: true,
        body: invalid,
      });
      assert.match(rejected.headers.get("cache-control"), /no-store/);
      const failure = await rejected.json();
      assert.equal(failure.success, false);
      assert.equal(failure.data.errorCode, "VALIDATION_FAILED");
      assert.equal(typeof failure.data.fields.file, "string");
      const auditSearch = await json(
        front + "/api/v1/admin/audit-logs/all",
        200,
        {
          method: "POST",
          admin: true,
          body: { search: "movie" },
        },
      );
      assert.ok(Array.isArray(auditSearch.content));
      const wrongMethod = await request(keyOnly + "/all", 405, {
        method: "PUT",
        admin: true,
      });
      assert.match(wrongMethod.headers.get("allow"), /POST/);
      assert.equal(
        (await wrongMethod.json()).data.errorCode,
        "METHOD_NOT_ALLOWED",
      );
      await request(keyOnly + "/" + dynamicImage.id, 200, {
        method: "DELETE",
        admin: true,
      });
      await bad(new Blob([fixture("poster.png")]), 401, {});
      await request(
        media + "/media/videos/00000000-0000-4000-8000-000000000000.mp4",
        404,
      );
      await request(
        front + "/media/movie/2026-12/..%2f..%2fmetadata",
        [400, 404],
      );
      await request(media + "/internal/metrics", [401, 403, 404]);
      const assets = await json(front + mediaApi + "/all", 200, {
        method: "POST",
        admin: true,
        body: {},
      });
      assert.ok(assets.totalElements >= 5);
      const projects = media + "/api/v1/admin/media/projects";
      const operator = { "X-Storage-Admin-Key": credentials.storageAdminKey };
      await request(projects, 403, { admin: true });
      const created = await json(projects, 201, {
        method: "POST",
        headers: operator,
        body: { name: "Verify " + suffix },
      });
      const project = created.code;
      assert.equal(project, "verify-" + suffix);
      const matching = await json(
        projects + "?search=" + project + "&active=true",
        200,
        { headers: operator },
      );
      assert.deepEqual(
        matching.map((item) => item.code),
        [project],
      );
      assert.match(created.id, /^[0-9a-f-]{36}$/);
      assert.equal(Object.hasOwn(created, "keyId"), false);
      let headers = { "X-Project-Key": created.projectKey };
      const api = media + mediaApi;
      const batch = new FormData();
      batch.append("files", paddedPoster(6 * 1024 * 1024), "first.png");
      batch.append("files", paddedPoster(6 * 1024 * 1024), "second.png");
      const uploaded = await json(api + "/upload-multiple", 201, {
        method: "POST",
        headers,
        body: batch,
      });
      assert.equal(uploaded.length, 2);
      assert.equal(uploaded[0].smallUrl, uploaded[0].path + "?size=small");
      assert.equal(uploaded[0].largeUrl, uploaded[0].path + "?size=large");
      assert.equal(
        uploaded[0].originalUrl,
        uploaded[0].path + "?size=original",
      );
      const [smallImage, largeImage, originalImage] = await Promise.all(
        [
          uploaded[0].smallUrl,
          uploaded[0].largeUrl,
          uploaded[0].originalUrl,
        ].map((imagePath) => request(front + imagePath, 200)),
      );
      assert.equal(smallImage.headers.get("content-type"), "image/jpeg");
      assert.equal(largeImage.headers.get("content-type"), "image/jpeg");
      assert.notEqual(
        smallImage.headers.get("etag"),
        largeImage.headers.get("etag"),
      );
      assert.equal(originalImage.headers.get("content-type"), "image/png");
      assert.deepEqual(
        Buffer.from(await originalImage.arrayBuffer()),
        Buffer.from(await paddedPoster(6 * 1024 * 1024).arrayBuffer()),
      );
      const page = await json(api + "?pageSize=1", 200, { headers });
      assert.equal(page.content.length, 1);
      assert.equal(page.totalElements, 2);
      await request(front + mediaApi + "/all", [401, 403], {
        method: "POST",
        headers,
        body: {},
      });
      const movieImages = await json(media + mediaApi, 200, {
        headers: { "X-Project-Key": credentials.mediaKey },
      });
      assert.ok(page.content.every((image) => image.project === project));
      assert.ok(
        movieImages.content.length > 0 &&
          movieImages.content.every((image) => image.project === "movie"),
      );
      await request(media + mediaApi, 403, { admin: true });
      await request(front + "/api/v1/media/" + project + "/all", 404, {
        method: "POST",
        admin: true,
        body: {},
      });
      const rotated = await json(projects + "/" + created.id, 200, {
        method: "PUT",
        headers: operator,
        body: { name: created.name, regenerateKey: true },
      });
      assert.equal(rotated.code, project);
      assert.equal(rotated.id, created.id);
      assert.notEqual(rotated.projectKey, created.projectKey);
      await request(api, [401, 403], { headers });
      headers = { "X-Project-Key": rotated.projectKey };
      const deletedAsset = await json(api + "/" + uploaded[0].id, 200, {
        method: "DELETE",
        headers,
      });
      assert.equal(deletedAsset.path, uploaded[0].path);
      assert.equal(deletedAsset.filename, "first.png");
      const job = await json(api, 200, { method: "DELETE", headers });
      assert.equal(job.queued, 1);
      assert.equal(job.items[0].id, uploaded[1].id);
      await waitUntil(
        async () =>
          (await fetch(front + uploaded[0].path)).status === 404 &&
          (await fetch(front + uploaded[1].path)).status === 404,
        "Project images were not deleted",
      );
      await request(projects + "/" + created.id, 200, {
        method: "PUT",
        headers: operator,
        body: { name: created.name, revokeKey: true },
      });
    },
  );

  let movie;
  let providers;
  const originalOrigins = [];
  await stage(
    "5. Providers, sources, validation, SSRF guards, ordering and publication",
    async () => {
      providers = await json(backend + "/api/v1/admin/providers", 200, {
        admin: true,
      });
      assert.deepEqual(
        providers.map((p) => p.provider_code),
        ["DAILYMOTION", "RUMBLE", "PEERTUBE"],
      );
      assert.ok(
        JSON.stringify(providers).indexOf("secret") === -1,
        "no secrets in provider responses",
      );
      const byCode = Object.fromEntries(
        providers.map((p) => [p.provider_code, p]),
      );
      originalOrigins.push(...(byCode.PEERTUBE.allowed_origins || []));
      cleanup.push(() =>
        request(
          backend + "/api/v1/admin/providers/" + byCode.PEERTUBE.id,
          200,
          {
            method: "PUT",
            admin: true,
            body: { allowed_origins: originalOrigins },
          },
        ),
      );
      const origin = "https://peertube.verify-" + suffix + ".example.org";
      for (const bad of [
        "http://peertube.example.org",
        "https://127.0.0.1",
        "https://localhost",
        "https://10.0.0.1",
        "https://intranet.local",
        "https://u:p@peertube.example.org",
      ]) {
        await request(
          backend + "/api/v1/admin/providers/" + byCode.PEERTUBE.id,
          400,
          { method: "PUT", admin: true, body: { allowed_origins: [bad] } },
        );
      }
      await request(
        backend + "/api/v1/admin/providers/" + byCode.DAILYMOTION.id,
        400,
        { method: "PUT", admin: true, body: { allowed_origins: [origin] } },
      );
      await request(
        backend + "/api/v1/admin/providers/" + byCode.PEERTUBE.id,
        200,
        {
          method: "PUT",
          admin: true,
          body: { allowed_origins: [...originalOrigins, origin] },
        },
      );
      await request(
        backend + "/api/v1/admin/providers/" + byCode.RUMBLE.id,
        400,
        { method: "PUT", admin: true, body: { priority: 0 } },
      );

      const payload = {
        title: "Verify movie " + suffix,
        title_km: "ភាពយន្តសាកល្បង " + suffix,
        synopsis_km: "មាតិកាភាពយន្តសម្រាប់ផ្ទៀងផ្ទាត់។",
        synopsis: "A temporary integration test movie.",
        release_year: 2026,
        rating: 9.1,
        genre_id: null,
        featured: true,
        trending: true,
        published: false,
        poster,
        backdrop: banner,
        thumbnail,
      };
      await request(backend + "/api/v1/admin/movies", 400, {
        method: "POST",
        admin: true,
        body: { ...payload, published: true },
      });
      await request(backend + "/api/v1/admin/movies", 400, {
        method: "POST",
        admin: true,
        body: {
          ...payload,
          poster: poster.replace("/movie/", "/other-project/"),
        },
      });
      await request(backend + "/api/v1/admin/movies", 400, {
        method: "POST",
        admin: true,
        body: {
          ...payload,
          poster: poster.replace(
            /[^/]+$/,
            "00000000-0000-4000-8000-000000000000",
          ),
        },
      });
      await request(backend + "/api/v1/admin/movies", 400, {
        method: "POST",
        admin: true,
        body: { ...payload, poster: "/etc/passwd" },
      });
      movie = await json(backend + "/api/v1/admin/movies", 201, {
        method: "POST",
        admin: true,
        body: payload,
      });
      cleanup.push(() =>
        request(backend + "/api/v1/admin/movies/" + movie.id, [200, 404], {
          method: "DELETE",
          admin: true,
        }),
      );
      assert.equal(movie.thumbnail, thumbnail);
      assert.equal(
        sql(
          "SELECT count(*) FROM media_assets WHERE decoded_bytes > 0 AND path IN (SELECT unnest(ARRAY[poster,backdrop,thumbnail]) FROM movies WHERE id=" +
            movie.id +
            ")",
        ),
        "3",
      );
      const movieList = backend + "/api/v1/admin/movies/all";
      const first = await json(movieList, 200, {
        method: "POST",
        admin: true,
        body: {
          search: payload.title,
          status: "DRAFT",
          pageNo: 1,
          pageSize: 1,
          sortBy: "title",
          sortDirection: "ASC",
        },
      });
      assert.equal(first.pageNo, 1);
      assert.equal(first.pageSize, 1);
      assert.deepEqual(
        first.content.map((item) => item.id),
        [movie.id],
      );
      const filtered = await json(movieList, 200, {
        method: "POST",
        admin: true,
        body: { search: payload.title, status: "PUBLISHED" },
      });
      assert.equal(filtered.totalElements, 0);
      const invalidPaging = await json(movieList, 400, {
        method: "POST",
        admin: true,
        body: { pageNo: 0 },
      });
      assert.equal(invalidPaging.errorCode, "VALIDATION_FAILED");
      const audit = await json(backend + "/api/v1/admin/audit-logs/all", 200, {
        method: "POST",
        admin: true,
        body: { pageSize: 100 },
      });
      assert.ok(
        audit.content.some(
          (entry) => entry.action === "CREATE" && entry.entityType === "MOVIE",
        ),
      );
      await request(backend + "/api/v1/movies/" + movie.id, 404);
      await request(backend + "/api/v1/admin/movies/" + movie.id, 400, {
        method: "PUT",
        admin: true,
        body: { ...payload, published: true },
      });

      const base = backend + "/api/v1/admin/movies/" + movie.id + "/sources";
      const dm = await json(base, 201, {
        method: "POST",
        admin: true,
        body: {
          provider: "DAILYMOTION",
          url: "https://www.dailymotion.com/video/x8abcde_title",
        },
      });
      assert.equal(
        dm.embed_url,
        "https://www.dailymotion.com/embed/video/x8abcde",
      );
      assert.equal(dm.priority, 1);
      const rumble = await json(base, 201, {
        method: "POST",
        admin: true,
        body: { provider: "RUMBLE", url: "https://rumble.com/embed/v5abc12/" },
      });
      const uuid = "52a10666-3a18-4e73-93da-e8d3c12c305a";
      const peer = await json(base, 201, {
        method: "POST",
        admin: true,
        body: {
          provider: "PEERTUBE",
          url: origin + "/w/" + uuid,
          display_name: "Backup",
        },
      });
      assert.equal(peer.embed_url, origin + "/videos/embed/" + uuid);
      await request(base, 409, {
        method: "POST",
        admin: true,
        body: { provider: "DAILYMOTION", url: "x8abcde" },
      });
      for (const body of [
        {
          provider: "YOUTUBE",
          url: "https://www.youtube.com/watch?v=aqz-KE-bpKQ",
        },
        { provider: "LOCAL_STORAGE", url: poster },
        {
          provider: "DAILYMOTION",
          url: '<iframe src="https://www.dailymotion.com/embed/video/x8abcde"></iframe>',
        },
        {
          provider: "DAILYMOTION",
          url: "https://dailymotion.com.evil.example/video/x8abcde",
        },
        { provider: "RUMBLE", url: "https://rumble.com/v5abc12-page.html" },
        { provider: "PEERTUBE", url: "https://other.example.org/w/" + uuid },
        { provider: "PEERTUBE", url: "http://127.0.0.1/w/" + uuid },
        { provider: "PEERTUBE", url: "https://169.254.169.254/w/" + uuid },
        { provider: "DAILYMOTION", url: "x9zzzzz", priority: 0 },
      ]) {
        await request(base, 400, {
          method: "POST",
          admin: true,
          body: { ...body, url: body.url },
        });
      }
      const checked = await json(
        backend + "/api/v1/admin/sources/validate",
        200,
        {
          method: "POST",
          admin: true,
          body: { provider: "RUMBLE", url: "v5abc12" },
        },
      );
      assert.equal(checked.embed_url, "https://rumble.com/embed/v5abc12/");
      await request(backend + "/api/v1/admin/sources/validate", 400, {
        method: "POST",
        admin: true,
        body: { provider: "VIMEO", url: "x" },
      });

      const resetHealth = () =>
        sql(
          "UPDATE video_provider_health SET health_status='UNKNOWN', failure_count=0",
        );
      resetHealth();
      cleanup.push(async () => resetHealth());
      await request(backend + "/api/v1/admin/movies/" + movie.id, 200, {
        method: "PUT",
        admin: true,
        body: { ...payload, published: true },
      });
      let publicSources = await json(
        front + "/api/v1/movies/" + movie.id + "/sources",
        200,
      );
      assert.deepEqual(
        publicSources.sources.map((s) => s.provider),
        ["DAILYMOTION", "RUMBLE", "PEERTUBE"],
      );
      assert.ok(publicSources.config.readinessTimeoutMs >= 2000);
      await request(base + "/" + peer.id, 200, {
        method: "PUT",
        admin: true,
        body: { priority: 1 },
      });
      await request(base + "/" + dm.id, 200, {
        method: "PUT",
        admin: true,
        body: { enabled: false },
      });
      resetHealth();
      publicSources = await json(
        front + "/api/v1/movies/" + movie.id + "/sources",
        200,
      );
      assert.deepEqual(
        publicSources.sources.map((s) => s.provider),
        ["PEERTUBE", "RUMBLE"],
      );
      assert.equal(publicSources.sources[0].display_name, "Backup");
      await request(base + "/" + dm.id, 200, {
        method: "PUT",
        admin: true,
        body: { enabled: true, priority: 1 },
      });
      sql(
        "UPDATE video_provider_health SET health_status='DOWN', failure_count=3 WHERE provider_id=" +
          byCode.DAILYMOTION.id,
      );
      assert.equal(
        (
          await json(front + "/api/v1/movies/" + movie.id + "/sources", 200)
        ).sources.at(-1).provider,
        "DAILYMOTION",
        "a provider that is DOWN is tried last",
      );
      resetHealth();
      await request(base + "/" + peer.id, 200, {
        method: "PUT",
        admin: true,
        body: { priority: 3 },
      });
      await request(
        backend + "/api/v1/admin/providers/" + byCode.RUMBLE.id,
        200,
        { method: "PUT", admin: true, body: { enabled: false } },
      );
      assert.deepEqual(
        (
          await json(front + "/api/v1/movies/" + movie.id + "/sources", 200)
        ).sources.map((s) => s.provider),
        ["DAILYMOTION", "PEERTUBE"],
      );
      await request(
        backend + "/api/v1/admin/providers/" + byCode.RUMBLE.id,
        200,
        { method: "PUT", admin: true, body: { enabled: true } },
      );
      // playback events
      const event = (body) =>
        request(front + "/api/v1/playback/events", body.expect, {
          method: "POST",
          body: body.value,
        });
      await event({
        expect: 200,
        value: { movie_id: movie.id, source_id: dm.id, event_type: "ready" },
      });
      await event({
        expect: 200,
        value: {
          movie_id: movie.id,
          source_id: dm.id,
          event_type: "error",
          error_code: "init_timeout",
        },
      });
      await event({
        expect: 400,
        value: { movie_id: movie.id, event_type: "nonsense" },
      });
      await event({
        expect: 400,
        value: {
          movie_id: movie.id,
          event_type: "error",
          error_code: "invalid code with spaces",
        },
      });
      await event({
        expect: 404,
        value: { movie_id: 999999999, event_type: "ready" },
      });
      assert.equal(
        sql(
          "SELECT count(*) FROM video_playback_events WHERE movie_id=" +
            movie.id,
        ),
        "2",
      );
      assert.notEqual(
        sql(
          "SELECT last_success_at FROM movie_video_sources WHERE id=" + dm.id,
        ),
        "",
      );
      // role enforcement on providers and health
      const tested = await json(
        backend + "/api/v1/admin/providers/" + byCode.DAILYMOTION.id + "/test",
        200,
        { method: "POST", admin: true },
      );
      assert.equal(typeof tested.ok, "boolean");
      const health = await json(
        backend + "/api/v1/admin/providers/health",
        200,
        { admin: true },
      );
      assert.equal(health.length, 3);
      // public list API never carries image bytes
      const listing = await request(front + "/api/v1/movies/home", 200);
      const text = await listing.text();
      assert.ok(
        text.length < 20000 && !/base64,|data:image/i.test(text),
        "movie APIs must contain URLs only",
      );
      const detail = await json(front + "/api/v1/movies/" + movie.id, 200);
      assert.equal(detail.poster, poster);
      assert.equal(detail.source_count, 3);
      assert.ok(!("youtube" in detail) && !("local_video" in detail));
      assert.deepEqual(
        (
          await json(
            backend +
              "/api/v1/movies?" +
              new URLSearchParams({ q: payload.title, sort: "rating" }),
            200,
          )
        ).map(({ id }) => id),
        [movie.id],
      );
    },
  );

  await stage(
    "6. Public ad controls, three placements, impressions and clicks",
    async () => {
      const settingsUrl = backend + "/api/v1/admin/ads/settings";
      const original = await json(settingsUrl, 200, { admin: true });
      cleanup.push(() =>
        request(settingsUrl, 200, {
          method: "PUT",
          admin: true,
          body: original,
        }),
      );
      await request(settingsUrl, 200, {
        method: "PUT",
        admin: true,
        body: { enabled: true },
      });
      const ads = [];
      for (const placement of ["header", "sidebar", "inline"]) {
        const body = {
          title: "Verify " + placement,
          slot_id: "verify-" + suffix + "-" + placement,
          placement,
          target_url: "https://example.com/",
          banner: placement === "inline" ? shared : adImage,
          enabled: true,
        };
        const ad = await json(backend + "/api/v1/admin/ads", 201, {
          method: "POST",
          admin: true,
          body,
        });
        cleanup.push(() =>
          request(backend + "/api/v1/admin/ads/" + ad.id, [200, 404], {
            method: "DELETE",
            admin: true,
          }),
        );
        await request(backend + "/api/v1/admin/ads/" + ad.id, 200, {
          method: "PUT",
          admin: true,
          body: { ...body, title: body.title + " edited" },
        });
        for (const event of ["impression", "click"])
          await request(front + "/api/v1/ads/" + ad.id + "/" + event, 200, {
            method: "POST",
          });
        ads.push(ad);
      }
      await request(backend + "/api/v1/admin/ads", 400, {
        method: "POST",
        admin: true,
        body: {
          title: "x",
          slot_id: "x",
          placement: "header",
          banner: poster,
          enabled: false,
        },
      });
      const publicAds = await json(front + "/api/v1/ads", 200);
      for (const ad of ads)
        assert.ok(
          publicAds.some(
            (item) => item.id === ad.id && item.placement === ad.placement,
          ),
        );
      const { content: adminAds } = await json(
        backend + "/api/v1/admin/ads/all",
        200,
        { method: "POST", admin: true, body: {} },
      );
      for (const ad of ads) {
        const tracked = adminAds.find((item) => item.id === ad.id);
        assert.equal(tracked.impressions, 1);
        assert.equal(tracked.clicks, 1);
      }
      await request(settingsUrl, 200, {
        method: "PUT",
        admin: true,
        body: { enabled: false },
      });
      assert.deepEqual(await json(front + "/api/v1/ads", 200), []);
      await request(settingsUrl, 200, {
        method: "PUT",
        admin: true,
        body: { enabled: true },
      });
    },
  );

  await stage(
    "7. Frontend routes, player markup, reference-aware cleanup",
    async () => {
      const pages = [
        ["/", "ShadowMovies"],
        ["/movies", "Browse movies"],
        ["/movies/" + movie.id, movie.title],
        ["/watch/" + movie.id, "Server 1"],
        ["/admin", "animate-spin"],
        ["/admin/login", "Welcome back"],
      ];
      for (const [route, marker] of pages) {
        const html = await (await request(front + route, 200)).text();
        assert.ok(html.includes(marker), route + " missing expected content");
        assert.doesNotMatch(html, /Couldn.t load this page/);
        if (route.startsWith("/watch/")) {
          for (const value of [
            "Server 2",
            "Server 3",
            "https://www.dailymotion.com/embed/video/x8abcde",
            'data-ad-placement="header"',
            'data-ad-placement="sidebar"',
            'data-ad-placement="inline"',
          ])
            assert.ok(html.includes(value), value);
          assert.doesNotMatch(html, /youtube|<video/i);
          assert.equal(
            (
              html.match(
                /<iframe[^>]+src="https:\/\/(www\.dailymotion|rumble|peertube)/g,
              ) || []
            ).length,
            1,
            "exactly one provider player is rendered",
          );
        }
        if (route === "/") {
          const assets = [
            ...html.matchAll(/href="(\/_next\/static\/[^"]+\.css)"/g),
          ];
          assert.ok(assets.length);
          for (const [, asset] of assets) await request(front + asset, 200);
        }
      }
      await request(front + "/movies/99999999999999999", 404);
      if (process.env.RUN_BROWSER === "1") {
        const { verifyBrowser } = await import("./browser.mjs");
        await verifyBrowser({
          front,
          movie,
          fixture,
          email: process.env.APP_ADMIN_EMAIL,
          password: credentials.adminPassword,
        });
      }
      const deletedMovie = await json(
        backend + "/api/v1/admin/movies/" + movie.id,
        200,
        { method: "DELETE", admin: true },
      );
      assert.equal(deletedMovie.id, movie.id);
      assert.equal(deletedMovie.poster, poster);
      assert.equal(
        (await fetch(media + shared)).status,
        200,
        "Image shared with an ad must survive movie deletion",
      );
      await waitUntil(
        async () =>
          (await fetch(media + poster, { method: "HEAD" })).status === 404 &&
          (await fetch(media + banner, { method: "HEAD" })).status === 404 &&
          (await fetch(media + thumbnail, { method: "HEAD" })).status === 404,
        "Deleted images remained available",
      );
      assert.equal(
        sql(
          "SELECT count(*) FROM movie_video_sources WHERE movie_id=" + movie.id,
        ),
        "0",
        "sources cascade with the movie",
      );
      const active = await json(front + "/api/v1/ads", 200);
      for (const ad of active.filter((ad) =>
        ad.slot_id.startsWith("verify-" + suffix + "-"),
      )) {
        await request(backend + "/api/v1/admin/ads/" + ad.id, 200, {
          method: "DELETE",
          admin: true,
        });
      }
      await waitUntil(
        async () =>
          (await fetch(media + shared, { method: "HEAD" })).status === 404 &&
          (await fetch(media + adImage, { method: "HEAD" })).status === 404,
        "Unreferenced ad images remained",
      );
    },
  );

  await stage(
    "8. Image persistence across Spring media middleware restart",
    async () => {
      const kept = (await upload("poster.png")).path;
      const before = readFileSync(jpg(kept));
      compose("restart", "media-storage");
      await waitUntil(
        async () =>
          (await fetch(media + "/actuator/health").catch(() => ({ status: 0 })))
            .status === 200,
        "Spring did not restart",
      );
      assert.deepEqual(readFileSync(jpg(kept)), before);
      assert.equal((await fetch(media + kept)).status, 200);
      await request(front + mediaApi + "/" + kept.split("/").pop(), 200, {
        method: "DELETE",
        admin: true,
      });
      await waitUntil(
        async () => (await fetch(media + kept)).status === 404,
        "Image was not deleted",
      );
    },
  );
}

try {
  await main();
} catch (error) {
  console.error(error.stderr?.toString().trim() || error);
  process.exitCode = 1;
} finally {
  for (const undo of cleanup.reverse()) {
    try {
      await undo();
    } catch (error) {
      console.error("Cleanup failed:", error.message);
      process.exitCode = 1;
    }
  }
  console.log(stages.length + "/8 live-stack stages passed.");
}
