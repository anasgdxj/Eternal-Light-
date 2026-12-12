import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";

const workflowPath = new URL("../../.github/workflows/cloudflare-release-distribution.yml", import.meta.url);
const duplicateWorkflowPath = new URL("../../.github/workflows/cloudflare-pages-deploy.yml", import.meta.url);

test("the single Cloudflare production pipeline handles all public-site and Pages Function changes", () => {
  const workflow = readFileSync(workflowPath, "utf8");
  assert.match(workflow, /branches:\s*\n\s+- main/);
  for (const path of [
    '      - "website/**"',
    '      - "functions/**"',
    '      - "migrations/noor-alabad-public-site/**"',
    '      - "wrangler.toml"'
  ]) {
    assert.ok(workflow.includes(path), "Missing production deployment trigger: " + path);
  }
});

test("the production pipeline prepares and validates the signed APK and update manifest before deploying", () => {
  const workflow = readFileSync(workflowPath, "utf8");
  assert.match(workflow, /gh release download/);
  assert.match(workflow, /Generate public update manifest/);
  assert.match(workflow, /Validate published assets/);
  assert.match(workflow, /sha256/);
  assert.match(workflow, /wrangler pages deploy website --project-name noor-alabad --branch main/);
  assert.match(workflow, /group:\s*noor-cloudflare-production/);
  assert.match(workflow, /cancel-in-progress:\s*false/);
});

test("automatic website deployments never send duplicate Telegram release announcements", () => {
  const workflow = readFileSync(workflowPath, "utf8");
  assert.match(workflow, /if:\s*github\.event_name == 'workflow_run' \|\| github\.event_name == 'workflow_dispatch'/);
  assert.match(workflow, /Send the signed APK and release details to Telegram/);
});

test("the duplicate static-only Cloudflare deployment workflow is removed", () => {
  assert.equal(existsSync(duplicateWorkflowPath), false);
});
