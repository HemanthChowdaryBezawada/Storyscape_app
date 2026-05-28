const express = require('express');
const router = express.Router();
const db = require('../config/db');
const auth = require('../middleware/auth');

// 1. SYNC USER PROFILE (Create or update last active)
router.post('/sync', auth, async (req, res) => {
  const { uid, email, name } = req.user;
  
  try {
    // Check if user already exists in PostgreSQL
    const userSelect = await db.query('SELECT * FROM users WHERE id = $1', [uid]);
    
    if (userSelect.rows.length === 0) {
      // User doesn't exist, create user profile
      const baseUsername = email.split('@')[0];
      const randNum = Math.floor(100 + Math.random() * 900);
      const uniqueUsername = `${baseUsername}${randNum}`;
      
      const insertUserQuery = `
        INSERT INTO users (id, email, display_name, username, avatar_url, xp, streak, last_active_date)
        VALUES ($1, $2, $3, $4, $5, 0, 1, CURRENT_DATE)
        RETURNING *
      `;
      const newUser = await db.query(insertUserQuery, [
        uid, 
        email, 
        name || 'Magic Reader', 
        uniqueUsername, 
        'img_alex_profile'
      ]);
      
      // Initialize settings for the user
      await db.query('INSERT INTO user_settings (user_id) VALUES ($1) ON CONFLICT DO NOTHING', [uid]);
      
      return res.status(201).json({
        success: true,
        message: 'User profile created and synced.',
        user: newUser.rows[0]
      });
    }
    
    // User exists, check and update active streak
    const user = userSelect.rows[0];
    const today = new Date().toISOString().split('T')[0];
    
    // Parse last active date to check difference
    const lastActiveDate = new Date(user.last_active_date);
    const lastActiveStr = lastActiveDate.toISOString().split('T')[0];
    
    let updatedStreak = user.streak;
    
    if (lastActiveStr !== today) {
      const yesterday = new Date();
      yesterday.setDate(yesterday.getDate() - 1);
      const yesterdayStr = yesterday.toISOString().split('T')[0];
      
      if (lastActiveStr === yesterdayStr) {
        // Active consecutive day: increment streak
        updatedStreak += 1;
      } else {
        // Broke streak: reset to 1
        updatedStreak = 1;
      }
      
      // Update last active date and streak
      await db.query(
        'UPDATE users SET streak = $1, last_active_date = CURRENT_DATE WHERE id = $2',
        [updatedStreak, uid]
      );
      user.streak = updatedStreak;
      user.last_active_date = today;
    }
    
    res.json({
      success: true,
      message: 'User session verified.',
      user: user
    });
  } catch (error) {
    console.error('❌ Error in /users/sync:', error.message);
    res.status(500).json({ error: 'Server error syncing profile' });
  }
});

// 2. GET USER PROFILE & STATISTICS
router.get('/profile', auth, async (req, res) => {
  const { uid } = req.user;
  
  try {
    const userQuery = 'SELECT * FROM users WHERE id = $1';
    const userResult = await db.query(userQuery, [uid]);
    
    if (userResult.rows.length === 0) {
      return res.status(404).json({ error: 'User not found' });
    }
    
    const user = userResult.rows[0];
    
    // Fetch counts of unlocked badges and completed stories
    const badgesQuery = 'SELECT badge_id FROM user_badges WHERE user_id = $1';
    const badgesResult = await db.query(badgesQuery, [uid]);
    const badgesList = badgesResult.rows.map(row => row.badge_id);
    
    const completedQuery = `
      SELECT COUNT(*) FROM user_progress 
      WHERE user_id = $1 AND progress_percent = 100
    `;
    const completedResult = await db.query(completedQuery, [uid]);
    const completedCount = parseInt(completedResult.rows[0].count);
    
    res.json({
      success: true,
      profile: {
        id: user.id,
        email: user.email,
        displayName: user.display_name,
        username: user.username,
        avatarUrl: user.avatar_url,
        bio: user.bio,
        favoriteGenre: user.favorite_genre,
        xp: user.xp,
        streak: user.streak,
        completedStoriesCount: completedCount,
        badges: badgesList
      }
    });
  } catch (error) {
    console.error('❌ Error in /users/profile GET:', error.message);
    res.status(500).json({ error: 'Server error fetching profile details' });
  }
});

// 3. UPDATE USER PROFILE DETAILS
router.put('/profile', auth, async (req, res) => {
  const { uid } = req.user;
  const { displayName, username, bio, avatarUrl, email, favoriteGenre, base64Avatar } = req.body;
  
  try {
    // Check username uniqueness if changing username
    if (username) {
      const checkUsername = await db.query(
        'SELECT id FROM users WHERE username = $1 AND id != $2', 
        [username, uid]
      );
      if (checkUsername.rows.length > 0) {
        return res.status(400).json({ error: 'Username is already taken' });
      }
    }

    // Check email uniqueness if changing email
    if (email) {
      const checkEmail = await db.query(
        'SELECT id FROM users WHERE email = $1 AND id != $2', 
        [email, uid]
      );
      if (checkEmail.rows.length > 0) {
        return res.status(400).json({ error: 'Email is already registered' });
      }
    }
    
    // Select existing values as fallback
    const userSelect = await db.query('SELECT * FROM users WHERE id = $1', [uid]);
    if (userSelect.rows.length === 0) {
      return res.status(404).json({ error: 'User not found' });
    }
    
    const currentUser = userSelect.rows[0];

    // Decode and save Base64 avatar if supplied
    let savedAvatarUrl = avatarUrl || currentUser.avatar_url;
    if (base64Avatar) {
      const fs = require('fs');
      const path = require('path');
      const uploadsDir = path.join(__dirname, '../uploads');
      if (!fs.existsSync(uploadsDir)) {
        fs.mkdirSync(uploadsDir, { recursive: true });
      }

      const base64Data = base64Avatar.replace(/^data:image\/\w+;base64,/, "");
      const buffer = Buffer.from(base64Data, 'base64');
      const filename = `avatar_${uid}_${Date.now()}.jpg`;
      const filePath = path.join(uploadsDir, filename);
      fs.writeFileSync(filePath, buffer);
      savedAvatarUrl = `/uploads/${filename}`;
    }
    
    const updateQuery = `
      UPDATE users 
      SET display_name = $1, username = $2, bio = $3, avatar_url = $4, email = $5, favorite_genre = $6
      WHERE id = $7
      RETURNING *
    `;
    
    const updatedResult = await db.query(updateQuery, [
      displayName || currentUser.display_name,
      username || currentUser.username,
      bio !== undefined ? bio : currentUser.bio,
      savedAvatarUrl,
      email || currentUser.email,
      favoriteGenre || currentUser.favorite_genre,
      uid
    ]);
    
    res.json({
      success: true,
      message: 'Profile updated successfully.',
      user: updatedResult.rows[0]
    });
  } catch (error) {
    console.error('❌ Error in /users/profile PUT:', error.message);
    res.status(500).json({ error: 'Server error updating profile' });
  }
});

module.exports = router;
