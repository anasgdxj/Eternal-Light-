import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const workflowPath = new URL("../../.github/workflows/cloudflare-pages-deploy.yml", import.meta.url);

test("Cloudflare production deploy is restricted to main website changes", () => {
  const workflow = readFileSync(workflowPath, "utf8");
  assert.match(workflow, /branches:\s*\n\s+- main/);
  assert.match(workflow, /website\/\*\*/);
  assert.match(workflow, /functions\/\*\*/);
  assert.match(workflow, /migrations\/noor-alabad-public-site\/\*\*/);
  assert.match(workflow, /workflow_dispatch:/);
});

test("deployment uses Wrangler v4 from the repository root", () => {
  const workflow = readFileSync(workflowPath, "utf8");
  assert.match(workflow, /cloudflare\/wrangler-action@v4/);
  assert.match(workflow, /workingDirectory:\s*["']?\.\s*["']?$/m);
  assert.match(workflow, /pages deploy website --project-name=noor-alabad --branch=main/);
});

test("deployment requires the scoped Cloudflare API token and skips safely when absent", () => {
  const workflow = readFileSync(workflowPath, "utf8");
  assert.match(workflow, /secrets\.CLOUDFLARE_API_TOKEN/);
  assert.match(workflow, /configured=false/);
  assert.match(workflow, /configured == 'true'/);
  assert.match(workflow, /Cloudflare Pages.*Edit/i);
  assert.doesNotMatch(workflow, /apiToken:\s*["'][^$]/);
});

test("production deploys are serialized to prevent overlapping uploads", () => {
  const workflow = readFileSync(workflowPath, "utf8");
  assert.match(workflow, /group:\s*cloudflare-pages-production/);
  assert.match(workflow, /cancel-in-progress:\s*false/);
});
