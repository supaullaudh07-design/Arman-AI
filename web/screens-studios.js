// Arman AI — Studios, Voice, Photo, Video, YouTube, Creator, Tools & Admin Screen Renderers

export function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

const PHOTO_FILTERS = [
  { id: "original", label: "Original", css: "" },
  { id: "vivid", label: "Vivid", css: "saturate(1.45) contrast(1.06)" },
  { id: "cinema", label: "Cinema", css: "contrast(1.12) saturate(1.15) hue-rotate(-8deg)" },
  { id: "mono", label: "Monochrome", css: "grayscale(1) contrast(1.12)" },
  { id: "cool", label: "Cyber Blue", css: "saturate(1.25) hue-rotate(14deg)" },
];

export function getPhotoCssFilter(presetId, exposure) {
  const preset = PHOTO_FILTERS.find((p) => p.id === presetId) || PHOTO_FILTERS[0];
  const brightness = 1 + (Number(exposure || 0) / 100);
  return `${preset.css} brightness(${brightness.toFixed(2)})`.trim();
}

export function renderStudioHeader(title, subtitle) {
  return `
    <div class="row">
      <button class="icon-btn" data-action="go-back" aria-label="Go back">←</button>
      <div>
        <h2>${escapeHtml(title)}</h2>
        <div class="small" style="color: var(--cyan); font-weight: 600; letter-spacing: .04em;">${escapeHtml(subtitle)}</div>
      </div>
    </div>
  `;
}

export function renderStreamCard(streamState, idleHint, key) {
  if (!streamState || streamState.status === "idle") {
    return `<div class="card"><p class="muted">${escapeHtml(idleHint)}</p></div>`;
  }
  if (streamState.status === "loading") {
    return `
      <div class="card row">
        <span class="spinner"></span>
        <span>Arman AI is thinking…</span>
      </div>
    `;
  }
  if (streamState.status === "error") {
    return `<div class="error-banner"><strong>AI Request Failed:</strong> ${escapeHtml(streamState.error)}</div>`;
  }
  const isStreaming = streamState.status === "streaming";
  return `
    <div class="card stack">
      <div class="row-between">
        <span class="bubble-label">${isStreaming ? "STREAMING LIVE…" : "ARMAN AI OUTPUT"}</span>
        ${
          !isStreaming
            ? `<div class="row">
                <button class="icon-btn" data-action="speak-studio" data-key="${escapeHtml(key)}" aria-label="Speak response">🔊</button>
                <button class="icon-btn" data-action="copy-studio" data-key="${escapeHtml(key)}" aria-label="Copy response">📋</button>
              </div>`
            : `<span class="spinner"></span>`
        }
      </div>
      <div class="output-card">${escapeHtml(streamState.text)}</div>
    </div>
  `;
}

