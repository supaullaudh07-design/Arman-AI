// Arman AI — Responsive Full-Stack Web App & PWA Controller
import { initializeApp } from "https://www.gstatic.com/firebasejs/12.1.0/firebase-app.js";
import {
  resolveFirebaseConfig,
  saveLocalFirebaseConfig,
  clearLocalFirebaseConfig,
  DEFAULT_FIRESTORE_DATABASE_ID,
} from "./firebase-config.js";
import { ArmanFirestoreService, DEFAULT_BRANDING } from "./firestore-service.js";
import { ArmanAiService } from "./ai-service.js";
import { ArmanVoiceService } from "./voice-service.js";
import {
  escapeHtml,
  renderVoiceScreen,
  renderSearchScreen,
  renderPhotoStudioScreen,
  renderVideoStudioScreen,
  renderYouTubeScreen,
  renderCreatorScreen,
  renderToolsScreen,
  renderAdminScreen,
} from "./screens-studios.js";

const FEATURES = [
  { id: "chat", title: "AI Assistant", subtitle: "Smart answers in Hindi & English", badge: "Live AI", icon: "✦", grad: "linear-gradient(135deg,#3B82F6,#8B5CF6)" },
  { id: "voice", title: "Voice Assistant", subtitle: "Speak naturally & hear replies", badge: "Voice + TTS", icon: "🎙", grad: "linear-gradient(135deg,#38BDF8,#3B82F6)" },
  { id: "search", title: "AI Search", subtitle: "Deep research & web API status", badge: "Web API Optional", optional: true, icon: "🌐", grad: "linear-gradient(135deg,#6366F1,#38BDF8)" },
  { id: "photo", title: "Photo Studio", subtitle: "Upload, analyze & AI edit photos", badge: "Vision + Edit", icon: "📷", grad: "linear-gradient(135deg,#8B5CF6,#D946EF)" },
  { id: "video", title: "Video Studio", subtitle: "Scripts, shot lists & edit plans", badge: "Studio AI", icon: "🎬", grad: "linear-gradient(135deg,#F43F5E,#8B5CF6)" },
  { id: "youtube", title: "YouTube Research", subtitle: "Trending ideas, titles & SEO", badge: "Creator SEO", icon: "▶", grad: "linear-gradient(135deg,#EF4444,#A855F7)" },
  { id: "creator", title: "AI Creator", subtitle: "Captions, scripts & viral tags", badge: "Content Suite", icon: "✨", grad: "linear-gradient(135deg,#A855F7,#3B82F6)" },
  { id: "tools", title: "AI Tools", subtitle: "Translate, summarize & polish", badge: "Toolkit", icon: "🛠", grad: "linear-gradient(135deg,#10B981,#3B82F6)" },
];

const QUICK_PROMPTS = [
  "Explain quantum computing simply",
  "AI क्या है? सरल हिंदी में समझाएं",
  "5 viral YouTube Shorts ideas",
  "Write an Instagram reel hook",
];

const LANG_LABELS = { en: "English", hi: "हिन्दी", bilingual: "EN + हिन्दी" };
const CUSTOM_LOGO_KEY = "arman_ai_custom_logo_dataurl";

const state = {
  route: "home",
  previousRoute: "home",
  firebaseReady: false,
  user: null,
  profile: null,
  branding: { ...DEFAULT_BRANDING },
  customLogo: localStorage.getItem(CUSTOM_LOGO_KEY) || null,
  isAdmin: false,
  adminUsers: [],
  adminBanner: null,
  sessions: [],
  activeChatId: null,
  messages: [],
  showHistoryDrawer: false,
  homeDraft: "",
  chatDraft: "",
  lastVoiceQuery: "",
  chatState: { sending: false, streamingReply: null, errorMessage: null, lastCompletedAssistantText: null },
  voiceState: { listening: false, speaking: false, partialText: "", error: null },
  deferredInstallPrompt: null,
  studios: {
    searchQuery: "",
    search: { status: "idle", text: "" },
    photoPreviewUrl: null,
    photoBase64: null,
    photoMime: "image/jpeg",
    photoFilter: "original",
    photoExposure: 0,
    photoPrompt: "",
    photoAnalysis: { status: "idle", text: "" },
    photoEdit: { status: "idle", imageUrl: null, error: null },
    videoMode: "Full Video Script",
    videoDuration: "60s Reel",
    videoTopic: "",
    video: { status: "idle", text: "" },
    youtubeTopic: "",
    youtube: { status: "idle", data: null, error: null },
    creatorFormat: "Instagram Captions",
    creatorTone: "Bold & Viral",
    creatorTopic: "",
    creator: { status: "idle", text: "" },
    toolName: "Hindi ↔ English",
    toolInput: "",
    tools: { status: "idle", text: "" },
  },
};

let firestoreService = null;
let aiService = null;
let unsubscribers = [];
let msgUnsubscriber = null;

const voiceService = new ArmanVoiceService((v) => {
  state.voiceState = v;
  render();
});

