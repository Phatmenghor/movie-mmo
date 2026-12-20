import assert from "node:assert/strict";
import { mkdir } from "node:fs/promises";
import { chromium } from "playwright";

const referenceEnv = process.env.REFERENCE_ENV_FILE;
if (!referenceEnv)
  throw new Error(
    "Set REFERENCE_ENV_FILE to the isolated tool_all verification credentials",
  );
process.loadEnvFile(referenceEnv);
const reference = {
  name: "reference",
  base: process.env.REFERENCE_FRONTEND_URL || "http://localhost:13310",
  api: process.env.PUBLIC_API_URL,
  email: process.env.APP_ADMIN_EMAIL,
  password: process.env.APP_ADMIN_PASSWORD,
  login: "/login",
  originName: "ShadowTools",
  role: "USER",
};
for (const key of ["APP_ADMIN_EMAIL", "APP_ADMIN_PASSWORD"])
  delete process.env[key];
process.loadEnvFile(".env");
const target = {
  name: "target",
  base: process.env.COMPARE_TARGET_URL || "http://localhost:13300",
  email: "verification@example.org",
  password: process.env.APP_ADMIN_PASSWORD,
  login: "/admin/login",
  originName: "ShadowMovies",
  role: "EDITOR",
};
assert.notEqual(
  target.base,
  "http://localhost:3300",
  "Use the isolated target stack for fixture creation",
);

const browser = await chromium.launch();
async function createFixtures(site) {
  const api = site.api || site.base;
  const response = await fetch(api + "/api/v1/auth/login", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-Requested-With": "ShadowMovies",
    },
    body: JSON.stringify({ email: site.email, password: site.password }),
  });
  if (!response.ok)
    throw new Error(site.name + " fixture login returned " + response.status);
  const session = (await response.json()).data;
  const headers = {
    Authorization: "Bearer " + session.accessToken,
    "Content-Type": "application/json",
  };
  const ids = [];
  try {
    for (let index = 0; index < 6; index++) {
      const result = await fetch(api + "/api/v1/admin/users", {
        method: "POST",
        headers,
        body: JSON.stringify({
          displayName: "Comparison User " + index,
          email: "comparison-" + Date.now() + "-" + index + "@movie.test",
          password: "Fixture-only-password-2846",
          role: site.role,
        }),
      });
      if (!result.ok)
        throw new Error(
          site.name + " fixture creation returned " + result.status,
        );
      ids.push((await result.json()).data.id);
    }
  } catch (error) {
    for (const id of ids)
      await fetch(api + "/api/v1/admin/users/" + id, {
        method: "DELETE",
        headers,
      });
    throw error;
  }
  return async () => {
    const session = await fetch(api + "/api/v1/auth/login", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-Requested-With": "ShadowMovies",
      },
      body: JSON.stringify({ email: site.email, password: site.password }),
    });
    assert.ok(session.ok);
    headers.Authorization = "Bearer " + (await session.json()).data.accessToken;
    for (const id of ids)
      assert.ok(
        (
          await fetch(api + "/api/v1/admin/users/" + id, {
            method: "DELETE",
            headers,
          })
        ).ok,
      );
  };
}

