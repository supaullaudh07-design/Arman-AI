// Arman AI — Firebase AI Logic Web SDK Repository
// Mirrors NexoraAiRepository.kt using real streaming Gemini models with automatic fallback.

import {
  getAI,
  getGenerativeModel,
  GoogleAIBackend,
  Schema,
} from "https://www.gstatic.com/firebasejs/12.1.0/firebase-ai.js";

const PRIMARY_MODEL = "gemini-2.5-flash";
const FALLBACK_MODEL = "gemini-2.5-flash-lite";
const IMAGE_MODEL = "gemini-2.5-flash-image";

const SYSTEM_INSTRUCTION =
  "You are Arman AI ('One AI. Every Task.'), a sharp, helpful, premium AI super assistant. Give accurate, well-structured, concise, and practical answers. Never fabricate real-time web browsing results if you do not have live internet search data.";

function languageInstruction(language) {
  switch (language) {
    case "en":
      return "Respond clearly and naturally in English.";
    case "hi":
      return "Respond clearly and naturally in Hindi (Devanagari script), keeping technical terms understandable.";
    default:
      return "Respond in the same language the user writes in (Hindi, Hinglish, or English). You are fluent in both Hindi and English.";
  }
}

export class ArmanAiService {
  constructor(firebaseApp) {
    this.ai = getAI(firebaseApp, { backend: new GoogleAIBackend() });

    this.primaryChat = getGenerativeModel(this.ai, {
      model: PRIMARY_MODEL,
      systemInstruction: SYSTEM_INSTRUCTION,
    });
    this.fallbackChat = getGenerativeModel(this.ai, {
      model: FALLBACK_MODEL,
      systemInstruction: SYSTEM_INSTRUCTION,
    });

    const youtubeSchema = Schema.object({
      properties: {
        topicSummary: Schema.string({ description: "Brief 2-sentence strategic overview" }),
        trendingAngles: Schema.array({ items: Schema.string() }),
        highCtrTitles: Schema.array({ items: Schema.string() }),
        seoDescription: Schema.string(),
        tags: Schema.array({ items: Schema.string() }),
        thumbnailIdea: Schema.string(),
      },
    });

    this.primaryYouTube = getGenerativeModel(this.ai, {
      model: PRIMARY_MODEL,
      generationConfig: {
        responseMimeType: "application/json",
        responseSchema: youtubeSchema,
      },
    });
    this.fallbackYouTube = getGenerativeModel(this.ai, {
      model: FALLBACK_MODEL,
      generationConfig: {
        responseMimeType: "application/json",
        responseSchema: youtubeSchema,
      },
    });

    this.imageModel = getGenerativeModel(this.ai, {
      model: IMAGE_MODEL,
      generationConfig: {
        responseModalities: ["IMAGE", "TEXT"],
      },
    });
  }

  async runWithFallback(primary, fallback, fn) {
    try {
      return await fn(primary);
    } catch (err) {
      const msg = String(err?.message || "").toLowerCase();
      if (msg.includes("401") || msg.includes("403") || msg.includes("app check")) {
        throw err;
      }
      return await fn(fallback);
    }
  }

  async streamChatReply(historyMessages, userPrompt, language, voiceFriendly, onChunk) {
    const history = (historyMessages || []).slice(-14).map((m) => ({
      role: m.sender === "assistant" ? "model" : "user",
      parts: [{ text: m.content }],
    }));

    const decorated = [
      languageInstruction(language),
      voiceFriendly
        ? "Keep the response conversational, natural, and concise so it sounds great when spoken aloud."
        : "",
      `\n\nUser: ${userPrompt}`,
    ]
      .filter(Boolean)
      .join(" ");

    return this.runWithFallback(this.primaryChat, this.fallbackChat, async (model) => {
      const chat = model.startChat({ history });
      const result = await chat.sendMessageStream(decorated);
      let accumulated = "";
      for await (const chunk of result.stream) {
        const delta = chunk.text();
        if (delta) {
          accumulated += delta;
          if (onChunk) onChunk(accumulated);
        }
      }
      return accumulated;
    });
  }

  async streamStudioPrompt(directive, userInput, language, onChunk) {
    const prompt = `${directive}\n${languageInstruction(language)}\n\nRequest:\n${userInput}`;
    return this.runWithFallback(this.primaryChat, this.fallbackChat, async (model) => {
      const result = await model.generateContentStream(prompt);
      let accumulated = "";
      for await (const chunk of result.stream) {
        const delta = chunk.text();
        if (delta) {
          accumulated += delta;
          if (onChunk) onChunk(accumulated);
        }
      }
      return accumulated;
    });
  }

  async generateYouTubeResearch(topic, language) {
    const prompt = `Act as a top YouTube growth strategist and SEO researcher. ${languageInstruction(
      language
    )} Create a structured YouTube research brief for the topic: "${topic}".`;

    const jsonText = await this.runWithFallback(
      this.primaryYouTube,
      this.fallbackYouTube,
      async (model) => {
        const res = await model.generateContent(prompt);
        return res.response.text();
      }
    );

    const parsed = JSON.parse(jsonText);
    return {
      topicSummary: parsed.topicSummary || "",
      trendingAngles: Array.isArray(parsed.trendingAngles) ? parsed.trendingAngles : [],
      highCtrTitles: Array.isArray(parsed.highCtrTitles) ? parsed.highCtrTitles : [],
      seoDescription: parsed.seoDescription || "",
      tags: Array.isArray(parsed.tags) ? parsed.tags : [],
      thumbnailIdea: parsed.thumbnailIdea || "",
    };
  }

  async analyzePhoto(base64Data, mimeType, instruction, language, onChunk) {
    const textPrompt = `${languageInstruction(
      language
    )} Analyze this photo carefully and respond to: ${
      instruction || "Describe this photo, suggest color/lighting edits, and write 3 social captions."
    }`;

    const parts = [
      { inlineData: { data: base64Data, mimeType } },
      { text: textPrompt },
    ];

    return this.runWithFallback(this.primaryChat, this.fallbackChat, async (model) => {
      const result = await model.generateContentStream(parts);
      let accumulated = "";
      for await (const chunk of result.stream) {
        const delta = chunk.text();
        if (delta) {
          accumulated += delta;
          if (onChunk) onChunk(accumulated);
        }
      }
      return accumulated;
    });
  }

  async generateOrEditImage(prompt, base64Data = null, mimeType = "image/jpeg") {
    const parts = base64Data
      ? [{ inlineData: { data: base64Data, mimeType } }, { text: prompt }]
      : [{ text: prompt }];

    const res = await this.imageModel.generateContent(parts);
    const candidates = res.response?.candidates || [];
    for (const c of candidates) {
      for (const p of c.content?.parts || []) {
        if (p.inlineData?.data) {
          const outMime = p.inlineData.mimeType || "image/png";
          return `data:${outMime};base64,${p.inlineData.data}`;
        }
      }
    }
    throw new Error(
      "No edited image was returned by the model. Note: Gemini image generation requires the Firebase Blaze plan."
    );
  }
}
