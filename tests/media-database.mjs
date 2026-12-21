import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { existsSync, readFileSync } from "node:fs";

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
const form = new FormData();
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
assert.match(uploaded.path, /^\/media\/movie\/\d{4}-\d{2}\/[0-9a-f-]{36}$/);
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
    "SELECT string_agg(table_name, ',' ORDER BY table_name) FROM information_schema.tables WHERE table_schema='public' AND table_name LIKE 'media_%'",
  ),
  "media_asset_data,media_assets,media_projects",
);
assert.equal(
  sql(
    "SELECT count(*) FROM information_schema.columns WHERE table_schema='public' AND table_name='media_assets' AND column_name IN ('category','base64_data')",
  ),
  "0",
);
assert.equal(
  sql(
    "SELECT count(*) FROM media_assets JOIN media_asset_data ON id=asset_id WHERE id='" +
      uploaded.id +
      "' AND length(base64_data)>0 AND file_key IS NULL AND NOT media_assets.is_deleted",
  ),
  "1",
);
assert.ok(
  !existsSync(
    process.env.MOVIE_STORAGE + uploaded.path.slice("/media".length) + ".jpg",
  ),
);
assert.equal(uploaded.largeUrl, uploaded.path);
assert.equal(uploaded.smallUrl, uploaded.path);
const image = await call(uploaded.path, 200);
assert.equal(image.headers.get("content-type"), "image/jpeg");
const stored = sql(
  "SELECT base64_data FROM media_asset_data WHERE asset_id='" +
    uploaded.id +
    "'",
);
assert.deepEqual(
  Buffer.from(await image.arrayBuffer()),
  Buffer.from(stored, "base64"),
);
const fixture = readFileSync("tests/fixtures/images/poster.png");
const batch = new FormData();
batch.append("files", new Blob([fixture], { type: "image/png" }), "batch.png");
const batchResult = await call("/api/v1/media/upload-multiple", 201, {
  method: "POST",
  headers: authorization,
  body: batch,
});
const [withVariants] = (await batchResult.json()).data;
assert.match(withVariants.id, /^[0-9a-f-]{36}$/);
assert.equal(
  sql(
    "SELECT count(*) FROM media_asset_data WHERE asset_id='" +
      withVariants.id +
      "' AND base64_data IS NOT NULL AND small_base64_data IS NOT NULL AND original_base64_data IS NOT NULL AND created_at IS NOT NULL",
  ),
  "1",
);
const original = await call(withVariants.originalUrl, 200);
assert.equal(original.headers.get("content-type"), "image/png");
assert.deepEqual(Buffer.from(await original.arrayBuffer()), fixture);
await call("/api/v1/media/" + withVariants.id, 200, {
  method: "DELETE",
  headers: authorization,
});
await call(withVariants.originalUrl, 404);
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
assert.ok(!movieSpec.paths["/api/v1/media/storage"]);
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
assert.ok(spec.paths["/api/v1/media"].get);
assert.ok(!spec.paths["/api/v1/media/all"]);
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
await call("/api/v1/users/profile", 200, {
  method: "PUT",
  headers: profileHeaders,
  body: JSON.stringify({ avatarUrl: "" }),
});
await call(uploaded.path, 404);
assert.equal(
  sql(
    "SELECT count(*) FROM media_assets JOIN media_asset_data ON id=asset_id WHERE id='" +
      uploaded.id +
      "' AND media_assets.is_deleted AND length(base64_data)>0",
  ),
  "1",
);
console.log(
  "PASS dev PostgreSQL storage, single Base64 JPEG, Swagger operations and profile replacement soft deletion",
);
