const admin = require('firebase-admin');
const serviceAccount = require('./admin-key.json');

admin.initializeApp({
  credential: admin.credential.cert(serviceAccount)
});

const rules = `
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }
    match /{document=**} {
      allow read, write: if request.auth != null;
    }
  }
}
`;

admin.securityRules().releaseFirestoreRulesetFromSource(rules)
  .then(() => {
    console.log("✅ Quy tắc bảo mật (Security Rules) đã được mở khóa tự động!");
    process.exit(0);
  })
  .catch((err) => {
    console.error("Lỗi:", err);
    process.exit(1);
  });
