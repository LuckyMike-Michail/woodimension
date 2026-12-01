/**
 * Woodimension's Firebase web configuration. These values identify the project; they are public by design (every
 * website using Firebase ships them) and grant nothing: access is decided by the Firestore security rules
 * (backend/firestore.rules). No analytics or other optional services are started.
 */
export const FIREBASE_WEB_CONFIG = {
  apiKey: "AIzaSyBjCkznoCYFe2XeD6-JV7LjioraGfpL4O8",
  authDomain: "woodimension.firebaseapp.com",
  projectId: "woodimension",
  appId: "1:832683860219:web:8ed06b0ce77b056de6505e",
} as const
