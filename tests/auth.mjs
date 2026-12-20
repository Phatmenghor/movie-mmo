import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { setTimeout as delay } from "node:timers/promises";

import { loadVerificationEnvironment } from "./verification-environment.mjs";

const credentials = loadVerificationEnvironment();
assert.equal(
  process.env.COMPOSE_PROJECT_NAME,
  "movie-verification",
  "Run against the isolated verification stack",
);
const front = "http://localhost:" + process.env.FRONTEND_PORT;
const authPath = "/api/v1/auth/";
const password = credentials.adminPassword;
const adminEmail = process.env.APP_ADMIN_EMAIL;
const testEmail = "auth-" + Date.now() + "@movie.test";
const starter = "Verification-password-3941";
const changed = "Verification-updated-8423";
const csrf = { "X-Requested-With": "ShadowMovies" };

async function call(
  path,
  status,
  { method = "GET", data, session, cookie, locale = "en", headers = {} } = {},
) {
  const all = new Headers({ "Accept-Language": locale, ...headers });
  if (data) all.set("Content-Type", "application/json");
  if (session) all.set("Authorization", "Bearer " + session.access);
  if (cookie) all.set("Cookie", cookie);
  const response = await fetch(front + path, {
    method,
    headers: all,
    body: data ? JSON.stringify(data) : undefined,
  });
  const body = await response.json();
  assert.equal(
    response.status,
    status,
    method + " " + path + " " + body.message,
  );
  return {
    body,
    cookie: response.headers.get("set-cookie"),
    access: body.data?.accessToken,
  };
}

async function login(email, supplied, status = 200, locale = "en") {
  const result = await call(authPath + "login", status, {
    method: "POST",
    data: { email, password: supplied },
    headers: csrf,
    locale,
  });
  if (status !== 200) return result;
  assert.match(result.cookie, /HttpOnly/i);
  assert.match(result.cookie, /SameSite=Strict/i);
  assert.doesNotMatch(JSON.stringify(result.body), /refreshToken/);
  return { ...result, cookie: result.cookie.split(";")[0] };
}

async function refresh(session, status = 200, locale = "en") {
  const next = await call(authPath + "refresh", status, {
    method: "POST",
    cookie: session.cookie,
    headers: csrf,
    locale,
  });
  assert.equal(next.body.success, status === 200);
  if (status !== 200) {
    assert.equal(next.body.data.errorCode, "SESSION_EXPIRED");
    assert.match(next.cookie, /Max-Age=0/);
  }
  return { ...next, cookie: next.cookie.split(";")[0] };
}

let admin = await login(adminEmail, password);
async function adminCall(path, status, options = {}) {
  admin = await refresh(admin);
  return call("/api/v1/admin/" + path, status, { ...options, session: admin });
}
let userId, roleId;

