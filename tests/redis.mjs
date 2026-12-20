import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { setTimeout as delay } from "node:timers/promises";

assert.equal(process.env.COMPOSE_PROJECT_NAME, "movie-verification");
const compose = (...args) =>
  execFileSync("deploy/scripts/compose.sh", args, { encoding: "utf8" }).trim();
const redis = (...args) =>
  compose("exec", "-T", "redis", "redis-cli", "--raw", ...args);
const sql = (statement) =>
  compose(
    "exec",
    "-T",
    "postgres",
    "psql",
    "-U",
    "movie",
    "-At",
    "-v",
    "ON_ERROR_STOP=1",
    "-c",
    statement,
  );
const version = () => sql("SELECT revision FROM public_cache_revision");
const home = async () => {
  const response = await fetch(
    "http://localhost:" + process.env.BACKEND_PORT + "/api/v1/movies/home",
  );
  assert.equal(response.status, 200);
  return (await response.json()).data;
};
const key = () => "shadowmovies:v2:" + version() + ":home";
const data = await home();
assert.deepEqual(JSON.parse(redis("GET", key())), data);
assert.ok(Number(redis("TTL", key())) > 0);
const hits = () =>
  Number(redis("INFO", "stats").match(/keyspace_hits:(\d+)/)[1]);
const before = hits();
await home();
assert.ok(hits() > before);
for (const [table, field] of [
  ["movies", "title"],
  ["genres", "name"],
  ["ads", "title"],
  ["video_providers", "enabled"],
  ["video_provider_health", "health_status"],
]) {
  const old = version();
  sql("UPDATE " + table + " SET " + field + "=" + field);
  assert.notEqual(version(), old, table);
}
try {
  compose("stop", "redis");
  sql("UPDATE genres SET name=name");
  assert.deepEqual(await home(), data);
} finally {
  compose("up", "-d", "--wait", "redis");
}
const start = Date.now();
let value;
do {
  await delay(1000);
  assert.deepEqual(await home(), data);
  value = redis("GET", key());
} while (!value && Date.now() - start < 30000);
assert.ok(
  value,
  "cache did not recover within 30 seconds of Redis becoming healthy",
);
assert.deepEqual(JSON.parse(value), data);
console.log("Redis repopulated after", Date.now() - start, "ms");
assert.ok(
  redis("--scan")
    .split("\n")
    .every((k) => k.startsWith("shadowmovies:")),
);
console.log(
  "PASSED Redis hits, TTL, invalidation, isolation, offline fallback and recovery",
);