// DOM references
const authView = document.getElementById("auth-view");
const appShell = document.getElementById("app-shell");
const mainContent = document.getElementById("main-content");
const authErrorEl = document.getElementById("auth-error");
const firebaseBannerEl = document.getElementById("firebase-config-banner");
const firebaseModalEl = document.getElementById("firebase-modal");
const toastEl = document.getElementById("toast");

let toastTimer = null;
function showToast(message) {
  toastEl.textContent = message;
  toastEl.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.add("hidden"), 2600);
}

function getLang() {
  return state.profile?.preferredLanguage || "bilingual";
}

function getTheme() {
  return state.profile?.darkModeStyle || "obsidian";
}

function getAutoSpeak() {
  return state.profile?.voiceAutoSpeak ?? true;
}

function applyThemeAndBrand() {
  document.documentElement.setAttribute("data-theme", getTheme());
  const logoSrc = state.customLogo || "./assets/icon.svg";
  document.getElementById("auth-brand-logo").src = logoSrc;
  document.getElementById("rail-brand-logo").src = logoSrc;
  document.getElementById("auth-app-name").textContent = state.branding.appName;
  document.getElementById("rail-app-name").textContent = state.branding.appName;
  document.getElementById("auth-tagline").textContent = state.branding.tagline;
  document.title = `${state.branding.appName} — ${state.branding.tagline}`;
}

function navigate(route) {
  if (route !== state.route) {
    state.previousRoute = state.route;
    state.route = route;
    voiceService.stopListening();
    if (window.location.hash !== `#/${route}`) {
      window.history.pushState({ route }, "", `#/${route}`);
    }
    updateNavButtons();
    render();
    window.scrollTo({ top: 0, behavior: "instant" });
  }
}

function updateNavButtons() {
  const topRoutes = ["home", "chat", "studios", "profile"];
  const activeTop = topRoutes.includes(state.route) ? state.route : "studios";
  document.querySelectorAll(".nav-btn").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.route === activeTop);
  });
}

function cleanupListeners() {
  unsubscribers.forEach((fn) => fn && fn());
  unsubscribers = [];
  if (msgUnsubscriber) {
    msgUnsubscriber();
    msgUnsubscriber = null;
  }
}

async function attachUserListeners(user) {
  cleanupListeners();
  try {
    await firestoreService.ensureUserProfile(user);
    state.isAdmin = await firestoreService.checkIsAdmin(user);
  } catch (err) {
    showToast(err?.message || "Could not verify cloud profile.");
  }

  unsubscribers.push(
    firestoreService.observeUserProfile(user.uid, (p) => {
      state.profile = p;
      applyThemeAndBrand();
      render();
    }),
    firestoreService.observeBranding((b) => {
      state.branding = b;
      applyThemeAndBrand();
      render();
    }),
    firestoreService.observeChatSessions(user.uid, (list) => {
      state.sessions = list;
      render();
    })
  );

  if (state.isAdmin) {
    unsubscribers.push(
      firestoreService.observeAllUsers((users) => {
        state.adminUsers = users;
        render();
      })
    );
  }
}

function selectChatSession(chatId) {
  if (msgUnsubscriber) {
    msgUnsubscriber();
    msgUnsubscriber = null;
  }
  state.activeChatId = chatId;
  state.messages = [];
  state.chatState.errorMessage = null;
  if (chatId && state.user) {
    msgUnsubscriber = firestoreService.observeChatMessages(state.user.uid, chatId, (msgs) => {
      state.messages = msgs;
      render();
    });
  }
  render();
}

async function sendChatMessage(prompt, featureMode = "assistant", voiceFriendly = false) {
  const clean = String(prompt || "").trim();
  if (!clean || state.chatState.sending || !state.user) return;
  const lang = getLang();

  state.chatState.sending = true;
  state.chatState.streamingReply = "";
  state.chatState.errorMessage = null;
  render();

  try {
    const history = [...state.messages];
    let chatId = state.activeChatId;
    if (!chatId) {
      chatId = await firestoreService.createChatSession(
        state.user.uid,
        clean.slice(0, 48),
        featureMode,
        clean
      );
      selectChatSession(chatId);
    }

    await firestoreService.appendMessage(state.user.uid, chatId, "user", clean, lang);

    const reply = await aiService.streamChatReply(
      history,
      clean,
      lang,
      voiceFriendly,
      (accumulated) => {
        state.chatState.streamingReply = accumulated;
        render();
      }
    );

    if (reply && reply.trim()) {
      await firestoreService.appendMessage(state.user.uid, chatId, "assistant", reply, lang);
      state.chatState.sending = false;
      state.chatState.streamingReply = null;
      state.chatState.lastCompletedAssistantText = reply;
      if (voiceFriendly && getAutoSpeak()) {
        voiceService.speak(reply, lang);
      }
    } else {
      state.chatState.sending = false;
      state.chatState.streamingReply = null;
      state.chatState.errorMessage = "Arman AI returned an empty response. Please try again.";
    }
  } catch (err) {
    state.chatState.sending = false;
    state.chatState.streamingReply = null;
    state.chatState.errorMessage = err?.message || "Failed to generate AI response.";
  }
  render();
}