try {
  const denied = await login(adminEmail, starter, 401, "km");
  assert.equal(denied.body.data.errorCode, "INVALID_CREDENTIALS");
  assert.equal(denied.body.message, "Invalid credentials");
  const missing = await call("/api/v1/movies/9223372036854775807", 404, {
    locale: "km",
  });
  assert.equal(missing.body.data.errorCode, "MOVIE_NOT_FOUND");
  assert.match(missing.body.message, /[\u1780-\u17ff]/);
  await call("/api/v1/admin/users/all", 401, { method: "POST", data: {} });
  await call(authPath + "refresh", 403, {
    method: "POST",
    cookie: admin.cookie,
  });
  await call(authPath + "refresh", 403, {
    method: "POST",
    cookie: admin.cookie,
    headers: { ...csrf, Origin: "https://unrelated.example" },
  });
  console.log(
    "PASS login validation, anonymous API and cookie request protection",
  );

  const role = await adminCall("roles", 201, {
    method: "POST",
    data: {
      name: "Verification film reader",
      code: "TEST_" + Date.now(),
    },
  });
  roleId = role.body.data.id;
  assert.equal(Object.hasOwn(role.body.data, "permissions"), false);
  await adminCall("permissions", 404);
  const created = await adminCall("users", 201, {
    method: "POST",
    data: {
      email: testEmail,
      displayName: "Verification Staff",
      password: starter,
      role: role.body.data.code,
    },
  });
  userId = created.body.data.id;
  assert.match(userId, /^[\da-f]{8}(?:-[\da-f]{4}){3}-[\da-f]{12}$/);
  assert.equal(JSON.stringify(created.body).includes("password_hash"), false);
  const search = await adminCall("users/all", 200, {
    method: "POST",
    data: {
      pageNo: 1,
      pageSize: 5,
      search: "Verification Staff",
      sortBy: "email",
      sortDirection: "ASC",
    },
  });
  assert.equal(search.body.data.content[0].id, userId);
  const custom = await login(testEmail, starter, 200, "km");
  assert.equal(custom.body.data.user.adminAccess, false);
  assert.equal(Object.hasOwn(custom.body.data.user, "permissions"), false);
  await call("/api/v1/admin/movies/all", 403, {
    method: "POST",
    session: custom,
    data: {},
  });
  await call("/api/v1/admin/movies", 403, {
    method: "POST",
    session: custom,
    data: {
      title: "Unauthorized fixture",
      synopsis: "A valid request exercises permission enforcement.",
      release_year: 2026,
      rating: 5,
    },
  });
  await call("/api/v1/admin/roles/all", 403, {
    method: "POST",
    session: custom,
    data: {},
  });
  await call("/api/v1/users/profile", 200, { session: custom });
  await adminCall("users/" + userId, 200, {
    method: "PUT",
    data: { status: "INACTIVE" },
  });
  await refresh(custom, 401, "km");
  await login(testEmail, starter, 401);
  await adminCall("users/" + userId, 200, {
    method: "PUT",
    data: { status: "ACTIVE" },
  });
  console.log(
    "PASS UUID user listing, role assignment, permission decisions, disablement and refresh revocation",
  );

  let first = await login(testEmail, starter);
  const original = first;
  first = await refresh(first);
  assert.notEqual(first.cookie, original.cookie);
  await refresh(original, 401);
  await refresh(first, 401);
  await call("/api/v1/users/profile", 401, { session: first });
  console.log(
    "PASS token rotation, refresh reuse detection and family revocation",
  );

  let primary = await login(testEmail, starter);
  const secondary = await login(testEmail, starter);
  await call("/api/v1/users/change-password", 400, {
    method: "POST",
    session: primary,
    data: {
      currentPassword: "Incorrect-current-password",
      newPassword: changed,
    },
  });
  await call("/api/v1/users/change-password", 200, {
    method: "POST",
    session: primary,
    data: { currentPassword: starter, newPassword: changed },
  });
  await refresh(secondary, 401);
  primary = await refresh(primary);
  await login(testEmail, starter, 401);
  let reset = await adminCall("users/" + userId + "/reset-password", 200, {
    method: "POST",
  });
  await refresh(primary, 401);
  primary = await login(testEmail, reset.body.data.defaultPassword);
  const logout = await call(authPath + "logout", 200, {
    method: "POST",
    session: primary,
    cookie: primary.cookie,
    headers: csrf,
  });
  assert.match(logout.cookie, /Max-Age=0/);
  await call("/api/v1/users/profile", 401, { session: primary });
  await refresh(primary, 401);
  console.log(
    "PASS password change, other-session invalidation, password reset and logout",
  );

  let expiring = await login(testEmail, reset.body.data.defaultPassword);
  const ttl = expiring.body.data.expiresIn;
  assert.ok(
    ttl <= 30,
    "Use ACCESS_TOKEN_TTL_MS <= 30000 in the isolated verification stack",
  );
  await delay((ttl + 1) * 1000);
  await call("/api/v1/users/profile", 401, { session: expiring });
  expiring = await refresh(expiring, 200, "km");
  await call("/api/v1/users/profile", 200, { session: expiring, locale: "km" });
  // Advance only the fixture's persisted session expiry. No production clock or TTL is changed.
  assert.match(testEmail, /^auth-\d+@movie\.test$/);
  execFileSync(
    "deploy/scripts/compose.sh",
    [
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
      "-c",
      "UPDATE auth_sessions SET expires_at=now()-interval '1 second' WHERE user_id=(SELECT id FROM users WHERE email='" +
        testEmail +
        "')",
    ],
    { stdio: "ignore" },
  );
  await refresh(expiring, 401);
  console.log(
    "PASS natural access expiry, locale-independent staff refresh and persisted refresh expiry",
  );
} finally {
  // The dedicated credential may have expired during the timing check.
  admin = await login(adminEmail, password);
  if (userId) await adminCall("users/" + userId, 200, { method: "DELETE" });
  if (roleId) await adminCall("roles/" + roleId, 200, { method: "DELETE" });
}
