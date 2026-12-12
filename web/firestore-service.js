// Arman AI — Firebase Auth & Cloud Firestore Web Repository
// Mirrors the zero-trust schema and security rules in /firestore.rules.

import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  signOut,
  onAuthStateChanged,
} from "https://www.gstatic.com/firebasejs/12.1.0/firebase-auth.js";

import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  onSnapshot,
  query,
  orderBy,
  serverTimestamp,
  increment,
  writeBatch,
} from "https://www.gstatic.com/firebasejs/12.1.0/firebase-firestore.js";

import {
  BOOTSTRAPPED_ADMIN_EMAIL,
  DEFAULT_FIRESTORE_DATABASE_ID,
} from "./firebase-config.js";

export const DEFAULT_BRANDING = {
  appName: "Arman AI",
  tagline: "One AI. Every Task.",
  welcomeMessage: "Hello! How can I help you today?",
  ownerName: "Arman Founder",
  ownerTitle: "App Owner & Administrator",
  ownerBio: "Building Arman AI — One AI. Every Task.",
};

export class ArmanFirestoreService {
  constructor(firebaseApp, databaseId = DEFAULT_FIRESTORE_DATABASE_ID) {
    this.auth = getAuth(firebaseApp);
    this.provider = new GoogleAuthProvider();
    this.provider.setCustomParameters({ prompt: "select_account" });
    this.db =
      databaseId && databaseId !== "(default)"
        ? getFirestore(firebaseApp, databaseId)
        : getFirestore(firebaseApp);
  }

  onAuthChanged(callback) {
    return onAuthStateChanged(this.auth, callback);
  }

  async signInWithGoogle() {
    try {
      return await signInWithPopup(this.auth, this.provider);
    } catch (err) {
      if (err?.code === "auth/popup-blocked" || err?.code === "auth/cancelled-popup-request") {
        await signInWithRedirect(this.auth, this.provider);
        return null;
      }
      throw err;
    }
  }

  async signOutUser() {
    await signOut(this.auth);
  }

  requireUid() {
    const uid = this.auth.currentUser?.uid;
    if (!uid) throw new Error("Sign in with Google before accessing cloud data.");
    return uid;
  }