async function compareScreens(site, theme) {
  const context = await browser.newContext({
    viewport: { width: 1440, height: 900 },
    colorScheme: theme,
    deviceScaleFactor: 1,
    locale: "en-US",
  });
  const page = await context.newPage();
  const folder = "docs/evidence/" + site.name;
  await mkdir(folder, { recursive: true });
  const changePageSize = async (size) => {
    const selector = page.getByTestId("page-size-select");
    if (site.name === "reference") {
      await selector.selectOption(size);
    } else {
      await selector.click();
      await page.getByRole("option", { name: size, exact: true }).click();
    }
  };
  const capture = async (screen, extraMasks = []) => {
    await page.evaluate(() => document.fonts.ready);
    await page.screenshot({
      path: folder + "/" + theme + "-" + screen + ".png",
      animations: "disabled",
      mask: [
        page.getByText(site.originName, { exact: true }),
        page.getByText(site.email, { exact: true }),
        page.getByText(/Comparison User \d|^Browser fixture$/),
        page.getByText(/(?:comparison|browser)-\d+.*@movie.test/),
        page.locator("[role=alert]").getByText(/Welcome back/),
        ...extraMasks,
      ],
    });
  };
  try {
    await page.goto(site.base + site.login);
    await page.addStyleTag({
      content: "nextjs-portal{display:none!important}",
    });
    await page.getByRole("button", { name: "Sign in", exact: true }).waitFor();
    await capture("login", [page.getByText(/Sign in to (manage|access)/)]);
    await page.getByLabel("Email").fill(site.email);
    await page.locator("input[name=password]").fill(site.password);
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await page.waitForURL("**/admin");
    await page.getByRole("button", { name: "Toggle sidebar" }).waitFor();
    await capture("dashboard");
    await page.getByRole("link", { name: "Users", exact: true }).click();
    const row = page.getByRole("row").filter({ hasText: "Comparison User 0" });
    await row.waitFor();
    const time = page
      .locator("td")
      .filter({ hasText: /\d{1,2}\/\d{1,2}\/\d{2,4},/ });
    await capture("users", [time]);
    await changePageSize("5");
    await page.getByRole("button", { name: "Next", exact: true }).waitFor();
    await page.getByRole("button", { name: "Next", exact: true }).click();
    await page.getByText("Page 2 of 2", { exact: true }).waitFor();
    await capture("pagination", [time]);
    await changePageSize("15");
    await page.getByRole("button", { name: "Profile", exact: true }).click();
    await capture("profile", [page.getByRole("menu").locator("p")]);
    await page.keyboard.press("Escape");
    await page.getByRole("button", { name: "Toggle sidebar" }).click();
    await page.waitForFunction(
      () =>
        Math.round(
          document.querySelector("aside")?.getBoundingClientRect().width ?? 0,
        ) === 64,
    );
    await capture("collapsed", [time]);
    await page.getByRole("button", { name: "Toggle sidebar" }).click();

    await page.getByRole("button", { name: "New", exact: true }).click();
    await page.getByRole("dialog").getByLabel("Email").waitFor();
    await capture("user-create");
    await page.keyboard.press("Escape");
    await row.waitFor();
    const iconButtons = row.getByRole("button");
    await iconButtons.nth(1).hover();
    await page.getByRole("tooltip").waitFor();
    await capture("row-action", [time]);
    await iconButtons.nth(1).click();
    await page
      .getByRole("dialog")
      .getByLabel("Name", { exact: false })
      .first()
      .waitFor();
    await capture("user-edit", [
      page
        .getByRole("dialog")
        .locator(
          "input[name=email],input[name=displayName],input#email,input#displayName",
        ),
    ]);
    await page.keyboard.press("Escape");
    await iconButtons.last().click();
    await page
      .getByRole("dialog")
      .getByRole("button", { name: "Delete", exact: true })
      .waitFor();
    await capture("confirmation");
    await page.keyboard.press("Escape");

    await page.setViewportSize({ width: 390, height: 844 });
    await page.getByTestId("filters-toggle").click();
    await capture("mobile-filters", [time]);
    await page.getByRole("button", { name: "Toggle menu" }).click();
    await capture("mobile");
    console.log(
      site.name +
        " " +
        theme +
        ": captured login, dashboard, users, pagination, profile, collapsed sidebar, create/edit, row action, confirmation and mobile states",
    );
  } finally {
    await context.close();
  }
}
try {
  for (const site of [reference, target].filter(
    (site) =>
      !process.env.COMPARE_ONLY || site.name === process.env.COMPARE_ONLY,
  )) {
    const removeFixtures = await createFixtures(site);
    try {
      for (const theme of ["light", "dark"]) await compareScreens(site, theme);
    } finally {
      await removeFixtures();
    }
  }
} finally {
  await browser.close();
}
