import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import { randomUUID } from "node:crypto";
import { setTimeout as wait } from "node:timers/promises";

const base = process.env.RESOURCE_TEST_URL;
const adminKey = process.env.STORAGE_ADMIN_KEY;
assert.ok(base && adminKey);
const root = "/api/v1/admin/media/projects";
const admin = {
  "X-Storage-Admin-Key": adminKey,
  "Content-Type": "application/json",
};
const suffix = randomUUID().slice(0, 8);
const first = "movie-" + suffix;
const second = "another-app-" + suffix;
async function request(path, status, init) {
  const response = await fetch(base + path, {
    ...init,
    signal: AbortSignal.timeout(15000),
  });
  assert.equal(response.status, status, path);
  return response;
}
async function create(code) {
  const response = await request(root, 201, {
    method: "POST",
    headers: admin,
    body: JSON.stringify({ code }),
  });
  const project = (await response.json()).data;
  assert.equal(project.code, code);
  assert.match(project.projectId, /^[0-9a-f-]{36}$/);
  assert.match(project.keyId, /^[0-9a-f-]{36}$/);
  assert.notEqual(project.projectId, project.keyId);
  assert.equal(project.projectDetails.id, project.projectId);
  assert.equal(project.projectDetails.keyActive, true);
  return project;
}
await request("/actuator/health", 200);
await request(root, 403);
const invalidCode = await request(root, 400, {
  method: "POST",
  headers: admin,
  body: '{"code":"Invalid"}',
});
const invalidCodeBody = await invalidCode.json();
assert.equal(invalidCodeBody.data.errorCode, "VALIDATION_FAILED");
assert.equal(typeof invalidCodeBody.data.fields.code, "string");
if (process.env.STORAGE_BOOTSTRAP_PROJECT_KEY) {
  const movie = await request("/api/v1/media/all", 200, {
    method: "POST",
    headers: {
      "X-Project-Key": process.env.STORAGE_BOOTSTRAP_PROJECT_KEY,
      "Content-Type": "application/json",
    },
    body: "{}",
  });
  assert.equal(typeof (await movie.json()).data.totalElements, "number");
}
await request(root, 400, {
  method: "POST",
  headers: admin,
  body: JSON.stringify({ code: "images" }),
});
const firstProject = await create(first);
const { key: firstKey } = firstProject;
const { key: secondKey } = await create(second);
const malformed = await request("/api/v1/media/all", 400, {
  method: "POST",
  headers: { "X-Project-Key": firstKey, "Content-Type": "application/json" },
  body: "{",
});
assert.equal((await malformed.json()).data.errorCode, "VALIDATION_FAILED");
const unsupported = await request("/api/v1/media/all", 405, {
  headers: { "X-Project-Key": firstKey },
});
assert.match(unsupported.headers.get("allow"), /POST/);
assert.match(unsupported.headers.get("cache-control"), /no-store/);
assert.equal((await unsupported.json()).data.errorCode, "METHOD_NOT_ALLOWED");
const api = "/api/v1/media/";
const form = new FormData();
form.set(
  "file",
  new Blob([readFileSync("tests/fixtures/images/poster.png")]),
  "poster.png",
);
form.set("category", "Catalog_2027");
const upload = await request("/api/v1/media/upload", 201, {
  method: "POST",
  headers: { "X-Project-Key": firstKey },
  body: form,
});
const { data } = await upload.json();
assert.match(
  data.path,
  new RegExp("/media/files/" + first + "/[0-9]{4}-[0-9]{2}/Catalog_2027/"),
);
await request(data.path, 200);
const resolved = await request("/api/v1/media/all", 200, {
  method: "POST",
  headers: { "X-Project-Key": firstKey, "Content-Type": "application/json" },
  body: "{}",
});
assert.equal((await resolved.json()).data.totalElements, 1);
const denied = await request("/api/v1/media/all", 403, {
  method: "POST",
  headers: { "Content-Type": "application/json" },
  body: "{}",
});
assert.equal((await denied.json()).data.errorCode, "ACCESS_DENIED");
const otherHeaders = {
  "X-Project-Key": secondKey,
  "Content-Type": "application/json",
};
const otherList = await request(api + "all", 200, {
  method: "POST",
  headers: otherHeaders,
  body: "{}",
});
assert.equal((await otherList.json()).data.totalElements, 0);
await request(api + first + "/all", 404, {
  method: "POST",
  headers: otherHeaders,
  body: "{}",
});
const reference = { path: data.path, category: "Catalog_2027" };
const validReference = await request(api + "references", 200, {
  method: "POST",
  headers: { ...otherHeaders, "X-Project-Key": firstKey },
  body: JSON.stringify(reference),
});
assert.equal((await validReference.json()).data, data.path);
await request(api + "references", 400, {
  method: "POST",
  headers: otherHeaders,
  body: JSON.stringify(reference),
});
await request(api + data.id, 404, { method: "DELETE", headers: otherHeaders });

