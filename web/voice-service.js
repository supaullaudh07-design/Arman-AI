// Arman AI — Browser Web Speech API Controller (SpeechRecognition + SpeechSynthesis)

export class ArmanVoiceService {
  constructor(onStateChange) {
    this.onStateChange = onStateChange;
    this.listening = false;
    this.speaking = false;
    this.partialText = "";
    this.error = null;
    this.recognition = null;
  }

  emit() {
    if (this.onStateChange) {
      this.onStateChange({
        listening: this.listening,
        speaking: this.speaking,
        partialText: this.partialText,
        error: this.error,
      });
    }
  }

  isRecognitionSupported() {
    return Boolean(window.SpeechRecognition || window.webkitSpeechRecognition);
  }

  startListening(languageCode, onFinalTranscript) {
    const SpeechRec = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SpeechRec) {
      this.error = "Speech recognition is not supported in this browser. Try Chrome on Android or desktop.";
      this.emit();
      return;
    }

    this.stopSpeaking();
    this.stopListening();

    const rec = new SpeechRec();
    rec.lang = languageCode === "hi" ? "hi-IN" : "en-IN";
    rec.interimResults = true;
    rec.continuous = false;

    this.recognition = rec;
    this.listening = true;
    this.partialText = "";
    this.error = null;
    this.emit();

    let finalText = "";
    rec.onresult = (event) => {
      let interim = "";
      for (let i = event.resultIndex; i < event.results.length; i++) {
        const transcript = event.results[i][0]?.transcript || "";
        if (event.results[i].isFinal) {
          finalText += transcript;
        } else {
          interim += transcript;
        }
      }
      this.partialText = (finalText || interim).trim();
      this.emit();
    };

    rec.onerror = (event) => {
      this.listening = false;
      this.error =
        event.error === "not-allowed"
          ? "Microphone permission was denied. Allow microphone access in Chrome site settings."
          : `Voice input error: ${event.error}`;
      this.emit();
    };

    rec.onend = () => {
      this.listening = false;
      const result = (finalText || this.partialText).trim();
      this.emit();
      if (result && onFinalTranscript) {
        onFinalTranscript(result);
      }
    };

    try {
      rec.start();
    } catch (e) {
      this.listening = false;
      this.error = e?.message || "Unable to start microphone.";
      this.emit();
    }
  }

  stopListening() {
    if (this.recognition) {
      try {
        this.recognition.stop();
      } catch {
        // ignore
      }
      this.recognition = null;
    }
    if (this.listening) {
      this.listening = false;
      this.emit();
    }
  }

  speak(text, languageCode) {
    if (!("speechSynthesis" in window) || !text) return;
    this.stopSpeaking();
    const cleaned = String(text).replace(/[*#`_]/g, "").trim();
    if (!cleaned) return;

    const utterance = new SpeechSynthesisUtterance(cleaned);
    utterance.lang = languageCode === "hi" ? "hi-IN" : "en-US";
    utterance.onstart = () => {
      this.speaking = true;
      this.emit();
    };
    utterance.onend = () => {
      this.speaking = false;
      this.emit();
    };
    utterance.onerror = () => {
      this.speaking = false;
      this.emit();
    };
    window.speechSynthesis.speak(utterance);
  }

  stopSpeaking() {
    if ("speechSynthesis" in window) {
      window.speechSynthesis.cancel();
    }
    if (this.speaking) {
      this.speaking = false;
      this.emit();
    }
  }
}