// Primary Screen Renderers
function renderHomeScreen() {
  const lang = getLang();
  const logoSrc = state.customLogo || "./assets/icon.svg";
  return `
    <div class="page">
      <div class="row-between">
        <div class="row">
          <div class="brand-logo-wrap md"><img src="${logoSrc}" alt="Arman AI Logo" /></div>
          <div>
            <h2>${escapeHtml(state.branding.appName)}</h2>
            <span class="small" style="color:var(--cyan); font-weight:600;">${escapeHtml(state.branding.tagline)}</span>
          </div>
        </div>
        <div class="row">
          <button class="chip" data-action="cycle-lang">${escapeHtml(LANG_LABELS[lang])}</button>
          ${
            state.isAdmin
              ? `<button class="icon-btn" data-action="open-route" data-route="admin" title="Admin Console" aria-label="Admin Console">🛡</button>`
              : ""
          }
        </div>
      </div>

      <div class="stack" style="gap:4px;">
        <h1 style="font-size:1.75rem;">${escapeHtml(state.branding.welcomeMessage)}</h1>
        <p class="muted">${
          lang === "hi"
            ? "नमस्ते! हिंदी या अंग्रेज़ी में कुछ भी पूछें।"
            : "Ask anything, speak naturally, or launch an AI studio below."
        }</p>
      </div>

      <div class="prompt-box">
        <textarea id="home-prompt-input" rows="2" placeholder="Ask ${escapeHtml(state.branding.appName)} in English or हिन्दी…">${escapeHtml(
    state.voiceState.listening && state.voiceState.partialText ? state.voiceState.partialText : state.homeDraft
  )}</textarea>
        <div class="prompt-box-footer">
          <span class="pill-badge">${state.voiceState.listening ? "MIC ACTIVE" : "EN • हिन्दी AI"}</span>
          <div class="row">
            <button class="icon-btn circle ${state.voiceState.listening ? "active" : ""}" data-action="home-mic" aria-label="Start voice input">${
    state.voiceState.listening ? "■" : "🎙"
  }</button>
            <button class="icon-btn circle active" data-action="home-send" aria-label="Send prompt">➤</button>
          </div>
        </div>
      </div>

      <div class="chip-row">
        ${QUICK_PROMPTS.map(
          (p) =>
            `<button class="chip" data-action="quick-prompt" data-prompt="${escapeHtml(p)}">✦ ${escapeHtml(p)}</button>`
        ).join("")}
      </div>

      <div class="row-between">
        <h2>AI Super Suite</h2>
        <span class="small" style="color:var(--blue); font-weight:700;">8 MODULES</span>
      </div>

      <div class="feature-grid">
        ${FEATURES.map(
          (f) => `
          <button class="feature-card" data-action="open-route" data-route="${f.id}">
            <div class="feature-card-top">
              <div class="feature-icon" style="background:${f.grad};">${f.icon}</div>
              <span class="status-pill ${f.optional ? "optional" : "live"}">${escapeHtml(f.badge)}</span>
            </div>
            <div>
              <h3>${escapeHtml(f.title)}</h3>
              <p>${escapeHtml(f.subtitle)}</p>
            </div>
          </button>
        `
        ).join("")}
      </div>
    </div>
  `;
}