export function renderVoiceScreen(ctx) {
  const { language, autoSpeak, voiceState, chatState, lastVoiceQuery } = ctx;
  const langs = [
    { code: "en", label: "English" },
    { code: "hi", label: "हिन्दी" },
    { code: "bilingual", label: "EN + हिन्दी" },
  ];
  const statusLabel = voiceState.listening
    ? "Listening… tap orb to stop"
    : chatState.sending
    ? "Arman AI is thinking…"
    : voiceState.speaking
    ? "Speaking answer aloud…"
    : "Tap the orb and ask anything";
  const transcript = voiceState.partialText || lastVoiceQuery;
  const aiReply = chatState.streamingReply || chatState.lastCompletedAssistantText;

  return `
    <div class="page">
      ${renderStudioHeader("Voice Assistant", "SPEAK & HEAR ANSWERS")}

      <div class="chip-row" style="justify-content:center;">
        ${langs
          .map(
            (l) =>
              `<button class="chip ${language === l.code ? "selected" : ""}" data-action="set-lang" data-lang="${l.code}">${escapeHtml(l.label)}</button>`
          )
          .join("")}
      </div>

      <div class="voice-orb-container">
        <button class="voice-orb ${voiceState.listening ? "listening" : ""}" data-action="voice-orb" aria-label="Start or stop voice input">
          <span class="voice-orb-core">${voiceState.listening ? "■" : "🎙"}</span>
        </button>
        <p style="font-weight:600; color:${voiceState.listening ? "var(--cyan)" : "var(--text-primary)"};">${escapeHtml(statusLabel)}</p>
      </div>

      ${
        transcript
          ? `<div class="card stack">
              <span class="bubble-label">YOU SAID</span>
              <div>${escapeHtml(transcript)}</div>
            </div>`
          : ""
      }

      ${
        aiReply
          ? `<div class="card accent-purple stack">
              <div class="row-between">
                <span class="bubble-label">ARMAN VOICE REPLY</span>
                <button class="icon-btn" data-action="speak-last-voice" aria-label="Read reply aloud">${voiceState.speaking ? "■" : "🔊"}</button>
              </div>
              <div class="output-card">${escapeHtml(aiReply)}</div>
            </div>`
          : ""
      }

      ${voiceState.error ? `<div class="error-banner">${escapeHtml(voiceState.error)}</div>` : ""}

      <div class="card switch-row">
        <div>
          <strong>Auto-Speak AI Answers</strong>
          <p class="muted small">Reads replies aloud using browser Speech Synthesis</p>
        </div>
        <input type="checkbox" class="toggle" data-action="toggle-autospeak" ${autoSpeak ? "checked" : ""} aria-label="Auto-speak AI answers" />
      </div>

      <div class="stack">
        <span class="muted small">Or tap a quick voice prompt:</span>
        <button class="card" style="text-align:left;" data-action="quick-voice" data-prompt="Give me a 20-second motivational boost">
          Give me a 20-second motivational boost
        </button>
        <button class="card" style="text-align:left;" data-action="quick-voice" data-prompt="आज के लिए एक अच्छा सुविचार हिंदी में सुनाओ">
          आज के लिए एक अच्छा सुविचार हिंदी में सुनाओ
        </button>
      </div>
    </div>
  `;
}

export function renderSearchScreen(ctx) {
  const { studios } = ctx;
  return `
    <div class="page">
      ${renderStudioHeader("AI Search", "DEEP SYNTHESIS • EXTERNAL WEB API STATUS")}
      <div class="notice-banner amber">
        <strong>Live Web Search API: Not Configured</strong>
        <span>To crawl live real-time internet results, connect a backend Web Search API (Google Programmable Search, Tavily, or SerpAPI). Meanwhile, Arman AI runs real Gemini Knowledge Research below without faking live URLs.</span>
      </div>
      <div class="card stack">
        <label class="field">
          <span>What would you like to research?</span>
          <input id="search-input" type="text" value="${escapeHtml(studios.searchQuery)}" placeholder="e.g., Compare PWA vs Native Android apps for startups" />
        </label>
        <button class="btn-gradient" data-action="run-search">✦ Run AI Research</button>
      </div>
      ${renderStreamCard(
        studios.search,
        "Enter any topic or question to get a structured research summary, key facts, and verification queries.",
        "search"
      )}
    </div>
  `;
}

