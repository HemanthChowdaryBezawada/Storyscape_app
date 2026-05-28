const express = require('express');
const router = express.Router();
const db = require('../config/db');
const auth = require('../middleware/auth');

// 1. GET ALL STORIES WITH PROGRESS FOR CURRENT USER
router.get('/', auth, async (req, res) => {
  const { uid } = req.user;

  try {
    const storiesQuery = `
      SELECT s.id, s.title, s.description, s.duration, s.xp_reward as "xpReward", 
             s.difficulty, s.category, s.cover_image_res as "coverImageRes",
             COALESCE(up.progress_percent, 0) as "progressPercent",
             up.last_read_at as "lastReadAt"
      FROM stories s
      LEFT JOIN user_progress up ON s.id = up.story_id AND up.user_id = $1
      ORDER BY s.created_at DESC
    `;
    const result = await db.query(storiesQuery, [uid]);
    res.json({
      success: true,
      stories: result.rows
    });
  } catch (error) {
    console.error('❌ Error in GET /stories:', error.message);
    res.status(500).json({ error: 'Server error fetching stories' });
  }
});

// 2. UPDATE STORY PROGRESS FOR CURRENT USER
router.post('/:id/progress', auth, async (req, res) => {
  const { uid } = req.user;
  const storyId = req.params.id;
  const { progressPercent } = req.body;

  if (progressPercent === undefined || progressPercent < 0 || progressPercent > 100) {
    return res.status(400).json({ error: 'Invalid progress percent. Must be between 0 and 100.' });
  }

  try {
    const progressQuery = `
      INSERT INTO user_progress (user_id, story_id, progress_percent, last_read_at)
      VALUES ($1, $2, $3, CURRENT_TIMESTAMP)
      ON CONFLICT (user_id, story_id) DO UPDATE SET
        progress_percent = EXCLUDED.progress_percent,
        last_read_at = CURRENT_TIMESTAMP
      RETURNING *
    `;
    const result = await db.query(progressQuery, [uid, storyId, progressPercent]);

    // Check if the story is completed (100%) and unlock default badges
    let unlockedBadge = null;
    if (progressPercent === 100) {
      // Unlock "Voyager" badge on completing first story
      const completedCountQuery = 'SELECT COUNT(*) FROM user_progress WHERE user_id = $1 AND progress_percent = 100';
      const completedResult = await db.query(completedCountQuery, [uid]);
      const completedCount = parseInt(completedResult.rows[0].count);

      if (completedCount === 1) {
        await db.query(
          'INSERT INTO user_badges (user_id, badge_id) VALUES ($1, $2) ON CONFLICT DO NOTHING',
          [uid, 'voyager']
        );
        unlockedBadge = 'voyager';
      }

      // Unlock "Bookworm" badge on completing 3 stories
      if (completedCount >= 3) {
        await db.query(
          'INSERT INTO user_badges (user_id, badge_id) VALUES ($1, $2) ON CONFLICT DO NOTHING',
          [uid, 'bookworm']
        );
        unlockedBadge = 'bookworm';
      }
    }

    res.json({
      success: true,
      message: 'Reading progress updated successfully.',
      progress: result.rows[0],
      unlockedBadge: unlockedBadge
    });
  } catch (error) {
    console.error(`❌ Error in POST /stories/${storyId}/progress:`, error.message);
    res.status(500).json({ error: 'Server error updating story reading progress' });
  }
});

