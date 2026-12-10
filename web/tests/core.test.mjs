import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

const WEB_ROOT = path.resolve(import.meta.dirname, "..");

function walkFiles(dir) {
  const results = [];
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      results.push(...walkFiles(full));
    } else if (/\.(ts|tsx)$/.test(entry.name)) {
      results.push(full);
    }
  }
  return results;
}

test("web source contains zero Firebase imports or SDK references", () => {
  const srcFiles = walkFiles(path.join(WEB_ROOT, "src"));
  assert.ok(srcFiles.length >= 6, "Expected web source files");
  for (const file of srcFiles) {
    const content = fs.readFileSync(file, "utf8");
    assert.equal(
      /from\s+["']firebase/i.test(content),
      false,
      `Unexpected Firebase import in ${path.relative(WEB_ROOT, file)}`
    );
    assert.equal(
      /VITE_FIREBASE_/i.test(content),
      false,
      `Unexpected Firebase env var in ${path.relative(WEB_ROOT, file)}`
    );
  }
});

test("web environment example exposes only public Supabase variables", () => {
  const envExample = fs.readFileSync(path.join(WEB_ROOT, ".env.example"), "utf8");
  assert.match(envExample, /^VITE_SUPABASE_URL=/m);
  assert.match(envExample, /^VITE_SUPABASE_ANON_KEY=/m);
  assert.equal(/^GEMINI_API_KEY=/m.test(envExample), false);
  assert.equal(/^VITE_GEMINI_API_KEY=/m.test(envExample), false);
  assert.equal(/^SUPABASE_SERVICE_ROLE_KEY=/m.test(envExample), false);
});

test("SSRF URL guard blocks localhost and private IP patterns", () => {
  const validationSrc = fs.readFileSync(
    path.join(WEB_ROOT, "src", "utils", "validation.ts"),
    "utf8"
  );
  assert.match(validationSrc, /localhost/);
  assert.match(validationSrc, /169\\\.254/);
  assert.match(validationSrc, /192\\\.168/);
  assert.match(validationSrc, /127\\\./);
});

test("index.html includes SEO metadata and OpenGraph tags", () => {
  const html = fs.readFileSync(path.join(WEB_ROOT, "index.html"), "utf8");
  assert.match(html, /meta\s+name="description"/i);
  assert.match(html, /meta\s+property="og:title"/i);
  assert.match(html, /Fake News Detector/i);
});

test("web app opens directly to dashboard without login or registration gates", () => {
  const appSrc = fs.readFileSync(path.join(WEB_ROOT, "src", "App.tsx"), "utf8");
  assert.equal(/AuthPortal/.test(appSrc), false, "AuthPortal gate should be removed");
  assert.equal(/signInWithEmail|signUpWithEmail|signInWithGoogleOAuth/.test(appSrc), false);
});