export function renderPhotoStudioScreen(ctx) {
  const { studios } = ctx;
  const filterCss = getPhotoCssFilter(studios.photoFilter, studios.photoExposure);

  return `
    <div class="page">
      ${renderStudioHeader("Photo Studio", "PHOTO UPLOAD • LIVE FILTERS • GEMINI VISION & EDIT")}

      <label class="photo-dropzone" for="photo-file-input">
        ${
          studios.photoPreviewUrl
            ? `<img src="${studios.photoPreviewUrl}" alt="Selected photo preview" style="filter:${filterCss};" />`
            : `<div style="font-size:2.2rem;">🖼</div>
               <strong>Tap to Upload a Photo</strong>
               <span class="muted small">Works in Chrome on Android and desktop</span>`
        }
        <input id="photo-file-input" type="file" accept="image/*" class="hidden" />
      </label>

      ${
        studios.photoPreviewUrl
          ? `<div class="card stack">
              <div class="chip-row">
                ${PHOTO_FILTERS.map(
                  (f) =>
                    `<button class="chip ${studios.photoFilter === f.id ? "selected" : ""}" data-action="set-photo-filter" data-filter="${f.id}">${f.label}</button>`
                ).join("")}
              </div>
              <label class="field">
                <span>Exposure (${studios.photoExposure})</span>
                <input id="photo-exposure-slider" type="range" min="-40" max="40" value="${studios.photoExposure}" />
              </label>
            </div>`
          : ""
      }

      <div class="card stack">
        <label class="field">
          <span>Describe AI analysis or image edit instruction</span>
          <textarea id="photo-prompt-input" rows="2" placeholder="e.g., Suggest pro color grading & write 3 captions, or turn sky into neon twilight">${escapeHtml(studios.photoPrompt)}</textarea>
        </label>
        <div class="row" style="flex-wrap:wrap;">
          <button class="btn-outline" style="flex:1;" data-action="run-photo-analyze" ${!studios.photoBase64 ? "disabled" : ""}>✦ AI Analyze</button>
          <button class="btn-gradient" style="flex:1;" data-action="run-photo-edit">✨ AI Edit / Gen</button>
        </div>
      </div>

      <div class="notice-banner amber">
        <strong>Photo Vision vs. AI Image Rendering</strong>
        <span>On-device filters &amp; Gemini Vision Photo Analysis work immediately on Firebase AI Logic. Generative AI Image Editing requires Firebase Blaze billing.</span>
      </div>

      ${
        studios.photoEdit.status === "loading"
          ? `<div class="card row"><span class="spinner"></span><span>Synthesizing AI image (may take 30–60s)…</span></div>`
          : studios.photoEdit.status === "success"
          ? `<div class="card stack">
              <div class="row-between">
                <span class="bubble-label">AI GENERATED RESULT</span>
                <a class="btn-outline small" href="${studios.photoEdit.imageUrl}" download="arman-ai-edit.png">⬇ Download</a>
              </div>
              <img src="${studios.photoEdit.imageUrl}" alt="AI edited result" style="width:100%; max-height:360px; object-fit:contain; border-radius:14px;" />
            </div>`
          : studios.photoEdit.status === "error"
          ? `<div class="error-banner"><strong>AI Image Edit Error:</strong> ${escapeHtml(studios.photoEdit.error)}</div>`
          : ""
      }

      ${renderStreamCard(
        studios.photoAnalysis,
        "Upload a photo and tap 'AI Analyze' for lighting critique, composition tips, text extraction, or bilingual captions.",
        "photoAnalysis"
      )}
    </div>
  `;
}

export function renderVideoStudioScreen(ctx) {
  const { studios } = ctx;
  const modes = ["Full Video Script", "Shot List & B-Roll", "Editing Cut Sheet", "Viral Intro Hooks"];
  const durations = ["30s Short/Reel", "60s Reel", "5-Min YouTube", "10-Min Deep Dive"];

  return `
    <div class="page">
      ${renderStudioHeader("Video Studio", "AI DIRECTOR • SCRIPTS • EDITING ASSISTANT")}
      <div class="notice-banner emerald">
        <strong>AI Pre-Production Active • Cloud Video Rendering External</strong>
        <span>Scripts, shot lists, voiceover cues, and editing cut sheets run live via Gemini AI. Direct MP4 video rendering requires connecting an external video API (e.g., Veo or Runway).</span>
      </div>
      <div class="card stack">
        <div class="chip-row">
          ${modes
            .map(
              (m) =>
                `<button class="chip ${studios.videoMode === m ? "selected" : ""}" data-action="set-video-mode" data-val="${escapeHtml(m)}">${escapeHtml(m)}</button>`
            )
            .join("")}
        </div>
        <div class="chip-row">
          ${durations
            .map(
              (d) =>
                `<button class="chip ${studios.videoDuration === d ? "selected" : ""}" data-action="set-video-duration" data-val="${escapeHtml(d)}">${escapeHtml(d)}</button>`
            )
            .join("")}
        </div>
        <label class="field">
          <span>Describe your video concept</span>
          <textarea id="video-topic-input" rows="2" placeholder="e.g., Cinematic smartphone unboxing with fast transitions">${escapeHtml(studios.videoTopic)}</textarea>
        </label>
        <button class="btn-gradient" data-action="run-video">✦ Generate ${escapeHtml(studios.videoMode)}</button>
      </div>
      ${renderStreamCard(
        studios.video,
        "Choose a video production format and duration to generate a timestamped script, shot list, or editing guide.",
        "video"
      )}
    </div>
  `;
}

