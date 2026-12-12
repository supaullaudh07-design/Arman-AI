// Arman AI — Firebase Web Configuration Loader
// Preserves the existing Firestore database ID and Admin Owner email from the Android project.

export const DEFAULT_FIRESTORE_DATABASE_ID = "(default)";

export const BOOTSTRAPPED_ADMIN_EMAIL = "supaullaudh07@gmail.com";

const STORAGE_KEY = "arman_ai_firebase_web_config_v1";

/**
 * Optional static config for non-Firebase-Hosting deployments.
 * When deployed to Firebase Hosting (`firebase deploy --only hosting`),
 * `/__/firebase/init.json` is fetched automatically with zero hardcoded keys.
 */
const STATIC_FIREBASE_CONFIG = {
  apiKey: "",
  authDomain: "",
  projectId: "",
  appId: "",
  databaseId: DEFAULT_FIRESTORE_DATABASE_ID,
};

export function isValidFirebaseConfig(cfg) {
  return Boolean(
    cfg &&
      typeof cfg.apiKey === "string" &&
      cfg.apiKey.trim() &&
      !cfg.apiKey.includes("remixed") &&
      typeof cfg.projectId === "string" &&
      cfg.projectId.trim() &&
      !cfg.projectId.includes("remixed") &&
      typeof cfg.appId === "string" &&
      cfg.appId.trim()
  );
}

export function saveLocalFirebaseConfig(cfg) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(cfg));
}

export function clearLocalFirebaseConfig() {
  localStorage.removeItem(STORAGE_KEY);
}

export function readLocalFirebaseConfig() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export async function resolveFirebaseConfig() {
  // 1. Vercel build-time injected config (web/env-config.js)
  if (typeof window !== "undefined" && isValidFirebaseConfig(window.__ARMAN_FIREBASE_CONFIG__)) {
    return {
      ...window.__ARMAN_FIREBASE_CONFIG__,
      databaseId: window.__ARMAN_FIREBASE_CONFIG__.databaseId || DEFAULT_FIRESTORE_DATABASE_ID,
    };
  }

  // 2. Firebase Hosting auto-injected reserved URL (if deployed on Firebase Hosting)
  try {
    const res = await fetch("/__/firebase/init.json", { cache: "no-store" });
    if (res.ok) {
      const hostingCfg = await res.json();
      if (isValidFirebaseConfig(hostingCfg)) {
        return {
          ...hostingCfg,
          databaseId: hostingCfg.databaseId || DEFAULT_FIRESTORE_DATABASE_ID,
        };
      }
    }
  } catch {
    // Not running on Firebase Hosting; continue to fallback sources.
  }

  // 3. Static config
  if (isValidFirebaseConfig(STATIC_FIREBASE_CONFIG)) {
    return STATIC_FIREBASE_CONFIG;
  }

  // 4. User-entered browser config
  const localCfg = readLocalFirebaseConfig();
  if (isValidFirebaseConfig(localCfg)) {
    return {
      ...localCfg,
      databaseId: localCfg.databaseId || DEFAULT_FIRESTORE_DATABASE_ID,
    };
  }

  return null;
}
