import assert from "node:assert/strict";
import { existsSync, readFileSync } from "node:fs";
import { randomUUID } from "node:crypto";

const base = process.env.RESOURCE_TEST_URL;
const adminKey = process.env.STORAGE_ADMIN_KEY;
assert.ok(base && adminKey);
const root = "/api/v1/admin/media/projects";
const admin = {
  "X-Storage-Admin-Key": adminKey,
  "Content-Type": "application/json",
};
const suffix = randomUUID().slice(0, 8);
async function request(path, status, init) {
  const response = await fetch(base + path, {
    ...init,
    signal: AbortSignal.timeout(15000),
  });
  assert.equal(response.status, status, path);
  return response;
}
async function create(name, expectedCode) {
  const response = await request(root, 201, {
    method: "POST",
    headers: admin,
    body: JSON.stringify({ name }),
  });
  const project = (await response.json()).data;
  assert.equal(project.code, expectedCode);
  assert.equal(Object.hasOwn(project, "project"), false);
  assert.match(project.id, /^[0-9a-f-]{36}$/);
  assert.equal(Object.hasOwn(project, "keyId"), false);
  assert.equal(project.name, name);
  assert.match(project.projectKey, /^sm_pk_[A-Za-z0-9_-]{43}$/);
  return project;
}
await request("/actuator/health", 200);
await request(root, 403);
const invalidName = await request(root, 400, {
  method: "POST",
  headers: admin,
  body: JSON.stringify({ name: " " }),
});
const invalidNameBody = await invalidName.json();
assert.equal(invalidNameBody.data.errorCode, "VALIDATION_FAILED");
assert.equal(typeof invalidNameBody.data.fields.name, "string");
if (process.env.STORAGE_BOOTSTRAP_PROJECT_KEY) {
  const movie = await request("/api/v1/media", 200, {
    headers: { "X-Project-Key": process.env.STORAGE_BOOTSTRAP_PROJECT_KEY },
  });
  assert.equal(typeof (await movie.json()).data.totalElements, "number");
}
const firstProject = await create("Movie " + suffix, "movie-" + suffix);
const { code: first, projectKey: firstKey } = firstProject;
const secondProject = await create(
  "Another App " + suffix,
  "another-app-" + suffix,
);
const { code: second, projectKey: secondKey } = secondProject;
const duplicate = await request(root, 409, {
  method: "POST",
  headers: admin,
  body: JSON.stringify({ name: "MOVIE-" + suffix }),
});
assert.equal(
  (await duplicate.json()).message,
  "Project code is already in use",
);
const malformed = await request("/api/v1/media?pageSize=0", 400, {
  headers: { "X-Project-Key": firstKey },
});
assert.equal((await malformed.json()).data.errorCode, "VALIDATION_FAILED");
const unsupported = await request("/api/v1/media", 405, {
  method: "PUT",
  headers: { "X-Project-Key": firstKey },
});
assert.match(unsupported.headers.get("allow"), /GET/);
assert.match(unsupported.headers.get("cache-control"), /no-store/);
assert.equal((await unsupported.json()).data.errorCode, "METHOD_NOT_ALLOWED");
const api = "/api/v1/media/";
const form = new FormData();
form.set(
  "file",
  new Blob([readFileSync("tests/fixtures/images/poster.png")]),
  "poster.png",
);
const upload = await request("/api/v1/media/upload", 201, {
  method: "POST",
  headers: { "X-Project-Key": firstKey },
  body: form,
});
const { data } = await upload.json();
assert.match(
  data.path,
  new RegExp("^/media/" + first + "/[0-9]{4}-[0-9]{2}/" + data.id + "$"),
);
await request(data.path, 200);
const resolved = await request("/api/v1/media", 200, {
  headers: { "X-Project-Key": firstKey },
});
assert.equal((await resolved.json()).data.totalElements, 1);
const denied = await request("/api/v1/media", 403);
assert.equal((await denied.json()).data.errorCode, "FORBIDDEN");
const otherHeaders = { "X-Project-Key": secondKey };
const otherList = await request("/api/v1/media", 200, {
  headers: otherHeaders,
});
assert.equal((await otherList.json()).data.totalElements, 0);
const validReference = await request(api + data.id, 200, {
  headers: { "X-Project-Key": firstKey },
});
assert.equal((await validReference.json()).data.path, data.path);
await request(api + data.id, 404, { headers: otherHeaders });
await request(api + data.id, 404, { method: "DELETE", headers: otherHeaders });

