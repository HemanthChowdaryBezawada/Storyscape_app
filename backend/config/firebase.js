const admin = require('firebase-admin');
const fs = require('fs');
const path = require('path');
require('dotenv').config();

const serviceAccountPath = process.env.FIREBASE_SERVICE_ACCOUNT_KEY || './config/firebase-service-account.json';
const resolvedPath = path.resolve(serviceAccountPath);

let firebaseInitialized = false;

if (fs.existsSync(resolvedPath)) {
  try {
    const serviceAccount = require(resolvedPath);
    admin.initializeApp({
      credential: admin.credential.cert(serviceAccount)
    });
    console.log('✅ Firebase Admin SDK initialized successfully.');
    firebaseInitialized = true;
  } catch (error) {
    console.error('❌ Failed to initialize Firebase Admin SDK:', error.message);
  }
} else {
  console.warn('⚠️ Warning: Firebase service account key not found at', resolvedPath);
  console.warn('⚠️ Authentication verification will fail until you place your Firebase service account JSON key there.');
}

module.exports = {
  admin,
  isInitialized: () => firebaseInitialized
};
