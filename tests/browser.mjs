import assert from "node:assert/strict";

// Real Chromium run against the live stack. External provider pages are MOCKED with Playwright routes
// (clearly labelled below) because no authorized provider accounts exist yet; routes are used to
// exercise the real failover code in the player.
export async function verifyBrowser({
  front,
  movie,
  fixture,
  email,
  password,
}) {
  const { chromium } = await import("playwright").catch(() => {
    throw new Error(
      "Install Playwright in tests/ and its Chromium browser to enable browser verification",
    );
  });
  const browser = await chromium.launch({
    headless: process.env.HEADED !== "1",
    executablePath: process.env.CHROME_PATH || undefined,
  });
  const context = await browser.newContext({
    viewport: { width: 1280, height: 800 },
  });
  const page = await context.newPage();
  const problems = [];
  page.on("pageerror", (error) => problems.push("pageerror " + error.message));
  page.on("response", (response) => {
    if (response.url().startsWith(front) && response.status() >= 500)
      problems.push(response.status() + " " + response.url());
  });
  const mockPlayer = (name) => (route) =>
    route.fulfill({
      status: 200,
      contentType: "text/html",
      body:
        '<body style="margin:0;background:#123;color:#fff;font:20px sans-serif">MOCK ' +
        name +
        " player</body>",
    });
  const mocks = {
    dm: mockPlayer("Dailymotion"),
    rumble: mockPlayer("Rumble"),
    peer: mockPlayer("PeerTube"),
  };
  const hosts = {
    dm: "**/www.dailymotion.com/embed/**",
    rumble: "**/rumble.com/embed/**",
    peer: "**/peertube.*.example.org/**",
  };
  const mockAll = async () => {
    for (const key of Object.keys(hosts))
      await page.route(hosts[key], mocks[key]);
  };
  const blockHost = (key) =>
    page.route(hosts[key], (route) => route.abort("connectionrefused"));
  try {
    // ---- public watch page (mocked providers) ----
    await mockAll();
    await page.goto(front);
    await page
      .locator('a.movie-card[href="/movies/' + movie.id + '"]')
      .first()
      .waitFor();
    await page.screenshot({ path: "docs/evidence/home.png" });
    await page.setViewportSize({ width: 820, height: 1000 });
    await page.goto(front + "/movies/" + movie.id);
    await page.waitForFunction(
      () => document.querySelector(".detail-poster")?.naturalWidth > 0,
    );
    assert.ok(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= window.innerWidth + 1,
      ),
    );
    await page.screenshot({ path: "docs/evidence/details.png" });
    await page.setViewportSize({ width: 1280, height: 800 });
    await page.goto(front + "/watch/" + movie.id);
    const frames = page.locator("iframe.player");
    await frames.first().waitFor();
    await page
      .getByRole("status")
      .filter({ hasText: "Loading" })
      .waitFor({ state: "detached", timeout: 20000 });
    assert.equal(
      await frames.count(),
      1,
      "only one provider player is mounted",
    );
    assert.match(
      await frames.first().getAttribute("src"),
      /^https:\/\/www\.dailymotion\.com\/embed\/video\/x8abcde/,
    );
    assert.match(await frames.first().getAttribute("sandbox"), /allow-scripts/);
    await page.evaluate(() => {
      window.__moviePage = true;
    });
    await page.getByRole("button", { name: /Server 2/ }).click();
    await page.waitForFunction(() =>
      document
        .querySelector("iframe.player")
        ?.getAttribute("src")
        ?.startsWith("https://rumble.com/embed/v5abc12/"),
    );
    assert.equal(
      await frames.count(),
      1,
      "previous player is destroyed when switching",
    );
    assert.equal(
      await page.evaluate(() => window.__moviePage),
      true,
      "switching does not reload the page",
    );
    await page.getByRole("button", { name: /Server 3/ }).click();
    await page.waitForFunction(() =>
      document
        .querySelector("iframe.player")
        ?.getAttribute("src")
        ?.includes("/videos/embed/"),
    );
    await page.locator('[data-ad-placement="header"]').waitFor();

    // ---- automatic failover on a real network failure of the first provider ----
    await page.unroute(hosts.dm);
    await blockHost("dm");
    await page.goto(front + "/watch/" + movie.id);
    await page
      .getByText(/Switched to Rumble|Switched to/)
      .waitFor({ timeout: 40000 });
    await page.waitForFunction(() =>
      document
        .querySelector("iframe.player")
        ?.getAttribute("src")
        ?.startsWith("https://rumble.com/"),
    );
    assert.equal(await frames.count(), 1);

    // ---- every provider down -> unavailable state, then retry recovers ----
    await page.unroute(hosts.rumble);
    await page.unroute(hosts.peer);
    await blockHost("rumble");
    await blockHost("peer");
    await page.goto(front + "/watch/" + movie.id);
    await page
      .getByRole("alert")
      .filter({ hasText: "temporarily unavailable" })
      .waitFor({ timeout: 60000 });
    for (const key of Object.keys(hosts)) await page.unroute(hosts[key]);
    await mockAll();
    await page.getByRole("button", { name: "Try again" }).click();
    await frames.first().waitFor();
    await page
      .getByRole("status")
      .filter({ hasText: "Loading" })
      .waitFor({ state: "detached", timeout: 20000 });

    // ---- mobile layout ----
    await page.setViewportSize({ width: 375, height: 812 });
    await page.goto(front + "/watch/" + movie.id);
    await frames.first().waitFor();
    assert.ok(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= window.innerWidth + 1,
      ),
      "no horizontal scroll on mobile",
    );
    await page.screenshot({ path: "docs/evidence/mobile-mock.png" });
    await page.setViewportSize({ width: 1280, height: 800 });

    // ---- Localized catalog, metadata and in-place language switching ----
    await page
      .getByRole("status")
      .filter({ hasText: "Loading" })
      .waitFor({ state: "detached", timeout: 20000 });
    await frames.first().evaluate((frame) => {
      frame.dataset.languageTest = "active";
    });
    await page.getByRole("button", { name: "Language" }).click();
    await page.getByRole("menuitem", { name: "ខ្មែរ" }).click();
    await page.waitForFunction(() => document.documentElement.lang === "km");
    await page.getByRole("heading", { name: movie.title_km }).waitFor();
    await page
      .waitForResponse((response) => response.url().includes("_rsc="), {
        timeout: 5000,
      })
      .catch(() => {});
    assert.equal(
      await frames.first().getAttribute("data-language-test"),
      "active",
      "language switch retains the same player",
    );
    await page.evaluate(() => document.fonts.ready);
    assert.ok(
      await page.evaluate(() =>
        [...document.fonts].some(
          (font) =>
            font.family.includes("notoSansKhmer") && font.status === "loaded",
        ),
      ),
    );
    await page.screenshot({
      path: "docs/evidence/khmer-watch.png",
      animations: "disabled",
    });
    await page.goto(front + "/movies");
    await page.getByRole("button", { name: "ស្វែងរក", exact: true }).click();
    const search = page.getByRole("dialog").getByRole("combobox");
    await search.fill(movie.title_km);
    await page
      .getByRole("option", { name: movie.title_km, exact: true })
      .waitFor();
    await search.press("ArrowDown");
    assert.ok(await search.getAttribute("aria-activedescendant"));
    await search.press("Enter");
    await page.getByRole("heading", { name: movie.title_km }).waitFor();
    assert.match(await page.title(), /ភាពយន្តសាកល្បង/);
    assert.equal(
      await page.locator("link[rel=alternate][hreflang=km]").count(),
      1,
    );
    await page.reload();
    await page.getByRole("heading", { name: movie.title_km }).waitFor();

    // ---- English staff UI with a saved Khmer preference ----
    const staffLogin = await page.request.get(front + "/admin/login?lang=km");
    assert.match(await staffLogin.text(), /<html lang="en"/);
    await page.locator('footer a[href="/admin"]').click();
    await page.waitForURL("**/admin/login?*");
    await page.getByRole("heading", { name: "Welcome back" }).waitFor();
    assert.equal(
      await page.getByRole("button", { name: "Language", exact: true }).count(),
      0,
    );
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await page.getByText("Email is required", { exact: true }).waitFor();
    await page.getByLabel("Email").fill(email);
    await page
      .locator("input[name=password]")
      .fill("incorrect-password-only-for-verification");
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    await page.getByText("Invalid credentials", { exact: true }).waitFor();
    await page.locator("input[name=password]").fill(password);
    const loginResponse = page.waitForResponse(
      (response) =>
        response.url().endsWith("/api/v1/auth/login") && response.ok(),
    );
    await page.getByRole("button", { name: "Sign in", exact: true }).click();
    const loginBody = (await (await loginResponse).json()).data;
    await page.getByRole("heading", { name: "Dashboard" }).waitFor();
    const sidebar = page.getByRole("complementary", { name: "Admin sidebar" });
    await sidebar.getByRole("link", { name: "Users", exact: true }).click();
    await page.getByRole("heading", { name: "Users", exact: true }).waitFor();
    await page.getByRole("row").filter({ hasText: email }).waitFor();
    await page.getByText(/^\d+ entr(?:y|ies)$/).waitFor();
    await page.screenshot({
      path: "docs/evidence/english-admin-users.png",
      animations: "disabled",
      mask: [page.getByRole("row").filter({ hasText: email })],
    });
    await page.waitForFunction(() => document.documentElement.lang === "en");
    assert.equal(
      await page.getByRole("button", { name: "Language", exact: true }).count(),
      0,
    );
    assert.equal(
      (await context.cookies()).find((cookie) => cookie.name === "MOVIE_LOCALE")
        ?.value,
      "km",
    );
    assert.ok(loginBody.expiresIn <= 30);
    await page.waitForTimeout((loginBody.expiresIn + 1) * 1000);
    let refreshes = 0;
    let expired = 0;
    const monitor = (response) => {
      const url = response.url();
      if (url.endsWith("/api/v1/auth/refresh")) refreshes++;
      if (url.includes("/api/v1/admin/") && response.status() === 401)
        expired++;
    };
    page.on("response", monitor);
    await sidebar
      .getByRole("link", { name: "Dashboard", exact: true })
      .last()
      .click();
    await page.getByRole("heading", { name: "Dashboard" }).waitFor();
    await page.waitForFunction(
      () =>
        document.querySelectorAll("main p.tabular-nums").length >= 5 &&
        [...document.querySelectorAll("main p.tabular-nums")].every(
          (node) => node.textContent !== "—",
        ),
    );
    page.off("response", monitor);
    assert.ok(
      expired > 1,
      "dashboard generated concurrent expired-token responses",
    );
    assert.equal(refreshes, 1);
    console.log(
      "PASS Chromium English staff login and concurrent refresh (" +
        expired +
        " expired requests, one exchange)",
    );

    for (const [label, heading] of [
      ["Roles", "Roles"],
      ["Movies", "Movies"],
      ["Genres", "Genres"],
      ["Video providers", "Video providers"],
      ["Media assets", "Media assets"],
      ["Advertisements", "Advertisements"],
      ["Settings", "Settings"],
      ["Audit logs", "Audit logs"],
    ]) {
      await sidebar.getByRole("link", { name: label, exact: true }).click();
      await page.getByRole("heading", { name: heading, exact: true }).waitFor();
      assert.equal(await page.locator("html").getAttribute("lang"), "en");
    }
    await page.setViewportSize({ width: 390, height: 844 });
    await page.getByRole("button", { name: "Toggle menu" }).click();
    await sidebar.getByRole("link", { name: "Users", exact: true }).waitFor();
    await page.screenshot({
      path: "docs/evidence/english-admin-mobile-sidebar.png",
      animations: "disabled",
    });
    await sidebar.getByRole("link", { name: "Users", exact: true }).click();
    await page.getByRole("heading", { name: "Users" }).waitFor();
    assert.ok(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= window.innerWidth + 1,
      ),
    );
    await page.setViewportSize({ width: 1440, height: 900 });
    await page.getByRole("button", { name: "Theme", exact: true }).click();
    await page.getByRole("menuitem", { name: "Dark", exact: true }).click();
    await page.waitForFunction(() =>
      document.documentElement.classList.contains("dark"),
    );
    await page.getByRole("button", { name: "Theme", exact: true }).click();
    await page.getByRole("menuitem", { name: "Light", exact: true }).click();
    await page.waitForFunction(
      () => !document.documentElement.classList.contains("dark"),
    );
    await page.getByRole("button", { name: "Toggle sidebar" }).click();
    await page.waitForFunction(
      () =>
        Math.round(
          document
            .querySelector('aside[aria-label="Admin sidebar"]')
            .getBoundingClientRect().width,
        ) === 64,
    );
    await page.getByRole("button", { name: "Toggle sidebar" }).click();

    const newRecord = () =>
      page.getByRole("button", { name: "New", exact: true }).click();
    const editRecord = async (row, action = "Edit") => {
      await row.getByRole("button", { name: "Actions", exact: true }).click();
      await page.getByRole("menuitem", { name: action, exact: true }).click();
    };
    const temporary = "browser-" + Date.now();
    const browserEmail = temporary + "@movie.test";
    const form = () => page.getByRole("dialog");
    await newRecord();
    await form().getByLabel("Email").fill(browserEmail);
    await form()
      .getByLabel("Name", { exact: false })
      .first()
      .fill("Browser fixture");
    await form()
      .getByLabel("Password", { exact: false })
      .first()
      .fill("Sample-browser-password-299");
    await form()
      .getByRole("button", { name: "Create user", exact: true })
      .click();
    const userRow = page.getByRole("row").filter({ hasText: browserEmail });
    await userRow.waitFor();
    await userRow.getByRole("button", { name: "Edit user" }).click();
    await form()
      .getByLabel("Name", { exact: false })
      .first()
      .fill("Updated fixture");
    await form()
      .getByRole("button", { name: "Update user", exact: true })
      .click();
    await userRow.getByText("Updated fixture").waitFor();
    const editorContext = await browser.newContext({
      viewport: { width: 1280, height: 800 },
    });
    try {
      const editorPage = await editorContext.newPage();
      await editorPage.goto(front + "/admin/login?next=/admin/profile");
      await editorPage.getByLabel("Email").fill(browserEmail);
      await editorPage
        .locator("input[name=password]")
        .fill("Sample-browser-password-299");
      await editorPage
        .getByRole("button", { name: "Sign in", exact: true })
        .click();
      await editorPage
        .getByRole("heading", { name: "Information", exact: true })
        .waitFor();
      await editorPage
        .getByRole("button", { name: "Change", exact: true })
        .click();
      await editorPage
        .getByLabel("Current password")
        .fill("Sample-browser-password-299");
      await editorPage
        .locator("input[name=newPassword]")
        .fill("Sample-browser-updated-544");
      await editorPage
        .getByLabel("Confirm new password")
        .fill("Sample-browser-updated-544");
      await editorPage
        .getByRole("button", { name: "Change password", exact: true })
        .click();
      await editorPage.getByText("Password changed", { exact: true }).waitFor();
      await editorPage.reload();
      await editorPage
        .getByRole("heading", { name: "Information", exact: true })
        .waitFor();
    } finally {
      await editorContext.close();
    }

    await page
      .getByPlaceholder("Search by name or email...")
      .fill(browserEmail);
    await page
      .getByRole("row")
      .filter({ hasText: email })
      .waitFor({ state: "detached" });
    await userRow.getByRole("button", { name: "Delete User" }).click();
    await form().getByRole("button", { name: "Delete", exact: true }).click();
    await userRow.waitFor({ state: "detached" });

    const go = async (title) => {
      await sidebar.getByRole("link", { name: title, exact: true }).click();
      await page.getByRole("heading", { name: title, exact: true }).waitFor();
    };
    await go("Roles");
    await newRecord();
    await form().getByLabel("Name").fill("Browser verification");
    await form()
      .getByLabel("Code")
      .fill("BROWSER_" + Date.now());
    await form().getByRole("combobox", { name: "Permissions" }).click();
    await page.getByText("View movies", { exact: true }).click();
    await page.keyboard.press("Escape");
    await form()
      .getByRole("button", { name: "Create role", exact: true })
      .click();
    const roleRow = page
      .getByRole("row")
      .filter({ hasText: "Browser verification" });
    await roleRow.waitFor();
    await roleRow.getByRole("button", { name: "Delete role" }).click();
    await form().getByRole("button", { name: "Delete", exact: true }).click();
    await roleRow.waitFor({ state: "detached" });

    await go("Genres");
    await newRecord();
    await form().getByLabel("Name (English)").fill(temporary);
    await form().getByRole("button", { name: "ខ្មែរ" }).click();
    await form().getByLabel("Name (Khmer)").fill("ប្រភេទសាកល្បង");
    await form()
      .getByRole("button", { name: /Create Genre/i })
      .click();
    const genreRow = page.getByRole("row").filter({ hasText: temporary });
    await genreRow.waitFor();
    await editRecord(genreRow, "Delete");
    await form().getByRole("button", { name: "Delete", exact: true }).click();
    await genreRow.waitFor({ state: "detached" });

    await go("Video providers");
    for (const name of ["Dailymotion", "Rumble", "PeerTube"])
      await page.getByRole("row").filter({ hasText: name }).waitFor();
    await page
      .getByRole("row")
      .filter({ hasText: "PeerTube" })
      .getByRole("button", { name: "Edit" })
      .click();
    await form()
      .getByLabel(/Approved PeerTube/)
      .waitFor();
    await form().getByRole("button", { name: "Cancel" }).click();
    await go("Advertisements");
    await newRecord();
    await form().getByLabel("Title (English)").fill(temporary);
    await form().getByLabel("Slot ID").fill(temporary);
    await form()
      .getByLabel("Banner", { exact: true })
      .setInputFiles({
        name: "advertisement.png",
        mimeType: "image/png",
        buffer: fixture("advertisement.png"),
      });
    await form().getByRole("img", { name: "Banner" }).waitFor();
    await form().getByRole("button", { name: "Create advertisement" }).click();
    const adRow = page.getByRole("row").filter({ hasText: temporary });
    await adRow.waitFor();
    await editRecord(adRow, "Delete");
    await form().getByRole("button", { name: "Delete", exact: true }).click();
    await adRow.waitFor({ state: "detached" });

    await go("Movies");
    await newRecord();
    await form().getByLabel("Title (English)").fill(temporary);
    await form()
      .getByLabel("Description (English)")
      .fill("A temporary browser verification movie.");
    await form().getByRole("button", { name: "ខ្មែរ" }).click();
    await form().getByLabel("Title (Khmer)").fill("ភាពយន្តសាកល្បង");
    await form()
      .getByLabel("Description (Khmer)")
      .fill("សម្រាប់ការផ្ទៀងផ្ទាត់។");
    await form()
      .getByLabel("Poster", { exact: true })
      .setInputFiles({
        name: "poster.png",
        mimeType: "image/png",
        buffer: fixture("poster.png"),
      });
    await form().getByRole("img", { name: "Poster" }).waitFor();
    await form()
      .getByRole("button", { name: "Create movie", exact: true })
      .click();
    const movieRow = page.getByRole("row").filter({ hasText: temporary });
    await movieRow.waitFor();
    await page.getByRole("combobox").filter({ hasText: /^All$/ }).click();
    await page.getByRole("option", { name: "Published", exact: true }).click();
    await movieRow.waitFor({ state: "detached" });
    await page
      .getByRole("combobox")
      .filter({ hasText: /^Published$/ })
      .click();
    await page.getByRole("option", { name: "Draft", exact: true }).click();
    await movieRow.waitFor();
    await page
      .getByRole("combobox")
      .filter({ hasText: /^Draft$/ })
      .click();
    await page.getByRole("option", { name: "All", exact: true }).click();
    await movieRow.waitFor();
    await editRecord(movieRow, "Video sources");
    await page
      .getByLabel("Video URL or ID")
      .fill("https://www.dailymotion.com/video/x8abcde");
    await page.getByRole("button", { name: "Add source", exact: true }).click();
    await page.getByRole("row").filter({ hasText: "Dailymotion" }).waitFor();
    await page.getByRole("button", { name: "Close", exact: true }).click();
    await editRecord(movieRow, "Edit");
    await form().getByLabel("Published", { exact: true }).check();
    await form()
      .getByRole("button", { name: "Update movie", exact: true })
      .click();
    await movieRow.getByText("Published", { exact: true }).waitFor();
    await editRecord(movieRow, "Delete");
    await form().getByRole("button", { name: "Delete", exact: true }).click();
    await movieRow.waitFor({ state: "detached" });

    for (const title of ["Media assets", "Settings", "Audit logs"])
      await go(title);
    await page.getByRole("button", { name: "Profile", exact: true }).click();
    await page.getByRole("menuitem", { name: "Profile", exact: true }).click();
    await page
      .getByRole("heading", { name: "Information", exact: true })
      .waitFor();
    await page.getByRole("button", { name: "Profile", exact: true }).click();
    await page.getByRole("menuitem", { name: "Log out", exact: true }).click();
    await form().getByRole("button", { name: "Log out", exact: true }).click();
    await page.waitForURL("**/admin/login");
    await page.goto(front + "/movies");
    await page.waitForFunction(() => document.documentElement.lang === "km");
    await page.getByRole("button", { name: "ភាសា", exact: true }).waitFor();
    console.log(
      "PASS Chromium English administration, theme switching, profile password change, CRUD and Khmer public preference after logout",
    );
    assert.deepEqual(problems, []);
  } finally {
    await browser.close();
  }
}