function renderChatScreen() {
  const lang = getLang();
  const logoSrc = state.customLogo || "./assets/icon.svg";
  return `
    <div class="chat-layout">
      <div class="card row-between" style="padding:12px 16px;">
        <div class="row">
          <div class="brand-logo-wrap sm"><img src="${logoSrc}" alt="Arman AI Logo" /></div>
          <div>
            <strong>${escapeHtml(state.branding.appName)} Assistant</strong>
            <div class="small" style="color:var(--cyan);">Mode: ${escapeHtml(LANG_LABELS[lang])} • Gemini AI</div>
          </div>
        </div>
        <div class="row">
          <button class="chip" data-action="cycle-lang">${lang.toUpperCase()}</button>
          <button class="icon-btn" data-action="toggle-history" title="Chat History" aria-label="Chat History">🕒</button>
          <button class="icon-btn" data-action="new-chat" title="New Chat" aria-label="New Chat">＋</button>
        </div>
      </div>

      ${
        state.showHistoryDrawer
          ? `<div class="card stack" style="max-height:240px; overflow-y:auto;">
              <div class="row-between">
                <strong>Cloud Chat History (${state.sessions.length})</strong>
                <button class="btn-outline small" data-action="new-chat">+ New Chat</button>
              </div>
              ${
                state.sessions.length === 0
                  ? `<p class="muted small">No saved conversations yet.</p>`
                  : state.sessions
                      .map(
                        (s) => `
                    <div class="user-row" style="${s.id === state.activeChatId ? "border-color:var(--cyan);" : ""}">
                      <button style="text-align:left; flex:1;" data-action="select-session" data-id="${escapeHtml(s.id)}">
                        <strong>${escapeHtml(s.title)}</strong>
                        <div class="muted small">${escapeHtml(s.lastMessagePreview || "")}</div>
                      </button>
                      <button class="icon-btn" data-action="delete-session" data-id="${escapeHtml(s.id)}" aria-label="Delete chat">🗑</button>
                    </div>
                  `
                      )
                      .join("")
              }
            </div>`
          : ""
      }

      <div id="chat-messages" class="chat-messages">
        ${
          state.messages.length === 0 && state.chatState.streamingReply === null
            ? `<div class="centered stack" style="margin:auto; max-width:420px;">
                <div class="brand-logo-wrap lg" style="margin:0 auto;"><img src="${logoSrc}" alt="Arman AI Logo" /></div>
                <h3>Start a conversation</h3>
                <p class="muted">Ask questions in English, हिन्दी, or Hinglish. Your chats sync securely to Firestore.</p>
              </div>`
            : state.messages
                .map((m) =>
                  m.sender === "user"
                    ? `<div class="bubble user">${escapeHtml(m.content)}</div>`
                    : `<div class="bubble assistant">
                        <div class="bubble-header">
                          <span class="bubble-label">✦ ARMAN AI</span>
                          <div class="row">
                            <button class="icon-btn" style="width:34px;height:34px;min-height:34px;" data-action="speak-text" data-text="${escapeHtml(m.content)}" aria-label="Speak">🔊</button>
                            <button class="icon-btn" style="width:34px;height:34px;min-height:34px;" data-action="copy-text" data-text="${escapeHtml(m.content)}" aria-label="Copy">📋</button>
                          </div>
                        </div>
                        <div>${escapeHtml(m.content)}</div>
                      </div>`
                )
                .join("")
        }
        ${
          state.chatState.streamingReply !== null
            ? `<div class="bubble assistant">
                <div class="bubble-header"><span class="bubble-label">${
                  state.chatState.streamingReply ? "STREAMING RESPONSE…" : "ARMAN AI IS THINKING…"
                }</span><span class="spinner"></span></div>
                <div>${escapeHtml(state.chatState.streamingReply)}</div>
              </div>`
            : ""
        }
      </div>

      ${
        state.chatState.errorMessage
          ? `<div class="error-banner row-between"><span>${escapeHtml(state.chatState.errorMessage)}</span><button data-action="clear-chat-error">Dismiss</button></div>`
          : ""
      }

      <div class="prompt-box">
        <textarea id="chat-prompt-input" rows="2" placeholder="Ask ${escapeHtml(state.branding.appName)} in English or हिन्दी…">${escapeHtml(
    state.voiceState.listening && state.voiceState.partialText ? state.voiceState.partialText : state.chatDraft
  )}</textarea>
        <div class="prompt-box-footer">
          <span class="pill-badge">${state.voiceState.listening ? "MIC ACTIVE" : "EN • हिन्दी AI"}</span>
          <div class="row">
            <button class="icon-btn circle ${state.voiceState.listening ? "active" : ""}" data-action="chat-mic" aria-label="Voice input">${
    state.voiceState.listening ? "■" : "🎙"
  }</button>
            <button class="icon-btn circle active" data-action="chat-send" ${state.chatState.sending ? "disabled" : ""} aria-label="Send message">➤</button>
          </div>
        </div>
      </div>
    </div>
  `;
}

function renderStudiosHubScreen() {
  const studioList = FEATURES.filter((f) => f.id !== "chat");
  return `
    <div class="page">
      <div>
        <h1>AI Studios &amp; Tools</h1>
        <span class="small" style="color:var(--cyan); font-weight:600;">POWERED BY FIREBASE AI LOGIC + WEB PWA</span>
      </div>
      <div class="notice-banner emerald">
        <strong>Secure Cloud AI Active</strong>
        <span>Chat, Voice, Vision Photo Analysis, Video Direction, YouTube SEO, AI Creator, and AI Tools run live via Firebase AI Logic.</span>
      </div>
      <div class="feature-grid">
        ${studioList
          .map(
            (f) => `
          <button class="feature-card" data-action="open-route" data-route="${f.id}">
            <div class="feature-card-top">
              <div class="feature-icon" style="background:${f.grad};">${f.icon}</div>
              <span class="status-pill ${f.optional ? "optional" : "live"}">${escapeHtml(f.badge)}</span>
            </div>
            <div>
              <h3>${escapeHtml(f.title)}</h3>
              <p>${escapeHtml(f.subtitle)}</p>
            </div>
          </button>
        `
          )
          .join("")}
      </div>
    </div>
  `;
}

