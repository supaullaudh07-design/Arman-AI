// Zero-dependency Vercel build script that injects Firebase Web App env vars into web/env-config.js
import fs from "node:fs";
import path from "node:path";

const apiKey = (process.env.FIREBASE_API_KEY || "").trim();
const authDomain = (process.env.FIREBASE_AUTH_DOMAIN || "").trim();
const projectId = (process.env.FIREBASE_PROJECT_ID || "").trim();
const appId = (process.env.FIREBASE_APP_ID || "").trim();
const databaseId = (process.env.FIREBASE_DATABASE_ID || "(default)").trim() || "(default)";

const hasConfig = Boolean(apiKey && authDomain && projectId && appId);

const payload = hasConfig
  ? { apiKey, authDomain, projectId, appId, databaseId }
  : null;

const output = `// Generated at build time by web/generate-env.mjs\nwindow.__ARMAN_FIREBASE_CONFIG__ = ${JSON.stringify(payload)};\n`;

const targetPath = path.resolve(process.cwd(), "web", "env-config.js");
fs.writeFileSync(targetPath, output, "utf8");
console.log(
  hasConfig
    ? `[Arman AI] Wrote Firebase web config for project "${projectId}" to web/env-config.js`
    : "[Arman AI] No FIREBASE_* env vars set yet; wrote null fallback to web/env-config.js"
);