const otherUpload = await request(api + "upload", 201, {
  method: "POST",
  headers: { "X-Project-Key": secondKey },
  body: form,
});
const otherAsset = (await otherUpload.json()).data;
assert.equal(otherAsset.project, second);
const bulk = await request("/api/v1/media", 202, {
  method: "DELETE",
  headers: otherHeaders,
});
const queued = (await bulk.json()).data;
assert.equal(queued.queued, 1);
assert.equal(queued.items[0].id, otherAsset.id);
assert.equal(queued.items[0].filename, "poster.png");
const projects = (await (await request(root, 200, { headers: admin })).json())
  .data;
const firstMetadata = projects.find((item) => item.code === first);
assert.equal(firstMetadata.id, firstProject.projectId);
assert.equal(firstMetadata.keyId, firstProject.keyId);
assert.equal(firstMetadata.keyActive, true);
assert.equal(Object.hasOwn(firstMetadata, "key"), false);
const rotated = (
  await (
    await request(root + "/" + first + "/key", 200, {
      method: "POST",
      headers: admin,
    })
  ).json()
).data;
assert.equal(rotated.projectId, firstProject.projectId);
assert.notEqual(rotated.keyId, firstProject.keyId);
assert.equal(rotated.projectDetails.keyId, rotated.keyId);
await request(api + "all", 403, {
  method: "POST",
  headers: { "X-Project-Key": firstKey, "Content-Type": "application/json" },
  body: "{}",
});
await request(root + "/" + first, 403, {
  method: "DELETE",
  headers: { "X-Project-Key": rotated.key },
});
const retired = await request(root + "/" + first, 202, {
  method: "DELETE",
  headers: admin,
});
const retirement = (await retired.json()).data;
assert.equal(retirement.id, firstProject.projectId);
assert.equal(retirement.keyActive, false);
assert.ok(retirement.deletionRequestedAt);
await request(api + "all", 403, {
  method: "POST",
  headers: { "X-Project-Key": rotated.key, "Content-Type": "application/json" },
  body: "{}",
});
for (let attempt = 0; attempt < 30; attempt++) {
  const active = (await (await request(root, 200, { headers: admin })).json())
    .data;
  if (!active.some((item) => item.code === first)) break;
  await wait(500);
}
const remaining = (await (await request(root, 200, { headers: admin })).json())
  .data;
assert.ok(
  !remaining.some((item) => item.code === first),
  "deleted project must disappear",
);
assert.ok(remaining.some((item) => item.code === second && item.keyActive));
await request(data.path, 404);
if (process.env.STORAGE_DIRECTORY)
  assert.ok(!existsSync(process.env.STORAGE_DIRECTORY + "/" + first));
const revoked = await request(root + "/" + second + "/key", 200, {
  method: "DELETE",
  headers: admin,
});
const updated = (await revoked.json()).data;
assert.equal(updated.code, second);
assert.equal(updated.keyActive, false);
assert.equal(updated.keyId, null);
console.log(
  "PASS standalone storage, stable project UUIDs, key rotation, tenant isolation and project folder/database cleanup",
);
