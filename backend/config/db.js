const { Pool } = require('pg');
require('dotenv').config();

// Create PostgreSQL connection pool
const pool = new Pool({
  user: process.env.PGUSER,
  host: process.env.PGHOST,
  database: process.env.PGDATABASE,
  password: process.env.PGPASSWORD,
  port: process.env.PGPORT,
});

// Test connection on startup
pool.query('SELECT NOW()', (err, res) => {
  if (err) {
    console.error('❌ Database connection error:', err.message);
  } else {
    console.log('✅ Database connected successfully at:', res.rows[0].now);
    // Auto-run schema modification to support AI custom story dialogues and quizzes
    pool.query('ALTER TABLE stories ADD COLUMN IF NOT EXISTS dialogues TEXT', (alterErr) => {
      if (alterErr) {
        console.error('⚠️ Failed to auto-migrate schema for dialogues:', alterErr.message);
      } else {
        pool.query('ALTER TABLE stories ADD COLUMN IF NOT EXISTS quiz TEXT', (quizErr) => {
          if (quizErr) {
            console.error('⚠️ Failed to auto-migrate schema for quiz:', quizErr.message);
          } else {
            console.log('✅ Database schema verified: dialogues and quiz columns are active.');
            // Clean up old preset mock stories from DB for pure AI storytelling catalog
            pool.query("DELETE FROM stories WHERE id IN ('crystal_cave', 'dino_valley', 'cosmic_reef', 'lost_phoenix', 'galaxy_quest')", (delErr) => {
              if (delErr) {
                console.error('⚠️ Failed to clean up preset mock stories:', delErr.message);
              } else {
                console.log('✅ Preset mock stories successfully cleaned up from database.');
              }
            });
          }
        });
      }
    });
  }
});

module.exports = {
  query: (text, params) => pool.query(text, params),
  pool,
};
