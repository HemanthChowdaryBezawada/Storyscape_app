const express = require('express');
const cors = require('cors');
require('dotenv').config();

// Configs & Services
const db = require('./config/db');
require('./config/firebase');

// Route Modules
const usersRoutes = require('./routes/users');
const storiesRoutes = require('./routes/stories');
const quizzesRoutes = require('./routes/quizzes');
const settingsRoutes = require('./routes/settings');

const path = require('path');
const app = express();
const PORT = process.env.PORT || 5000;

// Middleware
app.use(cors());
app.use(express.json({ limit: '10mb' }));
app.use(express.urlencoded({ limit: '10mb', extended: true }));
app.use('/uploads', express.static(path.join(__dirname, 'uploads')));

// Mount Routes
app.use('/api/users', usersRoutes);
app.use('/api/stories', storiesRoutes);
app.use('/api/quizzes', quizzesRoutes);
app.use('/api/settings', settingsRoutes);

// Base Health Check Route
app.get('/health', (req, res) => {
  res.json({
    status: 'UP',
    timestamp: new Date(),
    service: 'AR StoryScape Backend'
  });
});

// Global Error Handler
app.use((err, req, res, next) => {
  console.error('❌ Unhandled Server Error:', err.message);
  res.status(500).json({ error: 'Internal Server Error' });
});

// Start listening
app.listen(PORT, '0.0.0.0', () => {
  console.log(`🚀 Server running on port ${PORT} (0.0.0.0)`);
  console.log(`📡 API local base URL: http://localhost:${PORT}/api`);
  console.log(`📱 Android Emulator API base URL: http://10.0.2.2:${PORT}/api`);
});
