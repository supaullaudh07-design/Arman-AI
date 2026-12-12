# Deploying Arman AI Web App (PWA)

The responsive **Arman AI** Progressive Web App lives in `/web` and shares the same Firebase Authentication, Cloud Firestore schema (`firestore.rules`), and Firebase AI Logic backend as the Android app (`:app`).

## Deploy to Firebase Hosting (Public Shareable URL)

1. Install the Firebase CLI and sign in:
   ```bash
   npm install -g firebase-tools
   firebase login
   ```
2. Select your Firebase project (ensure **Authentication → Google Sign-In**, **Cloud Firestore**, and **Firebase AI Logic** are enabled in Firebase Console):
   ```bash
   firebase use <your-firebase-project-id>
   ```
3. Deploy Hosting and Firestore Security Rules:
   ```bash
   firebase deploy --only hosting,firestore:rules
   ```
4. Open your public shareable URL (`https://<your-firebase-project-id>.web.app`) in Chrome on Android or desktop.
   - Firebase Hosting automatically serves `/__/firebase/init.json`, so no manual API keys need to be committed.
   - Chrome will show the **Install Arman AI** PWA prompt to add Arman AI to the home screen or desktop.
