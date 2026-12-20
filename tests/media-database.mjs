import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import {
  readFileSync,
  existsSync,
  mkdirSync,
  writeFileSync,
  unlinkSync,
} from "node:fs";
import { createHash, randomUUID } from "node:crypto";
import { setTimeout as wait } from "node:timers/promises";

import { loadVerificationEnvironment } from "./verification-environment.mjs";

const credentials = loadVerificationEnvironment();
assert.equal(process.env.COMPOSE_PROJECT_NAME, "movie-verification");
const movie = "http://localhost:" + process.env.BACKEND_PORT;
const base = "http://localhost:" + process.env.MEDIA_PORT;
const compose = (...args) =>
  execFileSync("deploy/scripts/compose.sh", args, { encoding: "utf8" }).trim();

async function call(path, expected, options = {}) {
  const server = path.startsWith("/api/v1/") ? movie : base;
  const response = await fetch(server + path, options);
  assert.equal(response.status, expected, options.method + " " + path);
  return response;
}

const signedIn = await call("/api/v1/auth/login", 200, {
  method: "POST",
  headers: {
    "Content-Type": "application/json",
    "X-Requested-With": "ShadowMovies",
  },
  body: JSON.stringify({
    email: process.env.APP_ADMIN_EMAIL,
    password: credentials.adminPassword,
  }),
});
const token = (await signedIn.json()).data.accessToken;
const authorization = { Authorization: "Bearer " + token };
const storage = (
  await (
    await call("/api/v1/media/storage", 200, { headers: authorization })
  ).json()
).data;
assert.equal(
  storage.metrics.encoding,
  "database",
  "dev profile selects database storage",
);
const form = new FormData();
form.set("category", "general");
form.set(
  "file",
  new Blob([readFileSync("tests/fixtures/images/poster.png")]),
  "development-media.png",
);
const uploaded = (
  await (
    await call("/api/v1/media/upload", 201, {
      method: "POST",
      body: form,
      headers: authorization,
    })
  ).json()
).data;
assert.match(uploaded.id, /^[0-9a-f-]{36}$/);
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
    "-At",
    "-v",
    "ON_ERROR_STOP=1",
    "-c",
    statement,
  );
assert.equal(
  sql(
    "SELECT count(*) FROM media_variants WHERE asset_id='" +
      uploaded.id +
      "' AND length(body)>0 AND file_key IS NULL",
  ),
  "2",
);
assert.ok(
  !existsSync(
    process.env.MOVIE_STORAGE +
      uploaded.path.slice("/media/files".length) +
      "-large.jpg",
  ),
);
const large = await call(uploaded.largeUrl, 200);
const small = await call(uploaded.smallUrl, 200);
assert.equal(large.headers.get("content-type"), "image/jpeg");
assert.ok(
  (await large.arrayBuffer()).byteLength >
    (await small.arrayBuffer()).byteLength,
);
const spec = await (await call("/v3/api-docs", 200)).json();
for (const path of [
  "/api/v1/media/upload",
  "/api/v1/media/upload-multiple",
  "/api/v1/media/{id}",
  "/api/v1/media",
  "/api/v1/admin/media/projects/{id}",
]) {
  assert.ok(spec.paths[path], path + " documented");
}
const movieSpec = await (await fetch(movie + "/v3/api-docs")).json();
assert.ok(movieSpec.paths["/api/v1/auth/login"]);
assert.ok(movieSpec.paths["/api/v1/movies"]);
assert.ok(movieSpec.paths["/api/v1/media/upload"]);
assert.ok(movieSpec.paths["/api/v1/media/storage"]);
assert.ok(
  !Object.keys(movieSpec.paths).some((path) =>
    path.startsWith("/api/v1/media/{project}"),
  ),
);
assert.ok(spec.paths["/api/v1/admin/media/projects/{id}"].put);
assert.ok(!spec.paths["/api/v1/admin/media/projects/{project}/key"]);
assert.ok(!movieSpec.paths["/api/v1/admin/media/projects/{id}"]);
assert.ok(!spec.paths["/api/v1/auth/login"]);
assert.ok(spec.paths["/api/v1/media/upload"]);
assert.ok(spec.paths["/api/v1/media/all"]);
assert.ok(
  !Object.keys(spec.paths).some((path) =>
    path.startsWith("/api/v1/media/{project}"),
  ),
);
assert.equal(spec.components.securitySchemes.projectKey.name, "X-Project-Key");
const profileHeaders = { ...authorization, "Content-Type": "application/json" };
await call("/api/v1/users/profile", 200, {
  method: "PUT",
  headers: profileHeaders,
  body: JSON.stringify({ avatarUrl: uploaded.path }),
});
await call("/api/v1/media/" + uploaded.id, 409, {
  method: "DELETE",
  headers: authorization,
});
await call("/api/v1/users/profile", 200, {
  method: "PUT",
  headers: profileHeaders,
  body: JSON.stringify({ avatarUrl: "" }),
});
for (let tries = 0; tries < 30; tries++) {
  if ((await fetch(base + uploaded.path)).status === 404) break;
  await wait(500);
}
await call(uploaded.path, 404);
assert.equal(
  sql(
    "SELECT count(*) FROM media_variants WHERE asset_id='" + uploaded.id + "'",
  ),
  "0",
);
const legacyId = randomUUID();
const legacyBytes = readFileSync("tests/fixtures/images/poster.png");
const root = process.env.MOVIE_STORAGE;
mkdirSync(root + "/images/general", { recursive: true });
mkdirSync(root + "/metadata", { recursive: true });
const legacyImage = root + "/images/general/" + legacyId + ".b64";
const legacyMeta = root + "/metadata/" + legacyId + ".json";
writeFileSync(legacyImage, legacyBytes.toString("base64"), { flag: "wx" });
writeFileSync(
  legacyMeta,
  JSON.stringify({
    category: "general",
    status: "active",
    content_type: "image/png",
    sha256: createHash("sha256").update(legacyBytes).digest("hex"),
  }),
  { flag: "wx" },
);
try {
  for (const path of [
    "/media/images/general/" + legacyId,
    "/media/photos/" + legacyId + ".png",
  ]) {
    const old = await call(path, 200);
    assert.deepEqual(Buffer.from(await old.arrayBuffer()), legacyBytes);
  }
} finally {
  unlinkSync(legacyImage);
  unlinkSync(legacyMeta);
}
console.log(
  "PASS dev PostgreSQL storage, both JPEG variants, legacy URLs, Swagger operations and reference-aware profile cleanup",
);