export function renderYouTubeScreen(ctx) {
  const { studios } = ctx;
  const yt = studios.youtube;
  return `
    <div class="page">
      ${renderStudioHeader("YouTube Research", "IDEAS • HIGH-CTR TITLES • SEO DESCRIPTIONS • TAGS")}
      <div class="notice-banner emerald">
        <strong>AI Strategy Live • Live YouTube Metrics Optional</strong>
        <span>Trending ideas, high-CTR titles, SEO descriptions, and thumbnail briefs run live via Gemini AI.</span>
      </div>
      <div class="card stack">
        <label class="field">
          <span>Channel niche or video topic</span>
          <input id="youtube-topic-input" type="text" value="${escapeHtml(studios.youtubeTopic)}" placeholder="e.g., AI Tools for Students in Hindi, Budget Tech Reviews 2026" />
        </label>
        <button class="btn-gradient" data-action="run-youtube">▶ Generate YouTube Research Brief</button>
      </div>

      ${
        yt.status === "loading"
          ? `<div class="card row"><span class="spinner"></span><span>Researching titles, SEO &amp; thumbnail hooks…</span></div>`
          : yt.status === "error"
          ? `<div class="error-banner">${escapeHtml(yt.error)}</div>`
          : yt.status === "success"
          ? `
            <div class="card stack">
              <div class="row-between"><span class="bubble-label">TOPIC STRATEGY</span><button class="icon-btn" data-action="copy-text" data-text="${escapeHtml(yt.data.topicSummary)}">📋</button></div>
              <p>${escapeHtml(yt.data.topicSummary)}</p>
            </div>
            <div class="card stack">
              <div class="row-between"><span class="bubble-label">HIGH-CTR TITLES</span><button class="icon-btn" data-action="copy-text" data-text="${escapeHtml(yt.data.highCtrTitles.join("\n"))}">📋</button></div>
              ${yt.data.highCtrTitles
                .map(
                  (t, i) =>
                    `<button class="user-row" style="text-align:left;" data-action="copy-text" data-text="${escapeHtml(t)}"><span>${i + 1}. ${escapeHtml(t)}</span></button>`
                )
                .join("")}
            </div>
            <div class="card stack">
              <span class="bubble-label">TRENDING VIDEO ANGLES</span>
              ${yt.data.trendingAngles.map((a) => `<p>• ${escapeHtml(a)}</p>`).join("")}
            </div>
            <div class="card stack">
              <div class="row-between"><span class="bubble-label">SEO DESCRIPTION</span><button class="icon-btn" data-action="copy-text" data-text="${escapeHtml(yt.data.seoDescription)}">📋</button></div>
              <div class="output-card">${escapeHtml(yt.data.seoDescription)}</div>
            </div>
            <div class="card stack">
              <span class="bubble-label">THUMBNAIL CONCEPT</span>
              <p>${escapeHtml(yt.data.thumbnailIdea)}</p>
            </div>
            <div class="card stack">
              <div class="row-between"><span class="bubble-label">KEYWORD TAGS</span><button class="icon-btn" data-action="copy-text" data-text="${escapeHtml(yt.data.tags.join(", "))}">📋</button></div>
              <div class="chip-row">
                ${yt.data.tags.map((tag) => `<span class="pill-badge">#${escapeHtml(tag)}</span>`).join("")}
              </div>
            </div>
          `
          : `<div class="card"><p class="muted">Enter your niche above to receive structured video angles, 5 clickable titles, a ready-to-paste SEO description, keyword tags, and a thumbnail concept.</p></div>`
      }
    </div>
  `;
}

