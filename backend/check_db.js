const db = require('./config/db');

async function check() {
  try {
    const res = await db.query('SELECT * FROM users');
    console.log('--- USERS IN DATABASE ---');
    console.log(res.rows);
    
    const settings = await db.query('SELECT * FROM user_settings');
    console.log('--- USER SETTINGS ---');
    console.log(settings.rows);
    
    process.exit(0);
  } catch (err) {
    console.error('❌ Error querying database:', err.message);
    process.exit(1);
  }
}

check();