function renderProfileScreen() {
  const lang = getLang();
  const theme = getTheme();
  const profile = state.profile;
  return `
    <div class="page">
      <h1>Profile &amp; Settings</h1>

      <div class="card row-between">
        <div class="row">
          <div class="brand-logo-wrap lg">
            <img src="${escapeHtml(profile?.photoUrl || state.user?.photoURL || "./assets/icon.svg")}" alt="User Avatar" />
          </div>
          <div>
            <div class="row">
              <strong>${escapeHtml(profile?.displayName || state.user?.displayName || "Arman Member")}</strong>
              ${state.isAdmin ? `<span class="pill-badge">ADMIN</span>` : ""}
            </div>
            <div class="muted small">${escapeHtml(profile?.email || state.user?.email || "")}</div>
            <div class="status-tag active">${state.sessions.length} synced conversations</div>
          </div>
        </div>
        <button class="btn-outline small" data-action="edit-display-name">Edit Name</button>
      </div>

      <div class="card stack">
        <h3>AI Language Selection</h3>
        <p class="muted small">Choose how Arman AI responds in chat, voice, and studios.</p>
        <div class="chip-row">
          ${["en", "hi", "bilingual"]
            .map(
              (c) =>
                `<button class="chip ${lang === c ? "selected" : ""}" data-action="set-lang" data-lang="${c}">${escapeHtml(LANG_LABELS[c])}</button>`
            )
            .join("")}
        </div>
      </div>

      <div class="card stack">
        <h3>Dark Theme Appearance</h3>
        <div class="chip-row">
          <button class="chip ${theme === "obsidian" ? "selected" : ""}" data-action="set-theme" data-theme="obsidian">Obsidian Blue-Black</button>
          <button class="chip ${theme === "amoled" ? "selected" : ""}" data-action="set-theme" data-theme="amoled">Pure AMOLED Black</button>
        </div>
        <div class="switch-row" style="margin-top:8px;">
          <div>
            <strong>Voice Auto-Speak</strong>
            <p class="muted small">Speak Voice Assistant replies automatically</p>
          </div>
          <input type="checkbox" class="toggle" data-action="toggle-autospeak" ${getAutoSpeak() ? "checked" : ""} />
        </div>
      </div>

      ${
        state.deferredInstallPrompt
          ? `<button class="btn-gradient full-width" data-action="install-pwa">⬇ Install Arman AI on Your Device (PWA)</button>`
          : ""
      }

      <button class="card accent-purple row-between" style="width:100%; text-align:left;" data-action="open-route" data-route="admin">
        <div>
          <strong>🛡 Admin Console</strong>
          <p class="muted small">${state.isAdmin ? "Owner Profile, App Name & Logo, User Management" : "Restricted to verified app owner"}</p>
        </div>
        <span>→</span>
      </button>

      <div class="card stack">
        <strong>${escapeHtml(state.branding.appName)} — ${escapeHtml(state.branding.tagline)}</strong>
        <span class="muted small">Owner: ${escapeHtml(state.branding.ownerName)} • ${escapeHtml(state.branding.ownerTitle)}</span>
      </div>

      <button class="btn-outline danger full-width" data-action="sign-out">Sign Out</button>
    </div>
  `;
}

function render() {
  if (!state.user) {
    authView.classList.remove("hidden");
    appShell.classList.add("hidden");
    return;
  }
  authView.classList.add("hidden");
  appShell.classList.remove("hidden");

  const ctx = {
    language: getLang(),
    autoSpeak: getAutoSpeak(),
    voiceState: state.voiceState,
    chatState: state.chatState,
    lastVoiceQuery: state.lastVoiceQuery,
    studios: state.studios,
    isAdmin: state.isAdmin,
    branding: state.branding,
    customLogo: state.customLogo,
    adminUsers: state.adminUsers,
    adminBanner: state.adminBanner,
  };

  let html = "";
  switch (state.route) {
    case "home": html = renderHomeScreen(); break;
    case "chat": html = renderChatScreen(); break;
    case "studios": html = renderStudiosHubScreen(); break;
    case "profile": html = renderProfileScreen(); break;
    case "voice": html = renderVoiceScreen(ctx); break;
    case "search": html = renderSearchScreen(ctx); break;
    case "photo": html = renderPhotoStudioScreen(ctx); break;
    case "video": html = renderVideoStudioScreen(ctx); break;
    case "youtube": html = renderYouTubeScreen(ctx); break;
    case "creator": html = renderCreatorScreen(ctx); break;
    case "tools": html = renderToolsScreen(ctx); break;
    case "admin": html = renderAdminScreen(ctx); break;
    default: html = renderHomeScreen();
  }

  mainContent.innerHTML = html;

  const chatBox = document.getElementById("chat-messages");
  if (chatBox) chatBox.scrollTop = chatBox.scrollHeight;
}

async function runStudioStream(key, directive, input) {
  if (!String(input || "").trim()) return;
  state.studios[key] = { status: "loading", text: "" };
  render();
  try {
    const full = await aiService.streamStudioPrompt(directive, input.trim(), getLang(), (partial) => {
      state.studios[key] = { status: "streaming", text: partial };
      render();
    });
    state.studios[key] = full.trim()
      ? { status: "success", text: full }
      : { status: "error", error: "Model returned an empty response." };
  } catch (err) {
    state.studios[key] = { status: "error", error: err?.message || "AI generation failed." };
  }
  render();
}

// Delegated event handling for all views
mainContent.addEventListener("input", (e) => {
  const id = e.target.id;
  if (id === "home-prompt-input") state.homeDraft = e.target.value;
  if (id === "chat-prompt-input") state.chatDraft = e.target.value;
  if (id === "search-input") state.studios.searchQuery = e.target.value;
  if (id === "photo-prompt-input") state.studios.photoPrompt = e.target.value;
  if (id === "video-topic-input") state.studios.videoTopic = e.target.value;
  if (id === "youtube-topic-input") state.studios.youtubeTopic = e.target.value;
  if (id === "creator-topic-input") state.studios.creatorTopic = e.target.value;
  if (id === "tools-input") state.studios.toolInput = e.target.value;
  if (id === "photo-exposure-slider") {
    state.studios.photoExposure = Number(e.target.value);
    render();
  }
});