const otherUpload = await request(api + "upload", 201, {
  method: "POST",
  headers: { "X-Project-Key": secondKey },
  body: form,
});
const otherAsset = (await otherUpload.json()).data;
assert.equal(otherAsset.project, second);
const bulk = await request("/api/v1/media", 200, {
  method: "DELETE",
  headers: otherHeaders,
});
const { message, data: deletedAssets } = await bulk.json();
assert.equal(message, "Images deleted");
assert.equal(deletedAssets.queued, 1);
assert.equal(deletedAssets.items[0].id, otherAsset.id);
assert.equal(deletedAssets.items[0].filename, "poster.png");
await request(otherAsset.path, 404);
await request(data.path, 200);
const projects = (await (await request(root, 200, { headers: admin })).json())
  .data;
const firstMetadata = projects.find((item) => item.code === first);
assert.equal(firstMetadata.id, firstProject.id);
assert.equal(Object.hasOwn(firstMetadata, "keyId"), false);
assert.equal(firstMetadata.projectKey, firstKey);
const detailPath = root + "/" + firstProject.id;
const detail = (
  await (await request(detailPath, 200, { headers: admin })).json()
).data;
assert.deepEqual(detail, firstMetadata);
const renamed = (
  await (
    await request(detailPath, 200, {
      method: "PUT",
      headers: admin,
      body: JSON.stringify({ name: "Renamed " + suffix }),
    })
  ).json()
).data;
assert.equal(renamed.name, "Renamed " + suffix);
assert.equal(renamed.projectKey, firstKey);
const matching = (
  await (
    await request(root + "?search=RENAMED%20" + suffix, 200, { headers: admin })
  ).json()
).data;
assert.deepEqual(matching, [renamed]);
const rotated = (
  await (
    await request(detailPath, 200, {
      method: "PUT",
      headers: admin,
      body: JSON.stringify({ name: renamed.name, regenerateKey: true }),
    })
  ).json()
).data;
assert.equal(rotated.id, firstProject.id);
assert.notEqual(rotated.projectKey, firstProject.projectKey);
await request("/api/v1/media", 403, {
  headers: { "X-Project-Key": firstKey, "Content-Type": "application/json" },
});
await request(detailPath, 403, {
  method: "DELETE",
  headers: { "X-Project-Key": rotated.projectKey },
});
const deleted = await request(detailPath, 200, {
  method: "DELETE",
  headers: admin,
});
const deletion = await deleted.json();
assert.equal(deletion.message, "Project deleted");
assert.deepEqual(deletion.data, rotated);
await request(detailPath, 404, { method: "DELETE", headers: admin });
await request(detailPath, 404, { headers: admin });
await request("/api/v1/media", 403, {
  headers: {
    "X-Project-Key": rotated.projectKey,
    "Content-Type": "application/json",
  },
});
const remaining = (await (await request(root, 200, { headers: admin })).json())
  .data;
assert.ok(
  !remaining.some((item) => item.code === first),
  "deleted project must be absent from the project list",
);
assert.ok(remaining.some((item) => item.code === second && item.projectKey));
const deletedMatches = (
  await (
    await request(root + "?search=" + first, 200, { headers: admin })
  ).json()
).data;
assert.deepEqual(deletedMatches, []);
await request(data.path, 200);
if (process.env.STORAGE_DIRECTORY)
  assert.ok(existsSync(process.env.STORAGE_DIRECTORY + "/" + first));
console.log(
  "PASS standalone storage, stable project UUIDs, key rotation, tenant isolation and project folder/database cleanup",
);
