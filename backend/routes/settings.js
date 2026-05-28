const express = require('express');
const router = express.Router();
const db = require('../config/db');
const auth = require('../middleware/auth');

// 1. GET USER SETTINGS
router.get('/', auth, async (req, res) => {
  const { uid } = req.user;

  try {
    const settingsQuery = 'SELECT * FROM user_settings WHERE user_id = $1';
    let result = await db.query(settingsQuery, [uid]);

    if (result.rows.length === 0) {
      // If settings row doesn't exist, create it with defaults
      const insertQuery = 'INSERT INTO user_settings (user_id) VALUES ($1) RETURNING *';
      result = await db.query(insertQuery, [uid]);
    }

    res.json({
      success: true,
      settings: {
        darkMode: result.rows[0].dark_mode,
        narration: result.rows[0].narration,
        soundEffects: result.rows[0].sound_effects,
        language: result.rows[0].language
      }
    });
  } catch (error) {
    console.error('❌ Error in GET /settings:', error.message);
    res.status(500).json({ error: 'Server error fetching user settings' });
  }
});

// 2. UPDATE USER SETTINGS
router.put('/', auth, async (req, res) => {
  const { uid } = req.user;
  const { darkMode, narration, soundEffects, language } = req.body;

  try {
    // Select existing values as fallback
    let currentResult = await db.query('SELECT * FROM user_settings WHERE user_id = $1', [uid]);
    if (currentResult.rows.length === 0) {
      // Create defaults first if they don't exist
      await db.query('INSERT INTO user_settings (user_id) VALUES ($1) ON CONFLICT DO NOTHING', [uid]);
      currentResult = await db.query('SELECT * FROM user_settings WHERE user_id = $1', [uid]);
    }

    const current = currentResult.rows[0];

    const updateQuery = `
      UPDATE user_settings 
      SET dark_mode = $1, narration = $2, sound_effects = $3, language = $4
      WHERE user_id = $5
      RETURNING *
    `;

    const updatedResult = await db.query(updateQuery, [
      darkMode !== undefined ? darkMode : current.dark_mode,
      narration !== undefined ? narration : current.narration,
      soundEffects !== undefined ? soundEffects : current.sound_effects,
      language || current.language,
      uid
    ]);

    res.json({
      success: true,
      message: 'User settings updated successfully.',
      settings: {
        darkMode: updatedResult.rows[0].dark_mode,
        narration: updatedResult.rows[0].narration,
        soundEffects: updatedResult.rows[0].sound_effects,
        language: updatedResult.rows[0].language
      }
    });
  } catch (error) {
    console.error('❌ Error in PUT /settings:', error.message);
    res.status(500).json({ error: 'Server error updating user settings' });
  }
});

module.exports = router;
