import { initializeApp } from 'firebase/app';
import { getAuth } from 'firebase/auth';
import { getFirestore } from 'firebase/firestore';
import { getStorage } from 'firebase/storage';

// Vui lòng cập nhật các biến môi trường trong file .env.local nếu cần deploy
const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY || "AIzaSyAZdGIvP33RxCRyYkGgN-16iUCKPWcyySw",
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || "xonvccna8.firebaseapp.com",
  databaseURL: import.meta.env.VITE_FIREBASE_DATABASE_URL || "https://xonvccna8-default-rtdb.asia-southeast1.firebasedatabase.app",
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || "xonvccna8",
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || "xonvccna8.firebasestorage.app",
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || "1020466597141",
  appId: import.meta.env.VITE_FIREBASE_APP_ID || "1:1020466597141:web:8325e954b3b6c9708aed1c",
  measurementId: import.meta.env.VITE_FIREBASE_MEASUREMENT_ID || "G-Q6RSC6B1RB"
};

// Initialize Firebase
const app = initializeApp(firebaseConfig);

// Initialize services
export const auth = getAuth(app);
export const db = getFirestore(app);
export const storage = getStorage(app);

export default app;
