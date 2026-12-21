import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { randomUUID } from "node:crypto";
import { chromium } from "playwright";
import { loadVerificationEnvironment } from "./verification-environment.mjs";

const credentials = loadVerificationEnvironment();
const frontend = "http://localhost:" + process.env.FRONTEND_PORT;
const storage = "http://localhost:" + process.env.MEDIA_PORT;
const API = "/api/v1/media";
const operator = {
  "X-Storage-Admin-Key": credentials.storageAdminKey,
  "Content-Type": "application/json",
};
const input = readFileSync("tests/fixtures/images/banner.webp");

async function request(base, path, status, options) {
  const result = await fetch(base + path, {
    ...options,
    signal: AbortSignal.timeout(20000),
  });
  assert.equal(result.status, status, `${options?.method ?? "GET"} ${path}`);
  return result;
}

async function data(base, path, status, options) {
  return (await (await request(base, path, status, options)).json()).data;
}

function form(field) {
  const multipart = new FormData();
  multipart.append(
    field,
    new Blob([input], { type: "image/webp" }),
    "fixture.webp",
  );
  return multipart;
}

const login = await data(frontend, "/api/v1/auth/login", 200, {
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
assert.equal(login.user.role, "ADMIN");
assert.equal(Object.hasOwn(login.user, "permissions"), false);
const authorized = { Authorization: "Bearer " + login.accessToken };
const projects = "/api/v1/admin/media/projects";
const suffix = randomUUID().slice(0, 8);
const project = await data(storage, projects, 201, {
  method: "POST",
  headers: operator,
  body: JSON.stringify({ name: "Media " + suffix }),
});
const key = { "X-Project-Key": project.projectKey };
const movieKey = { "X-Project-Key": credentials.mediaKey };

try {
  await request(storage, API, 403);
  const spec = await (await request(storage, "/v3/api-docs", 200)).json();
  assert.deepEqual(
    Object.keys(spec.paths)
      .filter((path) => path.startsWith(API))
      .sort(),
    [API, API + "/upload", API + "/upload-multiple", API + "/{id}"],
  );

  const single = await data(storage, API + "/upload", 201, {
    method: "POST",
    headers: key,
    body: form("file"),
  });
  assert.equal(single.largeUrl, single.path);
  assert.ok(!single.originalUrl);
  await request(storage, single.path + "?size=original", 404);

  const [batch] = await data(storage, API + "/upload-multiple", 201, {
    method: "POST",
    headers: key,
    body: form("files"),
  });
  assert.ok(batch.originalUrl.endsWith("?size=original"));
  const small = await request(frontend, batch.smallUrl, 200);
  const medium = await request(frontend, batch.mediumUrl, 200);
  const legacy = await request(frontend, batch.largeUrl, 200);
  const original = await request(frontend, batch.originalUrl, 200);
  assert.equal(small.headers.get("content-type"), "image/jpeg");
  assert.equal(medium.headers.get("content-type"), "image/jpeg");
  assert.notEqual(small.headers.get("etag"), medium.headers.get("etag"));
  assert.equal(original.headers.get("content-type"), "image/webp");
  const [smallBody, mediumBody, legacyBody, originalBody] = await Promise.all(
    [small, medium, legacy, original].map((response) => response.arrayBuffer()),
  );
  assert.equal(batch.smallBytes, smallBody.byteLength);
  assert.equal(batch.mediumBytes, mediumBody.byteLength);
  assert.equal(batch.originalBytes, input.length);
  assert.deepEqual([batch.smallWidth, batch.smallHeight], [320, 120]);
  assert.deepEqual([batch.mediumWidth, batch.mediumHeight], [1600, 600]);
  assert.deepEqual([batch.originalWidth, batch.originalHeight], [2400, 900]);
  for (const alias of ["sm", "md"]) {
    await request(storage, batch.path + "?size=" + alias, 200);
  }
  assert.deepEqual(Buffer.from(legacyBody), Buffer.from(mediumBody));
  assert.deepEqual(Buffer.from(originalBody), input);
  await request(frontend, batch.largeUrl, 304, {
    headers: { "If-None-Match": medium.headers.get("etag") },
  });

  const list = await data(storage, API + "?pageSize=1", 200, { headers: key });
  assert.equal(list.content.length, 1);
  assert.equal(list.totalElements, 2);
  assert.equal(
    (await data(storage, API + "/" + batch.id, 200, { headers: key })).path,
    batch.path,
  );
  await request(storage, API + "/" + batch.id, 404, { headers: movieKey });
  await request(storage, API + "/" + batch.id, 404, {
    method: "DELETE",
    headers: movieKey,
  });
  await request(storage, API + "/" + single.id, 200, {
    method: "DELETE",
    headers: key,
  });
  await request(frontend, single.path, 404);
  const deleted = await data(storage, API, 200, {
    method: "DELETE",
    headers: key,
  });
  assert.equal(deleted.items.length, 1);
  await request(frontend, batch.originalUrl, 404);

  const [forwarded] = await data(frontend, API + "/upload-multiple", 201, {
    method: "POST",
    headers: authorized,
    body: form("files"),
  });
  try {
    await request(frontend, forwarded.originalUrl, 200);
    const forwardedList = await data(frontend, API + "/all", 200, {
      method: "POST",
      headers: { ...authorized, "Content-Type": "application/json" },
      body: JSON.stringify({ search: forwarded.id, pageSize: 2 }),
    });
    const asset = forwardedList.content.find((item) => item.id === forwarded.id);
    assert.ok(asset);
    assert.deepEqual([asset.mediumWidth, asset.mediumHeight], [1600, 600]);
    if (process.env.RUN_BROWSER === "1") {
      const browser = await chromium.launch();
      try {
        const page = await browser.newPage();
        await page.goto(frontend + "/admin/login?next=/admin/media");
        await page.getByLabel("Email").fill(process.env.APP_ADMIN_EMAIL);
        await page
          .locator("input[name=password]")
          .fill(credentials.adminPassword);
        await page
          .getByRole("button", { name: "Sign in", exact: true })
          .click();
        await page
          .getByRole("heading", { name: "Media assets", exact: true })
          .waitFor();
        await page
          .getByPlaceholder("Search", { exact: true })
          .fill(forwarded.id);
        const table = page.getByRole("table");
        await table.waitFor();
        const row = table.getByRole("row").filter({ hasText: "fixture.webp" });
        await row.waitFor();
        assert.equal(await row.locator('[title$=" B"]').count(), 3);
        await row.getByText("320 × 120 px", { exact: true }).waitFor();
        await row.getByText("1,600 × 600 px", { exact: true }).waitFor();
        await row.getByText("2,400 × 900 px", { exact: true }).waitFor();
        await table.screenshot({
          path: "docs/evidence/media-variant-sizes.png",
          animations: "disabled",
        });
        for (const label of ["Small", "Large", "Original"]) {
          await page
            .getByRole("columnheader", { name: label, exact: true })
            .waitFor();
        }
      } finally {
        await browser.close();
      }
    }
  } finally {
    await request(frontend, API + "/" + forwarded.id, 200, {
      method: "DELETE",
      headers: authorized,
    });
  }

  console.log(
    "Example variants:",
    JSON.stringify({
      small: [batch.smallWidth, batch.smallHeight, batch.smallBytes],
      large: [batch.mediumWidth, batch.mediumHeight, batch.mediumBytes],
      original: [batch.originalWidth, batch.originalHeight, batch.originalBytes],
    }),
  );
  console.log(
    "PASS " +
      process.env.SPRING_PROFILES_ACTIVE +
      " media: single, three variants, conditional reads, pagination, key isolation and deletes",
  );
} finally {
  await request(storage, projects + "/" + project.id, 200, {
    method: "DELETE",
    headers: operator,
  });
}
