-- AR StoryScape PostgreSQL Schema
-- Database Design for MVP Final Year Project

-- Enable UUID extension if needed (not strictly required since Firebase uses custom strings for UIDs)
-- CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 1. USERS TABLE
CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(128) PRIMARY KEY, -- Firebase UID
    email VARCHAR(255) UNIQUE NOT NULL,
    display_name VARCHAR(255),
    username VARCHAR(100) UNIQUE,
    avatar_url VARCHAR(255) DEFAULT 'img_alex_profile',
    bio TEXT DEFAULT 'Ready to explore magical stories!',
    favorite_genre VARCHAR(100) DEFAULT 'Fantasy',
    xp INT DEFAULT 0,
    streak INT DEFAULT 1,
    last_active_date DATE DEFAULT CURRENT_DATE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 2. STORIES TABLE
CREATE TABLE IF NOT EXISTS stories (
    id VARCHAR(100) PRIMARY KEY, -- e.g., 'crystal_cave', 'dino_valley'
    title VARCHAR(255) NOT NULL,
    description TEXT,
    duration VARCHAR(50) DEFAULT '15 min',
    xp_reward INT DEFAULT 200,
    difficulty VARCHAR(50) DEFAULT 'Easy',
    category VARCHAR(100) DEFAULT 'Fantasy',
    cover_image_res VARCHAR(100) DEFAULT 'img_crystal_cave_hero',
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 3. USER PROGRESS TABLE
CREATE TABLE IF NOT EXISTS user_progress (
    user_id VARCHAR(128) REFERENCES users(id) ON DELETE CASCADE,
    story_id VARCHAR(100) REFERENCES stories(id) ON DELETE CASCADE,
    progress_percent INT DEFAULT 0,
    last_read_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, story_id)
);

-- 4. QUIZ ATTEMPTS TABLE
CREATE TABLE IF NOT EXISTS quiz_attempts (
    id SERIAL PRIMARY KEY,
    user_id VARCHAR(128) REFERENCES users(id) ON DELETE CASCADE,
    story_id VARCHAR(100) REFERENCES stories(id) ON DELETE CASCADE,
    score INT NOT NULL,
    total_questions INT NOT NULL,
    xp_earned INT NOT NULL,
    attempted_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- 5. USER BADGES TABLE
CREATE TABLE IF NOT EXISTS user_badges (
    user_id VARCHAR(128) REFERENCES users(id) ON DELETE CASCADE,
    badge_id VARCHAR(100) NOT NULL, -- e.g., 'dragon_master', 'bookworm', 'voyager'
    unlocked_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, badge_id)
);

-- 6. USER SETTINGS TABLE
CREATE TABLE IF NOT EXISTS user_settings (
    user_id VARCHAR(128) PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    dark_mode BOOLEAN DEFAULT TRUE,
    narration BOOLEAN DEFAULT TRUE,
    sound_effects BOOLEAN DEFAULT TRUE,
    language VARCHAR(50) DEFAULT 'English (US)'
);

-- Database initialized. Presets removed for true AI-generated interactive story catalog persistence.