mainContent.addEventListener("change", (e) => {
  if (e.target.dataset.action === "toggle-autospeak" && state.user) {
    firestoreService.updateUserPreferences(state.user.uid, { voiceAutoSpeak: e.target.checked });
  }
  if (e.target.id === "photo-file-input" && e.target.files?.[0]) {
    const file = e.target.files[0];
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = String(reader.result || "");
      state.studios.photoPreviewUrl = dataUrl;
      state.studios.photoBase64 = dataUrl.split(",")[1] || null;
      state.studios.photoMime = file.type || "image/jpeg";
      render();
    };
    reader.readAsDataURL(file);
  }
  if (e.target.id === "admin-logo-input" && e.target.files?.[0]) {
    const reader = new FileReader();
    reader.onload = () => {
      const dataUrl = String(reader.result || "");
      localStorage.setItem(CUSTOM_LOGO_KEY, dataUrl);
      state.customLogo = dataUrl;
      state.adminBanner = "Personal logo updated across Arman AI.";
      applyThemeAndBrand();
      render();
    };
    reader.readAsDataURL(e.target.files[0]);
  }
});

mainContent.addEventListener("submit", async (e) => {
  if (e.target.id === "admin-branding-form") {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await firestoreService.saveBranding({
        appName: fd.get("appName"),
        tagline: fd.get("tagline"),
        welcomeMessage: fd.get("welcomeMessage"),
        ownerName: fd.get("ownerName"),
        ownerTitle: fd.get("ownerTitle"),
        ownerBio: fd.get("ownerBio"),
      });
      state.adminBanner = "Branding & owner profile saved to Firestore.";
      render();
    } catch (err) {
      showToast(err?.message || "Unable to save branding.");
    }
  }
});

