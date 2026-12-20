import assert from "node:assert/strict";
import { randomUUID } from "node:crypto";
import { chromium } from "playwright";

const base = process.env.RESOURCE_TEST_URL;
const operatorKey = process.env.STORAGE_ADMIN_KEY;
assert.ok(base && operatorKey);

const browser = await chromium.launch();
try {
  const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
  const errors = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page
    .context()
    .grantPermissions(["clipboard-read", "clipboard-write"], { origin: base });
  await page.goto(base);
  await page.getByRole("heading", { name: "Project keys" }).waitFor();
  await page.getByLabel("Storage operator key").fill("invalid-operator-key");
  await page.getByRole("button", { name: "Show projects" }).click();
  await page.getByText("Check your storage operator key.").waitFor();
  await page.getByLabel("Storage operator key").fill(operatorKey);
  await page.getByRole("button", { name: "Show projects" }).click();
  const suffix = randomUUID().slice(0, 8);
  const name = "Console project " + suffix;
  await page.getByLabel("Project name", { exact: true }).fill(name);
  const creation = page.waitForResponse(
    (response) =>
      response.url().endsWith("/api/v1/admin/media/projects") &&
      response.request().method() === "POST",
  );
  await page.getByRole("button", { name: "Create project" }).click();
  const response = await creation;
  assert.equal(response.status(), 201);
  assert.deepEqual(response.request().postDataJSON(), { name });
  const { data: { code: project } } = await response.json();
  assert.equal(project, "console-project-" + suffix);
  await page.getByRole("heading", { name: "Project key", exact: true }).waitFor();
  assert.equal(await page.locator("#issued-code").textContent(), project);
  await page.getByRole("row").filter({ hasText: project }).waitFor();
  const projectId = await page.locator("#issued-project-id").textContent();
  assert.match(projectId, /^[0-9a-f-]{36}$/);
  const key = await page.getByLabel("API key", { exact: true }).inputValue();
  assert.ok(
    /^sm_pk_[A-Za-z0-9_-]{43}$/.test(key),
    "The console should show the issued key.",
  );
  await page.getByRole("button", { name: "Copy key" }).click();
  await page.getByText("Project key copied.").waitFor();
  assert.ok(
    await page.evaluate(
      (expected) =>
        navigator.clipboard.readText().then((value) => value === expected),
      key,
    ),
  );
  assert.ok(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth,
    ),
  );
  page.once("dialog", (dialog) => dialog.accept("Renamed console project"));
  await page.getByRole("button", { name: "Edit name for " + project }).click();
  await page.getByRole("row").filter({ hasText: project }).getByText("Renamed console project").waitFor();
  await page.getByRole("button", { name: "Dismiss" }).click();
  await page.getByRole("button", { name: "Show key for " + project }).click();
  assert.equal(await page.getByLabel("API key", { exact: true }).inputValue(), key);
  page.once("dialog", (dialog) => dialog.accept());
  const issued = page.waitForResponse(
    (response) =>
      response.url().endsWith("/" + projectId) &&
      response.request().method() === "PUT",
  );
  await page.getByRole("button", { name: "Rotate key for " + project }).click();
  assert.equal((await issued).status(), 200);
  await page.waitForFunction(
    (previous) => document.querySelector("#issued-key").value !== previous,
    key,
  );
  assert.ok(
    (await page.getByLabel("API key", { exact: true }).inputValue()).startsWith(
      "sm_pk_",
    ),
  );
  assert.equal(
    await page.locator("#issued-project-id").textContent(),
    projectId,
  );
  page.once("dialog", (dialog) => dialog.accept());
  await page.getByRole("button", { name: "Revoke key for " + project }).click();
  await page
    .getByRole("row")
    .filter({ hasText: project })
    .getByText("No active key")
    .waitFor();
  page.once("dialog", (dialog) => dialog.accept());
  await page
    .getByRole("button", { name: "Delete project for " + project })
    .click();
  await page.getByText("Project deleted.").waitFor();
  await page.getByRole("button", { name: "Lock console" }).click();
  await page.getByLabel("Storage operator key").waitFor();
  assert.equal(
    await page.getByLabel("API key", { exact: true }).inputValue(),
    "",
  );
  assert.deepEqual(errors, []);
  console.log(
    "PASS Resource Storage console create, copy, rotate, revoke and delete with confirmations on a mobile viewport",
  );
} finally {
  await browser.close();
}