export function renderCreatorScreen(ctx) {
  const { studios } = ctx;
  const formats = ["Instagram Captions", "Reels/Shorts Script", "Viral Hashtags", "X / LinkedIn Thread", "Brand Pitch"];
  const tones = ["Bold & Viral", "Professional", "Storytelling", "Witty", "Inspirational"];
  return `
    <div class="page">
      ${renderStudioHeader("AI Creator", "CAPTIONS • SCRIPTS • HASHTAGS • COPY")}
      <div class="card stack">
        <div class="chip-row">
          ${formats
            .map(
              (f) =>
                `<button class="chip ${studios.creatorFormat === f ? "selected" : ""}" data-action="set-creator-format" data-val="${escapeHtml(f)}">${escapeHtml(f)}</button>`
            )
            .join("")}
        </div>
        <div class="chip-row">
          ${tones
            .map(
              (t) =>
                `<button class="chip ${studios.creatorTone === t ? "selected" : ""}" data-action="set-creator-tone" data-val="${escapeHtml(t)}">${escapeHtml(t)}</button>`
            )
            .join("")}
        </div>
        <label class="field">
          <span>What are you creating content about?</span>
          <textarea id="creator-topic-input" rows="2" placeholder="e.g., Launching my new AI app Arman AI in India">${escapeHtml(studios.creatorTopic)}</textarea>
        </label>
        <button class="btn-gradient" data-action="run-creator">✦ Create ${escapeHtml(studios.creatorFormat)}</button>
      </div>
      ${renderStreamCard(
        studios.creator,
        "Select a format and tone above to generate polished, ready-to-post creative content in English or Hindi.",
        "creator"
      )}
    </div>
  `;
}

export function renderToolsScreen(ctx) {
  const { studios } = ctx;
  const tools = ["Hindi ↔ English", "Summarizer", "Grammar & Polish", "Code & Tech"];
  return `
    <div class="page">
      ${renderStudioHeader("AI Tools", "TRANSLATE • SUMMARIZE • REWRITE • CODE")}
      <div class="card stack">
        <div class="chip-row">
          ${tools
            .map(
              (t) =>
                `<button class="chip ${studios.toolName === t ? "selected" : ""}" data-action="set-tool-name" data-val="${escapeHtml(t)}">${escapeHtml(t)}</button>`
            )
            .join("")}
        </div>
        <label class="field">
          <span>Paste text, code, or message for ${escapeHtml(studios.toolName)}</span>
          <textarea id="tools-input" rows="4">${escapeHtml(studios.toolInput)}</textarea>
        </label>
        <button class="btn-gradient" data-action="run-tool">✦ Run ${escapeHtml(studios.toolName)}</button>
      </div>
      ${renderStreamCard(
        studios.tools,
        "Pick a utility above and paste any text or question to process it instantly with Arman AI.",
        "tools"
      )}
      <div class="card stack">
        <h3>AI Services &amp; API Status</h3>
        <div class="row-between"><span>Gemini AI &amp; Vision</span><span class="status-tag active">Active (Firebase AI Logic)</span></div>
        <div class="row-between"><span>Cloud Auth &amp; Chat Sync</span><span class="status-tag active">Active (Firestore + Google)</span></div>
        <div class="row-between"><span>Voice Input &amp; TTS</span><span class="status-tag active">Active (Browser Web Speech)</span></div>
        <div class="row-between"><span>Installable Web App (PWA)</span><span class="status-tag active">Active (Service Worker + Manifest)</span></div>
        <div class="row-between"><span>Live Web Search API</span><span class="status-tag suspended">Requires External Search Key</span></div>
        <div class="row-between"><span>AI Image Rendering</span><span class="status-tag suspended">Requires Firebase Blaze Plan</span></div>
      </div>
    </div>
  `;
}