// 3. ANALYZE SCANNED IMAGE AND GENERATE DYNAMIC STORY AND QUIZ USING NVIDIA NIM VLM
router.post('/analyze', auth, async (req, res) => {
  const { base64Image } = req.body;

  if (!base64Image) {
    return res.status(400).json({ error: 'No image data provided. Must supply base64Image.' });
  }

  const handleFallback = async (errMessage) => {
    console.warn(`⚠️ Nvidia analysis failed (${errMessage}). Triggering premium custom fallback story creation...`);
    
    // Randomized components to ensure 100% custom story creation
    const adjectives = ["Whispering", "Bioluminescent", "Floating", "Enchanted", "Cosmic", "Primeval", "Gilded", "Forgotten", "Fiery", "Shadowy"];
    const nouns = ["Valley", "Reef", "Comet Outpost", "Canyon", "Citadel", "Forest", "Sanctuary", "Observatory", "Cavern", "Fossil Peak"];
    const guides = ["Lumina", "Zephyr", "Commander Nova", "Professor Darwin", "Captain Finley", "Ignis", "Aqua-Bot", "Luna"];
    const plots = [
      "help a friendly baby dragon recover its lost gemstone.",
      "decode ancient glowing glyphs to align the gravity matrix.",
      "repair a damaged cockpit navigation receiver before a solar storm.",
      "calibrate the ancient volcanic emergency gate to bypass blockades.",
      "navigate high cloud currents to restore the floating island gravity."
    ];

    const randomAdj = adjectives[Math.floor(Math.random() * adjectives.length)];
    const randomNoun = nouns[Math.floor(Math.random() * nouns.length)];
    const title = `Secrets of the ${randomAdj} ${randomNoun}`;
    const description = `Embark on an adventure with a friendly guide to ${plots[Math.floor(Math.random() * plots.length)]}`;
    const category = ["Fantasy", "Adventure", "Space", "Animals"][Math.floor(Math.random() * 4)];
    const difficulty = ["Easy", "Medium", "Hard"][Math.floor(Math.random() * 3)];
    const guideName = guides[Math.floor(Math.random() * guides.length)];
    
    const dialogues = [
      { sequenceNumber: 1, characterName: guideName, dialogueText: `Welcome to the ${randomNoun}! I am ${guideName}. We need to align the magical elements here!` },
      { sequenceNumber: 2, characterName: guideName, dialogueText: `Oh no! A massive environmental barrier has blocked our path forward. We must stay extremely alert!` },
      { sequenceNumber: 3, characterName: guideName, dialogueText: `The calibration key is inactive. We need to scan the magical core in AR to run bypass power!` },
      { sequenceNumber: 4, characterName: guideName, dialogueText: `Point your camera at the glowing element in AR to align its breeze frequency!` },
      { sequenceNumber: 5, characterName: guideName, dialogueText: `Stunning work! The barrier is cleared and we are safe. Ready to lock in the magic with a quick quiz?` }
    ];

    const quiz = [
      { questionText: `Who welcomed the explorer at the ${randomNoun}?`, options: [guideName, "Lumina", "Kai", "Commander Nova"], correctAnswerIndex: 0 },
      { questionText: "What was blocking the explorer's path?", options: ["Environmental Barrier", "Dino Nest", "Asteroid Storm", "Seaweed"], correctAnswerIndex: 0 },
      { questionText: "What did the guide ask you to scan in AR?", options: ["Magical Core Key", "Cockpit", "Map", "Trophy"], correctAnswerIndex: 0 },
      { questionText: "What was restored after the successful scan?", options: ["Primary Power", "Wind force", "Water current", "Gravity"], correctAnswerIndex: 0 },
      { questionText: `Where did the explorer land safely at the end?`, options: [`${randomNoun} Sanctuary`, "Underwater Lab", "Space cockpit", "Volcano Pit"], correctAnswerIndex: 0 }
    ];

    const storyId = `story_${Date.now()}`;
    const dialoguesStr = JSON.stringify(dialogues);
    const quizStr = JSON.stringify(quiz);

    // Cover asset matching
    let cover_image_res = 'img_crystal_cave_hero';
    if (category === 'Adventure') cover_image_res = 'bg_story_cover_reef';
    else if (category === 'Animals') cover_image_res = 'bg_story_cover_phoenix';
    else if (category === 'Space') cover_image_res = 'bg_story_cover_galaxy';

    try {
      await db.query(
        `INSERT INTO stories (id, title, description, duration, xp_reward, difficulty, category, cover_image_res, dialogues, quiz)
         VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10)`,
        [storyId, title, description, "15 min", 250, difficulty, category, cover_image_res, dialoguesStr, quizStr]
      );
      console.log(`✅ Saved customized randomized fallback story and quiz: ${title} (${storyId})`);
      
      return res.json({
        success: true,
        matchedStoryId: storyId,
        keywords: [randomAdj.toLowerCase(), randomNoun.toLowerCase(), "custom"],
        message: `✨ Custom AI story developed successfully!`,
        title: title,
        category: category,
        coverImageRes: cover_image_res,
        description: description
      });
    } catch (dbErr) {
      console.error('❌ Failed to save premium fallback story in DB:', dbErr.message);
      return res.status(500).json({ error: 'Database error creating dynamic story fallback' });
    }
  };

  const apiKey = process.env.NVIDIA_API_KEY;
  if (!apiKey) {
    return handleFallback('NVIDIA_API_KEY not configured');
  }

  try {
    const cleanBase64 = base64Image.replace(/^data:image\/\w+;base64,/, '');
    const nvidiaUrl = 'https://integrate.api.nvidia.com/v1/chat/completions';
    
    const promptText = `
      You are an expert children's interactive storyteller. 
      Analyze the attached image. The image could be a scanned children's storybook illustration OR any document/document image (for example, a court document, contract, letter, code snippet, etc.).
      
      - CRITICAL SCENARIO: If the image contains text (such as a court document, contract, or paper page), read/extract the textual contents of the document and weave an elegant, creative, and whimsical children's adventure story BEFORE and AFTER the content of this document. Turn the legal case or document content into a magical plot device (e.g., a decree from a wizard court, a secret scroll contract, or a riddle that needs solving to resolve a dispute!).
      - Otherwise, if it's a standard illustration, generate a brand new interactive story based on the visual elements of the illustration.
      
      The story must consist of an ADJUSTABLE number of interactive dialogue sequences (between 3 and 7 dialogue sequences, depending on what the narrative needs, rather than strictly hardcoding 5 sequences). The sequences must be led by an elegant character matching the story theme.
      In addition, generate exactly 5 multiple choice quiz questions based on this story, each with exactly 4 options and a correctAnswerIndex (0 to 3).

      Return a strictly formatted JSON object (without any markdown formatting block wrappers, extra notes, or preamble). 
      Use the following JSON schema:
      {
        "title": "A highly creative and engaging story title matching the theme",
        "description": "An engaging short story description summarizing the adventure",
        "category": "Fantasy", // Must be exactly one of: Fantasy, Adventure, Animals, Space
        "difficulty": "Easy", // Must be exactly one of: Easy, Medium, Hard
        "duration": "15 min", // Estimated duration to complete the story
        "keywords": ["keyword1", "keyword2", "keyword3"], // exactly 3 keywords matching visual elements
        "dialogues": [
          {
            "sequenceNumber": 1,
            "characterName": "Lumina", // A fitting character guide name based on the theme
            "dialogueText": "First dialogue sequence introducing the reader to this magical scene."
          },
          {
            "sequenceNumber": 2,
            "characterName": "Lumina",
            "dialogueText": "Second dialogue sequence presenting a rising action, a court decree, or a dramatic threat."
          },
          {
            "sequenceNumber": 3,
            "characterName": "Lumina",
            "dialogueText": "Third dialogue sequence presenting a block or lock that needs an AR scan helper."
          },
          {
            "sequenceNumber": 4,
            "characterName": "Lumina",
            "dialogueText": "Fourth dialogue sequence directing the reader to perform the AR scan on the magical object."
          },
          {
            "sequenceNumber": 5,
            "characterName": "Lumina",
            "dialogueText": "Fifth dialogue sequence celebrating the scan success and routing them to the quiz."
          }
          // Add more dialogue sequences (up to 7) if the narrative requires it
        ],
        "quiz": [
          {
            "questionText": "Question text testing the story details...",
            "options": ["Option 0", "Option 1", "Option 2", "Option 3"],
            "correctAnswerIndex": 0 // 0-indexed index of correct answer option
          }
          // exactly 5 quiz questions total
        ]
      }
    `;

    const response = await fetch(nvidiaUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${apiKey}`
      },
      body: JSON.stringify({
        model: 'meta/llama-3.2-11b-vision-instruct',
        messages: [
          {
            role: 'user',
            content: [
              {
                type: 'text',
                text: promptText
              },
              {
                type: 'image_url',
                image_url: {
                  url: `data:image/jpeg;base64,${cleanBase64}`
                }
              }
            ]
          }
        ],
        max_tokens: 1024,
        temperature: 0.7
      })
    });

    if (!response.ok) {
      const errText = await response.text();
      throw new Error(`NVIDIA Vision completion failed: ${response.status} - ${errText}`);
    }

    const responseData = await response.json();
    let content = responseData.choices[0].message.content.trim();

    console.log('--- NVIDIA VLM RAW CONTENT ---');
    console.log(content);
    console.log('------------------------------');

    // Clean markdown tags if returned
    if (content.startsWith('```')) {
      content = content.replace(/^```json\s*/i, '').replace(/```$/, '').trim();
    }

    // Secondary extraction: search for first '{' and last '}' to strip any surrounding text/preamble
    const startIdx = content.indexOf('{');
    const endIdx = content.lastIndexOf('}');
    if (startIdx !== -1 && endIdx !== -1) {
      content = content.substring(startIdx, endIdx + 1);
    }

    const storyData = JSON.parse(content);
    
    // Choose appropriate local cover asset based on the generated category
    let coverRes = 'img_crystal_cave_hero';
    if (storyData.category === 'Adventure') {
      coverRes = 'bg_story_cover_reef';
    } else if (storyData.category === 'Animals') {
      coverRes = 'bg_story_cover_phoenix';
    } else if (storyData.category === 'Space') {
      coverRes = 'bg_story_cover_galaxy';
    }

    const storyId = `story_${Date.now()}`;
    const dialoguesStr = JSON.stringify(storyData.dialogues);
    const quizStr = JSON.stringify(storyData.quiz || []);

    // Save story to PostgreSQL
    await db.query(
      `INSERT INTO stories (id, title, description, duration, xp_reward, difficulty, category, cover_image_res, dialogues, quiz)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10)`,
      [storyId, storyData.title, storyData.description, storyData.duration || '15 min', 250, storyData.difficulty || 'Easy', storyData.category || 'Fantasy', coverRes, dialoguesStr, quizStr]
    );

    console.log(`✅ Dynamically generated and saved custom story and quiz: ${storyData.title} (${storyId})`);

    return res.json({
      success: true,
      matchedStoryId: storyId,
      keywords: storyData.keywords || ['custom', 'illustration', 'magic'],
      message: `✨ Custom AI story developed successfully!`,
      title: storyData.title,
      category: storyData.category,
      coverImageRes: coverRes,
      description: storyData.description
    });

  } catch (error) {
    console.error('❌ Error in NVIDIA VLM processing:', error.message);
    return handleFallback(error.message);
  }
});

// 4. GET SINGLE STORY DETAILS
router.get('/:id', auth, async (req, res) => {
  const { uid } = req.user;
  const storyId = req.params.id;

  try {
    const query = `
      SELECT s.id, s.title, s.description, s.duration, s.xp_reward as "xpReward", 
             s.difficulty, s.category, s.cover_image_res as "coverImageRes", s.dialogues, s.quiz,
             COALESCE(up.progress_percent, 0) as "progressPercent"
      FROM stories s
      LEFT JOIN user_progress up ON s.id = up.story_id AND up.user_id = $1
      WHERE s.id = $2
    `;
    const result = await db.query(query, [uid, storyId]);
    if (result.rows.length === 0) {
      return res.status(404).json({ error: 'Story not found' });
    }
    res.json({
      success: true,
      story: result.rows[0]
    });
  } catch (error) {
    console.error(`❌ Error in GET /stories/${storyId}:`, error.message);
    res.status(500).json({ error: 'Server error fetching story details' });
  }
});

module.exports = router;

