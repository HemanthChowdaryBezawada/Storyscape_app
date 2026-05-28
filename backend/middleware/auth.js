const { admin, isInitialized } = require('../config/firebase');

module.exports = async (req, res, next) => {
  const authHeader = req.headers.authorization;

  if (!authHeader || !authHeader.startsWith('Bearer ')) {
    // Check if there is a mock header for offline local testing
    const mockUid = req.headers['x-mock-user-id'];
    if (mockUid) {
      req.user = { uid: mockUid, email: req.headers['x-mock-user-email'] || 'mock@example.com' };
      return next();
    }
    return res.status(401).json({ error: 'Unauthorized: No token provided' });
  }

  const token = authHeader.split('Bearer ')[1];

  // If token is a mock token, bypass verification (useful for development/testing)
  if (token === 'mock-token-alex-123') {
    req.user = { uid: 'alex_mock_uid', email: 'alex.explorer@storyscape.com' };
    return next();
  }

  // If Firebase Admin is not initialized, warn and reject (unless fallback is permitted)
  if (!isInitialized()) {
    console.warn('⚠️ Firebase token verification requested but Firebase Admin SDK is not initialized.');
    // Check for offline dev bypass
    const devBypass = req.headers['x-dev-bypass'] === 'true';
    if (devBypass) {
      try {
        const parts = token.split('.');
        if (parts.length === 3) {
          const payload = JSON.parse(Buffer.from(parts[1], 'base64').toString());
          req.user = {
            uid: payload.user_id || payload.sub || 'alex_mock_uid',
            email: payload.email || 'alex.explorer@storyscape.com',
            name: payload.name || 'Magic Reader'
          };
          console.log(`ℹ️ Dev Bypass: Extracted real user details from unverified JWT token (uid: ${req.user.uid}, email: ${req.user.email})`);
          return next();
        }
      } catch (e) {
        console.warn('⚠️ Failed to decode JWT payload:', e.message);
      }
      req.user = { uid: 'alex_mock_uid', email: 'alex.explorer@storyscape.com' };
      return next();
    }
    return res.status(503).json({ 
      error: 'Authentication Service Unavailable: Firebase Admin key missing on server' 
    });
  }

  try {
    const decodedToken = await admin.auth().verifyIdToken(token);
    req.user = {
      uid: decodedToken.uid,
      email: decodedToken.email,
      name: decodedToken.name,
      picture: decodedToken.picture
    };
    next();
  } catch (error) {
    console.error('❌ Token verification failed:', error.message);
    res.status(401).json({ error: 'Unauthorized: Invalid token' });
  }
};