export function renderAdminScreen(ctx) {
  const { isAdmin, branding, customLogo, adminUsers, adminBanner } = ctx;
  if (!isAdmin) {
    return `
      <div class="page">
        ${renderStudioHeader("Admin Console", "OWNER PROFILE • BRANDING & LOGO • USERS")}
        <div class="card stack centered">
          <div style="font-size:2.4rem;">🔒</div>
          <h3>Admin Access Restricted</h3>
          <p class="muted">This Admin Area is protected by zero-trust Firestore security rules. Sign in with the verified App Owner Google account to manage branding, logo settings, and users.</p>
        </div>
      </div>
    `;
  }

  return `
    <div class="page">
      ${renderStudioHeader("Admin Console", "OWNER PROFILE • BRANDING & LOGO • USERS")}
      ${adminBanner ? `<div class="notice-banner emerald"><strong>${escapeHtml(adminBanner)}</strong></div>` : ""}

      <div class="card accent-purple stack">
        <h3>App Logo Settings</h3>
        <div class="row">
          <div class="brand-logo-wrap lg"><img src="${customLogo || "./assets/icon.svg"}" alt="Arman AI Logo" /></div>
          <div style="flex:1;">
            <strong>${customLogo ? "Personal Photo Active" : "Default Arman AI Logo"}</strong>
            <p class="muted small">Replace the AI logo anytime with your personal photo.</p>
          </div>
        </div>
        <div class="row">
          <label class="btn-outline" style="flex:1; cursor:pointer;">
            Upload Photo
            <input id="admin-logo-input" type="file" accept="image/*" class="hidden" />
          </label>
          <button class="btn-outline" data-action="reset-custom-logo" ${!customLogo ? "disabled" : ""}>Default</button>
        </div>
      </div>

      <form id="admin-branding-form" class="card stack">
        <h3>App Branding &amp; Owner Profile</h3>
        <label class="field"><span>App Display Name</span><input name="appName" value="${escapeHtml(branding.appName)}" required /></label>
        <label class="field"><span>App Tagline</span><input name="tagline" value="${escapeHtml(branding.tagline)}" required /></label>
        <label class="field"><span>Home Welcome Headline</span><input name="welcomeMessage" value="${escapeHtml(branding.welcomeMessage)}" required /></label>
        <label class="field"><span>App Owner Name</span><input name="ownerName" value="${escapeHtml(branding.ownerName)}" required /></label>
        <label class="field"><span>Owner Role / Title</span><input name="ownerTitle" value="${escapeHtml(branding.ownerTitle)}" /></label>
        <label class="field"><span>Owner Bio</span><textarea name="ownerBio" rows="2">${escapeHtml(branding.ownerBio)}</textarea></label>
        <button type="submit" class="btn-gradient">💾 Save Branding to Cloud</button>
      </form>

      <div class="card stack">
        <h3>User Management (${adminUsers.length})</h3>
        ${
          adminUsers.length === 0
            ? `<p class="muted">No registered users found yet.</p>`
            : adminUsers
                .map((u) => {
                  const active = u.accountStatus === "active";
                  return `
                    <div class="user-row">
                      <div>
                        <strong>${escapeHtml(u.displayName || "User")}</strong>
                        <div class="muted small">${escapeHtml(u.email || "")}</div>
                        <span class="status-tag ${active ? "active" : "suspended"}">ROLE: ${escapeHtml(String(u.role || "user").toUpperCase())} • ${escapeHtml(String(u.accountStatus || "active").toUpperCase())}</span>
                      </div>
                      <button class="btn-outline small ${active ? "danger" : ""}" data-action="toggle-user-status" data-uid="${escapeHtml(u.userId || u.id)}" data-status="${active ? "suspended" : "active"}" data-role="${escapeHtml(u.role || "user")}">
                        ${active ? "Suspend" : "Activate"}
                      </button>
                    </div>
                  `;
                })
                .join("")
        }
      </div>
    </div>
  `;
}