  async ensureUserProfile(user) {
    const ref = doc(this.db, "users", user.uid);
    const snap = await getDoc(ref);
    if (!snap.exists()) {
      const isOwner =
        Boolean(user.emailVerified) &&
        String(user.email || "").toLowerCase() === BOOTSTRAPPED_ADMIN_EMAIL.toLowerCase();
      const payload = {
        userId: user.uid,
        displayName: (user.displayName?.trim() || "Arman User").slice(0, 80),
        email: String(user.email || "").slice(0, 120),
        preferredLanguage: "bilingual",
        darkModeStyle: "obsidian",
        voiceAutoSpeak: true,
        accountStatus: "active",
        role: isOwner ? "admin" : "user",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      if (user.photoURL) {
        payload.photoUrl = String(user.photoURL).slice(0, 500);
      }
      await setDoc(ref, payload);
    }
  }

  async checkIsAdmin(user) {
    if (!user) return false;
    if (
      user.emailVerified &&
      String(user.email || "").toLowerCase() === BOOTSTRAPPED_ADMIN_EMAIL.toLowerCase()
    ) {
      return true;
    }
    try {
      const snap = await getDoc(doc(this.db, "admins", user.uid));
      return snap.exists();
    } catch {
      return false;
    }
  }

  observeUserProfile(uid, onData, onError) {
    return onSnapshot(
      doc(this.db, "users", uid),
      (snap) => onData(snap.exists() ? { id: snap.id, ...snap.data() } : null),
      onError
    );
  }

  async updateUserPreferences(uid, updates) {
    const currentUid = this.requireUid();
    if (currentUid !== uid) throw new Error("Refusing cross-user profile update.");
    const clean = { updatedAt: serverTimestamp() };
    if (typeof updates.displayName === "string" && updates.displayName.trim()) {
      clean.displayName = updates.displayName.trim().slice(0, 80);
    }
    if (updates.preferredLanguage) clean.preferredLanguage = updates.preferredLanguage;
    if (updates.darkModeStyle) clean.darkModeStyle = updates.darkModeStyle;
    if (typeof updates.voiceAutoSpeak === "boolean") clean.voiceAutoSpeak = updates.voiceAutoSpeak;
    await updateDoc(doc(this.db, "users", uid), clean);
  }

  observeBranding(onData, onError) {
    return onSnapshot(
      doc(this.db, "app_config", "branding"),
      (snap) => onData(snap.exists() ? { ...DEFAULT_BRANDING, ...snap.data() } : DEFAULT_BRANDING),
      (err) => {
        if (onError) onError(err);
        onData(DEFAULT_BRANDING);
      }
    );
  }

  async saveBranding(data) {
    this.requireUid();
    await setDoc(doc(this.db, "app_config", "branding"), {
      appName: (data.appName || "Arman AI").trim().slice(0, 40) || "Arman AI",
      tagline: (data.tagline || "One AI. Every Task.").trim().slice(0, 80) || "One AI. Every Task.",
      welcomeMessage:
        (data.welcomeMessage || "Hello! How can I help you today?").trim().slice(0, 120) ||
        "Hello! How can I help you today?",
      ownerName: (data.ownerName || "Arman Founder").trim().slice(0, 80) || "Arman Founder",
      ownerTitle: (data.ownerTitle || "").trim().slice(0, 80),
      ownerBio: (data.ownerBio || "").trim().slice(0, 300),
      updatedAt: serverTimestamp(),
    });
  }

  observeAllUsers(onData, onError) {
    return onSnapshot(
      collection(this.db, "users"),
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0));
        onData(list);
      },
      onError
    );
  }

  async updateUserByAdmin(targetUid, accountStatus, role) {
    this.requireUid();
    await updateDoc(doc(this.db, "users", targetUid), {
      accountStatus,
      role,
      updatedAt: serverTimestamp(),
    });
  }

  observeChatSessions(uid, onData, onError) {
    const q = query(
      collection(this.db, "users", uid, "chats"),
      orderBy("updatedAt", "desc")
    );
    return onSnapshot(
      q,
      (snap) => onData(snap.docs.map((d) => ({ id: d.id, ...d.data() }))),
      onError
    );
  }

  observeChatMessages(uid, chatId, onData, onError) {
    const q = query(
      collection(this.db, "users", uid, "chats", chatId, "messages"),
      orderBy("createdAt", "asc")
    );
    return onSnapshot(
      q,
      (snap) => onData(snap.docs.map((d) => ({ id: d.id, ...d.data() }))),
      onError
    );
  }

  async createChatSession(uid, title, featureMode, preview) {
    const currentUid = this.requireUid();
    if (currentUid !== uid) throw new Error("Cross-user chat creation denied.");
    const ref = doc(collection(this.db, "users", uid, "chats"));
    await setDoc(ref, {
      title: (title || "New Conversation").trim().slice(0, 120) || "New Conversation",
      featureMode: featureMode || "assistant",
      lastMessagePreview: String(preview || "").trim().slice(0, 240),
      messageCount: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return ref.id;
  }

  async appendMessage(uid, chatId, sender, content, language) {
    const currentUid = this.requireUid();
    if (currentUid !== uid) throw new Error("Cross-user message write denied.");
    const safeContent = String(content || "").trim().slice(0, 20000);
    if (!safeContent) throw new Error("Message content cannot be blank.");

    const chatRef = doc(this.db, "users", uid, "chats", chatId);
    const msgRef = doc(collection(this.db, "users", uid, "chats", chatId, "messages"));
    const batch = writeBatch(this.db);
    batch.set(msgRef, {
      sender,
      content: safeContent,
      language: language || "bilingual",
      createdAt: serverTimestamp(),
    });
    batch.update(chatRef, {
      lastMessagePreview: safeContent.slice(0, 240),
      messageCount: increment(1),
      updatedAt: serverTimestamp(),
    });
    await batch.commit();
  }

  async deleteChatSession(uid, chatId) {
    const currentUid = this.requireUid();
    if (currentUid !== uid) throw new Error("Cross-user chat delete denied.");
    const chatRef = doc(this.db, "users", uid, "chats", chatId);
    const msgsSnap = await getDocs(collection(this.db, "users", uid, "chats", chatId, "messages"));
    const batch = writeBatch(this.db);
    msgsSnap.forEach((m) => batch.delete(m.ref));
    batch.delete(chatRef);
    await batch.commit();
  }
}
