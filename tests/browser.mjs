import assert from 'node:assert/strict';

// Real Chromium run against the live stack. External provider pages are MOCKED with Playwright routes
// (clearly labelled below) because no authorized provider accounts exist yet; routes are used to
// exercise the real failover code in the player.
export async function verifyBrowser({ front, movie, fixture, email, password }) {
  const { chromium } = await import('playwright').catch(() => {
    throw new Error('Install Playwright in tests/ and its Chromium browser to enable browser verification');
  });
  const browser = await chromium.launch({ headless: process.env.HEADED !== '1', executablePath: process.env.CHROME_PATH || undefined });
  const context = await browser.newContext({ viewport: { width: 1280, height: 800 } });
  const page = await context.newPage();
  const problems = [];
  page.on('pageerror', error => problems.push('pageerror ' + error.message));
  page.on('response', response => {
    if (response.url().startsWith(front) && response.status() >= 500) problems.push(response.status() + ' ' + response.url());
  });
  const mockPlayer = name => route => route.fulfill({ status: 200, contentType: 'text/html', body: '<body style="margin:0;background:#123;color:#fff;font:20px sans-serif">MOCK ' + name + ' player</body>' });
  const mocks = { dm: mockPlayer('Dailymotion'), rumble: mockPlayer('Rumble'), peer: mockPlayer('PeerTube') };
  const hosts = { dm: '**/www.dailymotion.com/embed/**', rumble: '**/rumble.com/embed/**', peer: '**/peertube.*.example.org/**' };
  const mockAll = async () => { for (const key of Object.keys(hosts)) await page.route(hosts[key], mocks[key]); };
  const blockHost = key => page.route(hosts[key], route => route.abort('connectionrefused'));
  try {
    // ---- public watch page (mocked providers) ----
    await mockAll();
    await page.goto(front + '/watch/' + movie.id);
    const frames = page.locator('iframe.player');
    await frames.first().waitFor();
    await page.getByRole('status').filter({ hasText: 'Loading' }).waitFor({ state: 'detached', timeout: 20000 });
    assert.equal(await frames.count(), 1, 'only one provider player is mounted');
    assert.match(await frames.first().getAttribute('src'), /^https:\/\/www\.dailymotion\.com\/embed\/video\/x8abcde/);
    assert.match(await frames.first().getAttribute('sandbox'), /allow-scripts/);
    await page.evaluate(() => { window.__moviePage = true; });
    await page.getByRole('button', { name: /Server 2/ }).click();
    await page.waitForFunction(() => document.querySelector('iframe.player')?.getAttribute('src')?.startsWith('https://rumble.com/embed/v5abc12/'));
    assert.equal(await frames.count(), 1, 'previous player is destroyed when switching');
    assert.equal(await page.evaluate(() => window.__moviePage), true, 'switching does not reload the page');
    await page.getByRole('button', { name: /Server 3/ }).click();
    await page.waitForFunction(() => document.querySelector('iframe.player')?.getAttribute('src')?.includes('/videos/embed/') );
    await page.locator('[data-ad-placement="header"]').waitFor();

    // ---- automatic failover on a real network failure of the first provider ----
    await page.unroute(hosts.dm);
    await blockHost('dm');
    await page.goto(front + '/watch/' + movie.id);
    await page.getByText(/Switched to Rumble|Switched to/).waitFor({ timeout: 40000 });
    await page.waitForFunction(() => document.querySelector('iframe.player')?.getAttribute('src')?.startsWith('https://rumble.com/'));
    assert.equal(await frames.count(), 1);

    // ---- every provider down -> unavailable state, then retry recovers ----
    await page.unroute(hosts.rumble); await page.unroute(hosts.peer);
    await blockHost('rumble'); await blockHost('peer');
    await page.goto(front + '/watch/' + movie.id);
    await page.getByRole('alert').filter({ hasText: 'temporarily unavailable' }).waitFor({ timeout: 60000 });
    for (const key of Object.keys(hosts)) await page.unroute(hosts[key]);
    await mockAll();
    await page.getByRole('button', { name: 'Try again' }).click();
    await frames.first().waitFor();
    await page.getByRole('status').filter({ hasText: 'Loading' }).waitFor({ state: 'detached', timeout: 20000 });

    // ---- mobile layout ----
    await page.setViewportSize({ width: 375, height: 812 });
    await page.goto(front + '/watch/' + movie.id);
    await frames.first().waitFor();
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1), 'no horizontal scroll on mobile');
    await page.setViewportSize({ width: 1280, height: 800 });

    // ---- admin ----
    await page.goto(front + '/admin');
    await page.waitForURL('**/admin/login');
    await page.getByLabel('Email').fill(email);
    await page.getByLabel('Password').fill(password);
    await page.getByRole('button', { name: 'Sign in' }).click();
    await page.getByRole('heading', { name: 'Admin dashboard' }).waitFor();
    await page.getByText(/Images \d+ · .* \(Base64\)/).waitFor();
    await page.getByRole('button', { name: 'Providers', exact: true }).click();
    for (const name of ['Dailymotion', 'Rumble', 'PeerTube']) await page.locator('[data-provider]').filter({ hasText: name }).first().waitFor();
    await page.getByRole('button', { name: 'Test connection' }).first().click();
    await page.getByRole('status').filter({ hasText: /Dailymotion (is reachable|check failed)/ }).waitFor();
    await page.getByRole('button', { name: 'Ads', exact: true }).click();
    await page.getByText('Verify header edited', { exact: true }).waitFor();
    await page.getByRole('button', { name: 'Movies', exact: true }).click();
    await page.getByRole('button', { name: 'Add movie' }).click();
    const title = 'Browser verification ' + Date.now();
    await page.getByLabel('Title', { exact: true }).fill(title);
    await page.getByLabel('Synopsis').fill('A temporary browser verification movie.');
    const picture = (label, name, mimeType) => page.getByLabel(label, { exact: true }).setInputFiles({ name, mimeType, buffer: fixture(name) });
    await picture('Poster', 'poster.png', 'image/png');
    await page.getByRole('img', { name: 'Poster preview' }).waitFor();
    await picture('Banner', 'banner.webp', 'image/webp');
    await picture('Thumbnail', 'thumbnail.jpg', 'image/jpeg');
    await page.getByRole('img', { name: 'Thumbnail preview' }).waitFor();
    await page.getByLabel('Featured').check();
    await page.getByRole('button', { name: 'Save', exact: true }).click();
    const row = page.getByRole('row').filter({ hasText: title });
    await row.waitFor();
    await row.getByRole('button', { name: 'Sources' }).click();
    await page.getByLabel('Video URL').fill('https://www.dailymotion.com/video/x8abcde');
    await page.getByRole('button', { name: /Validate/ }).click();
    await page.getByText(/Recognized DAILYMOTION/).waitFor();
    await page.locator('iframe.preview-frame').waitFor();
    await page.getByRole('button', { name: 'Add source' }).click();
    const source = page.locator('[data-source]').first();
    await source.waitFor();
    await page.getByLabel('Provider').selectOption('RUMBLE');
    await page.getByLabel('Video URL').fill('https://rumble.com/v5abc12-page.html');
    await page.getByRole('button', { name: 'Add source' }).click();
    await page.getByRole('alert').filter({ hasText: 'embed' }).waitFor();
    await page.getByLabel('Video URL').fill('https://rumble.com/embed/v5abc12/');
    await page.getByRole('button', { name: 'Add source' }).click();
    await page.locator('[data-source]').nth(1).waitFor();
    await source.getByRole('button', { name: 'Disable' }).click();
    await source.getByText('Disabled').waitFor();
    await source.getByRole('button', { name: 'Enable' }).click();
    await source.getByText('Enabled').waitFor();
    await page.reload();
    await page.getByRole('button', { name: 'Back to movies' }).isVisible().catch(() => {});
    await page.goto(front + '/admin');
    await page.getByRole('heading', { name: 'Admin dashboard' }).waitFor();
    const again = page.getByRole('row').filter({ hasText: title });
    await again.getByText('2 sources').waitFor();
    await again.getByRole('button', { name: 'Edit' }).click();
    await page.getByLabel('Published', { exact: true }).check();
    await page.getByRole('button', { name: 'Save', exact: true }).click();
    await again.getByText('Published').waitFor();
    page.once('dialog', dialog => dialog.accept());
    await again.getByRole('button', { name: 'Delete' }).click();
    await again.waitFor({ state: 'detached' });
    await page.getByRole('button', { name: 'Sign out' }).click();
    await page.waitForURL('**/admin/login');
    assert.deepEqual(problems, []);
  } finally {
    await browser.close();
  }
}
