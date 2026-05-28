const express = require('express');
const router = express.Router();
const db = require('../config/db');
const auth = require('../middleware/auth');

// POST /api/quizzes/submit
router.post('/submit', auth, async (req, res) => {
  const { uid } = req.user;
  const { storyId, score, totalQuestions } = req.body;

  if (score === undefined || totalQuestions === undefined || !storyId) {
    return res.status(400).json({ error: 'Missing required parameters: storyId, score, totalQuestions' });
  }

  try {
    // 1. Calculate XP earned: 40 XP per correct question
    const xpEarned = score * 40;

    // 2. Insert into quiz_attempts
    const insertAttemptQuery = `
      INSERT INTO quiz_attempts (user_id, story_id, score, total_questions, xp_earned)
      VALUES ($1, $2, $3, $4, $5)
      RETURNING *
    `;
    await db.query(insertAttemptQuery, [uid, storyId, score, totalQuestions, xpEarned]);

    // 3. Update user total XP in users table
    const updateUserXpQuery = `
      UPDATE users 
      SET xp = xp + $1 
      WHERE id = $2 
      RETURNING xp
    `;
    const userResult = await db.query(updateUserXpQuery, [xpEarned, uid]);
    if (userResult.rows.length === 0) {
      return res.status(404).json({ error: 'User profile not found' });
    }
    const newTotalXp = userResult.rows[0].xp;

    // 4. Determine badge unlocks
    let badgeUnlocked = null;
    if (score === totalQuestions) {
      // 100% Score badge triggers
      let badgeIdToUnlock = 'dragon_master'; // Default if they ace it
      if (storyId === 'cosmic_reef') {
        badgeIdToUnlock = 'voyager';
      } else if (storyId === 'dino_valley') {
        badgeIdToUnlock = 'dino_tamer';
      }

      // Try inserting the badge
      const badgeInsertResult = await db.query(
        'INSERT INTO user_badges (user_id, badge_id) VALUES ($1, $2) ON CONFLICT DO NOTHING RETURNING *',
        [uid, badgeIdToUnlock]
      );
      
      if (badgeInsertResult.rows.length > 0) {
        badgeUnlocked = badgeIdToUnlock;
      }
    }

    res.json({
      success: true,
      message: 'Quiz score submitted successfully.',
      xpEarned: xpEarned,
      totalXp: newTotalXp,
      badgeUnlocked: badgeUnlocked
    });
  } catch (error) {
    console.error('❌ Error in /quizzes/submit:', error.message);
    res.status(500).json({ error: 'Server error processing quiz scores' });
  }
});

module.exports = router;