mainContent.addEventListener("click", async (e) => {
  const el = e.target.closest("[data-action]");
  if (!el) return;
  const action = el.dataset.action;

  switch (action) {
    case "open-route":
      navigate(el.dataset.route);
      break;
    case "go-back":
      navigate(["home", "chat", "studios", "profile"].includes(state.previousRoute) ? state.previousRoute : "home");
      break;
    case "cycle-lang": {
      const order = ["en", "hi", "bilingual"];
      const next = order[(order.indexOf(getLang()) + 1) % order.length];
      if (state.user) await firestoreService.updateUserPreferences(state.user.uid, { preferredLanguage: next });
      break;
    }
    case "set-lang":
      if (state.user) await firestoreService.updateUserPreferences(state.user.uid, { preferredLanguage: el.dataset.lang });
      break;
    case "set-theme":
      if (state.user) await firestoreService.updateUserPreferences(state.user.uid, { darkModeStyle: el.dataset.theme });
      break;
    case "home-send": {
      const prompt = state.homeDraft.trim();
      if (prompt) {
        state.homeDraft = "";
        navigate("chat");
        sendChatMessage(prompt);
      }
      break;
    }
    case "quick-prompt": {
      navigate("chat");
      sendChatMessage(el.dataset.prompt);
      break;
    }
    case "home-mic":
      if (state.voiceState.listening) voiceService.stopListening();
      else voiceService.startListening(getLang(), (spoken) => { navigate("chat"); sendChatMessage(spoken); });
      break;
    case "chat-send": {
      const prompt = state.chatDraft.trim();
      if (prompt) {
        state.chatDraft = "";
        sendChatMessage(prompt);
      }
      break;
    }
    case "chat-mic":
      if (state.voiceState.listening) voiceService.stopListening();
      else voiceService.startListening(getLang(), (spoken) => sendChatMessage(spoken));
      break;
    case "toggle-history":
      state.showHistoryDrawer = !state.showHistoryDrawer;
      render();
      break;
    case "new-chat":
      state.showHistoryDrawer = false;
      selectChatSession(null);
      break;
    case "select-session":
      state.showHistoryDrawer = false;
      selectChatSession(el.dataset.id);
      break;
    case "delete-session":
      if (state.user) {
        await firestoreService.deleteChatSession(state.user.uid, el.dataset.id);
        if (state.activeChatId === el.dataset.id) selectChatSession(null);
      }
      break;
    case "clear-chat-error":
      state.chatState.errorMessage = null;
      render();
      break;
    case "voice-orb":
      if (state.voiceState.listening) voiceService.stopListening();
      else voiceService.startListening(getLang(), (spoken) => {
        state.lastVoiceQuery = spoken;
        sendChatMessage(spoken, "voice", true);
      });
      break;
    case "quick-voice":
      state.lastVoiceQuery = el.dataset.prompt;
      sendChatMessage(el.dataset.prompt, "voice", true);
      break;
    case "speak-last-voice": {
      const reply = state.chatState.streamingReply || state.chatState.lastCompletedAssistantText;
      if (state.voiceState.speaking) voiceService.stopSpeaking();
      else if (reply) voiceService.speak(reply, getLang());
      break;
    }
    case "speak-text":
      if (state.voiceState.speaking) voiceService.stopSpeaking();
      else voiceService.speak(el.dataset.text, getLang());
      break;
    case "copy-text":
      navigator.clipboard?.writeText(el.dataset.text || "");
      showToast("Copied to clipboard");
      break;
    case "copy-studio": {
      const txt = state.studios[el.dataset.key]?.text || "";
      navigator.clipboard?.writeText(txt);
      showToast("Copied to clipboard");
      break;
    }
    case "speak-studio": {
      const txt = state.studios[el.dataset.key]?.text || "";
      if (state.voiceState.speaking) voiceService.stopSpeaking();
      else voiceService.speak(txt, getLang());
      break;
    }
    case "run-search":
      runStudioStream(
        "search",
        "You are Arman AI Search Assistant. Provide a thorough, structured research brief with Key Summary, Core Facts, Context, and Suggested Verification Queries. Be transparent if asked for live real-time prices or breaking news.",
        state.studios.searchQuery
      );
      break;
    case "set-photo-filter":
      state.studios.photoFilter = el.dataset.filter;
      render();
      break;
    case "run-photo-analyze":
      if (state.studios.photoBase64) {
        state.studios.photoAnalysis = { status: "loading", text: "" };
        render();
        try {
          const res = await aiService.analyzePhoto(
            state.studios.photoBase64,
            state.studios.photoMime,
            state.studios.photoPrompt,
            getLang(),
            (p) => { state.studios.photoAnalysis = { status: "streaming", text: p }; render(); }
          );
          state.studios.photoAnalysis = { status: "success", text: res };
        } catch (err) {
          state.studios.photoAnalysis = { status: "error", error: err?.message || "Photo analysis failed." };
        }
        render();
      }
      break;
    case "run-photo-edit": {
      const q = state.studios.photoPrompt.trim() || "Enhance lighting, sharpen clarity, and give this image a sleek cinematic look";
      state.studios.photoEdit = { status: "loading", imageUrl: null, error: null };
      render();
      try {
        const imgUrl = await aiService.generateOrEditImage(q, state.studios.photoBase64, state.studios.photoMime);
        state.studios.photoEdit = { status: "success", imageUrl: imgUrl, error: null };
      } catch (err) {
        state.studios.photoEdit = { status: "error", imageUrl: null, error: err?.message || "Image editing failed." };
      }
      render();
      break;
    }
    case "set-video-mode":
      state.studios.videoMode = el.dataset.val;
      render();
      break;
    case "set-video-duration":
      state.studios.videoDuration = el.dataset.val;
      render();
      break;
    case "run-video":
      runStudioStream(
        "video",
        `You are Arman AI Video Director & Editor. Output a crisp, production-ready ${state.studios.videoMode} for a ${state.studios.videoDuration} video. Include timestamps, visual framing, audio/music cues, and retention hooks.`,
        state.studios.videoTopic
      );
      break;
    case "run-youtube":
      if (state.studios.youtubeTopic.trim()) {
        state.studios.youtube = { status: "loading", data: null, error: null };
        render();
        try {
          const data = await aiService.generateYouTubeResearch(state.studios.youtubeTopic.trim(), getLang());
          state.studios.youtube = { status: "success", data, error: null };
        } catch (err) {
          state.studios.youtube = { status: "error", data: null, error: err?.message || "YouTube research failed." };
        }
        render();
      }
      break;
    case "set-creator-format":
      state.studios.creatorFormat = el.dataset.val;
      render();
      break;
    case "set-creator-tone":
      state.studios.creatorTone = el.dataset.val;
      render();
      break;
    case "run-creator":
      runStudioStream(
        "creator",
        `You are Arman AI Creative Copywriter. Create high-performing ${state.studios.creatorFormat} in a ${state.studios.creatorTone} tone. Format cleanly for immediate copy-paste.`,
        state.studios.creatorTopic
      );
      break;
    case "set-tool-name":
      state.studios.toolName = el.dataset.val;
      render();
      break;
    case "run-tool": {
      const directives = {
        "Hindi ↔ English": "Translate the user's text naturally between Hindi and English. If input is English, translate to natural Hindi (Devanagari) + Hinglish pronunciation. If input is Hindi/Hinglish, translate to polished English.",
        Summarizer: "Provide an executive summary with 3-5 bullet takeaways and 1 key action item.",
        "Grammar & Polish": "Fix grammar, improve clarity and flow, and return the polished text followed by a brief list of key improvements.",
        "Code & Tech": "Act as a senior software & tech assistant. Explain, debug, or write clean, accurate solutions.",
      };
      runStudioStream("tools", directives[state.studios.toolName] || directives["Code & Tech"], state.studios.toolInput);
      break;
    }
    case "edit-display-name": {
      const next = window.prompt("Update display name:", state.profile?.displayName || "");
      if (next && next.trim() && state.user) {
        await firestoreService.updateUserPreferences(state.user.uid, { displayName: next.trim() });
        showToast("Display name updated");
      }
      break;
    }
    case "reset-custom-logo":
      localStorage.removeItem(CUSTOM_LOGO_KEY);
      state.customLogo = null;
      state.adminBanner = "Restored default Arman AI logo.";
      applyThemeAndBrand();
      render();
      break;
    case "toggle-user-status":
      try {
        await firestoreService.updateUserByAdmin(el.dataset.uid, el.dataset.status, el.dataset.role);
        state.adminBanner = `Updated user status to ${el.dataset.status}.`;
        render();
      } catch (err) {
        showToast(err?.message || "Failed to update user.");
      }
      break;
    case "install-pwa":
      triggerPwaInstall();
      break;
    case "sign-out":
      voiceService.stopListening();
      voiceService.stopSpeaking();
      cleanupListeners();
      await firestoreService.signOutUser();
      break;
  }
});

