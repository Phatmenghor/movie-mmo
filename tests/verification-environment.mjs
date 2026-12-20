import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";

export function loadVerificationEnvironment() {
  assert.equal(process.env.COMPOSE_PROJECT_NAME, "movie-verification");
  const { services } = JSON.parse(
    execFileSync("deploy/scripts/compose.sh", ["config", "--format", "json"], {
      encoding: "utf8",
    }),
  );
  const backend = services.backend.environment;
  const storage = services["media-storage"].environment;
  return {
    adminPassword: backend.APP_ADMIN_PASSWORD,
    mediaKey: backend.MEDIA_KEY,
    storageAdminKey: storage.STORAGE_ADMIN_KEY,
  };
}