// Top-level navigation clicks
document.querySelectorAll(".nav-btn").forEach((btn) => {
  btn.addEventListener("click", () => navigate(btn.dataset.route));
});

window.addEventListener("popstate", () => {
  const hashRoute = window.location.hash.replace(/^#\/?/, "") || "home";
  state.route = hashRoute;
  updateNavButtons();
  render();
});

// PWA Installation Prompt
function triggerPwaInstall() {
  if (!state.deferredInstallPrompt) return;
  state.deferredInstallPrompt.prompt();
  state.deferredInstallPrompt.userChoice.then(() => {
    state.deferredInstallPrompt = null;
    document.getElementById("pwa-install-auth-btn").classList.add("hidden");
    document.getElementById("pwa-install-rail-btn").classList.add("hidden");
    render();
  });
}

window.addEventListener("beforeinstallprompt", (e) => {
  e.preventDefault();
  state.deferredInstallPrompt = e;
  document.getElementById("pwa-install-auth-btn").classList.remove("hidden");
  document.getElementById("pwa-install-rail-btn").classList.remove("hidden");
  render();
});

document.getElementById("pwa-install-auth-btn").addEventListener("click", triggerPwaInstall);
document.getElementById("pwa-install-rail-btn").addEventListener("click", triggerPwaInstall);

// Firebase Config Modal Wiring
document.getElementById("open-firebase-config-btn").addEventListener("click", () => {
  const form = document.getElementById("firebase-config-form");
  form.databaseId.value = DEFAULT_FIRESTORE_DATABASE_ID;
  firebaseModalEl.classList.remove("hidden");
});
document.getElementById("close-firebase-modal").addEventListener("click", () => {
  firebaseModalEl.classList.add("hidden");
});
document.getElementById("reset-firebase-config-btn").addEventListener("click", () => {
  clearLocalFirebaseConfig();
  window.location.reload();
});
document.getElementById("firebase-config-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const fd = new FormData(e.target);
  saveLocalFirebaseConfig({
    apiKey: String(fd.get("apiKey") || "").trim(),
    authDomain: String(fd.get("authDomain") || "").trim(),
    projectId: String(fd.get("projectId") || "").trim(),
    appId: String(fd.get("appId") || "").trim(),
    databaseId: String(fd.get("databaseId") || DEFAULT_FIRESTORE_DATABASE_ID).trim(),
  });
  window.location.reload();
});

// Google Sign-In Button
document.getElementById("google-signin-btn").addEventListener("click", async () => {
  authErrorEl.classList.add("hidden");
  if (!state.firebaseReady || !firestoreService) {
    firebaseModalEl.classList.remove("hidden");
    return;
  }
  try {
    await firestoreService.signInWithGoogle();
  } catch (err) {
    if (err?.code === "auth/unauthorized-domain") {
      authErrorEl.textContent = `Add "${window.location.hostname}" to Firebase Console → Authentication → Settings → Authorized domains, then try signing in again.`;
    } else {
      authErrorEl.textContent = err?.message || "Google Sign-In failed.";
    }
    authErrorEl.classList.remove("hidden");
  }
});

// Register Service Worker for Installable PWA
if ("serviceWorker" in navigator) {
  window.addEventListener("load", () => {
    navigator.serviceWorker.register("./sw.js").catch(() => {
      // Service worker registration requires HTTPS or localhost.
    });
  });
}

// Bootstrap App
async function init() {
  applyThemeAndBrand();
  const initialHash = window.location.hash.replace(/^#\/?/, "");
  if (initialHash) state.route = initialHash;

  const cfg = await resolveFirebaseConfig();
  if (!cfg) {
    state.firebaseReady = false;
    firebaseBannerEl.classList.remove("hidden");
    authView.classList.remove("hidden");
    return;
  }

  try {
    const app = initializeApp({
      apiKey: cfg.apiKey,
      authDomain: cfg.authDomain,
      projectId: cfg.projectId,
      appId: cfg.appId,
    });
    firestoreService = new ArmanFirestoreService(app, cfg.databaseId);
    aiService = new ArmanAiService(app);
    state.firebaseReady = true;

    firestoreService.onAuthChanged(async (user) => {
      state.user = user;
      if (user) {
        await attachUserListeners(user);
        updateNavButtons();
        render();
      } else {
        cleanupListeners();
        render();
      }
    });
  } catch (err) {
    authErrorEl.textContent = err?.message || "Failed to initialize Firebase Web SDK.";
    authErrorEl.classList.remove("hidden");
    authView.classList.remove("hidden");
  }
}

init();
