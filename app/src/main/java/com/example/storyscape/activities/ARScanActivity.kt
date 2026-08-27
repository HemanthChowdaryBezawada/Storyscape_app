package com.example.storyscape.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.storyscape.R
import com.example.storyscape.databinding.ActivityArScanBinding
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import com.example.storyscape.network.ApiClient
import com.example.storyscape.network.AnalyzeImageRequest
import com.example.storyscape.network.AnalyzeImageResponse
import java.io.File
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ARScanActivity : AppCompatActivity() {


    private lateinit var binding: ActivityArScanBinding
    private var isSoundEnabled = true
    private var isModelUnlocked = false
    
    // Core parameters for narrative customization
    private var storyId = "crystal_cave"
    private var isLaunchedFromStory = false
    private var imageCapture: ImageCapture? = null
    
    // Asynchronous executors & background engines
    private lateinit var cameraExecutor: ExecutorService
    private var textToSpeech: TextToSpeech? = null

    companion object {
        private const val CAMERA_PERMISSION_REQUEST_CODE = 1001
        private const val GALLERY_PICK_REQUEST_CODE = 2003
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityArScanBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Read active Story ID from calling activity to customize model/dialogue
        isLaunchedFromStory = intent.hasExtra("STORY_ID")
        storyId = intent.getStringExtra("STORY_ID") ?: "crystal_cave"


        // Initialize background camera analysis thread pool
        cameraExecutor = Executors.newSingleThreadExecutor()

        // Setup native TTS Engine with custom magical tone parameters
        initializeTTS()

        // Make the view layout fullscreen/immersive
        enterImmersiveMode()

        // Apply Window Insets programmatically to prevent cutoffs
        setupWindowInsets()

        // Initialize WebView bridge running HTML5 WebGL crystal
        setupWebView()

        // Set up Interaction Listeners & buttons
        setupListeners()

        // Check camera permission and start CameraX
        checkCameraPermission()
    }

    private fun initializeTTS() {
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = textToSpeech?.setLanguage(Locale.US)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Toast.makeText(this, "TTS English language not supported.", Toast.LENGTH_SHORT).show()
                } else {
                    // Slightly pitch up for friendly bioluminescent guide "Lumina"
                    textToSpeech?.setPitch(1.18f)
                    textToSpeech?.setSpeechRate(0.92f)
                }
            }
        }
    }

    private fun enterImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
        }
    }

    private fun setupWindowInsets() {
        // Adjust guidance text position based on top status bar inset
        ViewCompat.setOnApplyWindowInsetsListener(binding.tvArGuidance) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val params = view.layoutParams as android.widget.FrameLayout.LayoutParams
            params.topMargin = systemBars.top + (72 * resources.displayMetrics.density).toInt()
            view.layoutParams = params
            insets
        }

        // Adjust bottom bar padding based on navigation bar inset
        ViewCompat.setOnApplyWindowInsetsListener(binding.rlBottomBar) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                systemBars.bottom + (28 * resources.displayMetrics.density).toInt()
            )
            insets
        }
    }

    private fun setupWebView() {
        binding.arWebView.apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            setBackgroundColor(Color.TRANSPARENT)
            
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                }
            }
            
            addJavascriptInterface(AndroidARInterface(), "AndroidInterface")
            loadUrl("file:///android_asset/ar_view.html")
        }
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_REQUEST_CODE
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera()
            } else {
                Toast.makeText(
                    this,
                    "Camera permission is required for the AR scan feature.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }
    }

    @OptIn(ExperimentalGetImage::class)
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

                // Camera Preview UseCase
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
                }

                // Camera ImageCapture UseCase for capturing illustrations
                imageCapture = androidx.camera.core.ImageCapture.Builder()
                    .setCaptureMode(androidx.camera.core.ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                // Camera Real-time Analysis UseCase for silent QR barcode tracking fallback
                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor, MarkerAnalyzer { scannedMarker ->
                            // Only trigger barcode scan when we are in dynamic story scanner exploration
                            if (!isModelUnlocked && isLaunchedFromStory) {
                                handleMarkerDetected(scannedMarker)
                            }
                        })
                    }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture, imageAnalyzer)

            } catch (exc: Exception) {
                exc.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun setupListeners() {
        // Tap to interact button is hidden until scanned and unlocked
        binding.btnTapInteract.visibility = View.GONE

        // Exit button finished activity returning safely
        binding.btnArExit.setOnClickListener {
            finish()
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // Gallery select click handler
        binding.btnArGallery.setOnClickListener {
            binding.root.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            val intent = Intent(Intent.ACTION_PICK).apply {
                type = "image/*"
            }
            startActivityForResult(intent, GALLERY_PICK_REQUEST_CODE)
        }

        // Central scan button (manual fallback mode / emulator tracking simulator)
        binding.btnArScanAction.setOnClickListener {
            binding.root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            
            // Trigger Javascript scan radar line in WebGL overlay
            binding.arWebView.loadUrl("javascript:window.startScan()")
            
            // Update guidance state
            binding.tvArGuidance.text = "Capturing illustration..."
            
            // Synthesize scanning sci-fi pulse sound effect
            playSynthesizedTone(doubleArrayOf(150.0), 500, true)

            // Capture photo using CameraX ImageCapture
            val capture = imageCapture
            if (capture != null) {
                val outputFile = File.createTempFile("storyscape_scan_", ".jpg", cacheDir)
                val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

                capture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(this),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            val bitmap = android.graphics.BitmapFactory.decodeFile(outputFile.absolutePath)
                            if (bitmap != null) {
                                val base64 = bitmapToBase64(bitmap)
                                uploadAndAnalyzeImage(base64)
                            } else {
                                triggerFallbackMatch()
                            }
                            outputFile.deleteOnExit()
                        }

                        override fun onError(exception: ImageCaptureException) {
                            exception.printStackTrace()
                            outputFile.delete()
                            triggerFallbackMatch()
                        }
                    }
                )
            } else {
                triggerFallbackMatch()
            }
        }

        // Action button interaction (Tap to interact OR Continue Journey)
        binding.btnTapInteract.setOnClickListener {
            binding.root.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            
            val buttonText = binding.btnTapInteract.text.toString()
            if (buttonText.contains("Continue")) {
                // NAVIGATION SEQUENCE BRIDGE:
                // Complete AR Scan sequence and signal results to return to caller
                val returnIntent = Intent().apply {
                    putExtra("SCAN_COMPLETED", true)
                    putExtra("SCANNED_STORY_ID", storyId)
                }
                setResult(RESULT_OK, returnIntent)
                finish()
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            } else {
                // Trigger WebGL burst particle surge
                binding.arWebView.loadUrl("javascript:window.triggerBurst()")
                
                // Play programmatic magical chime sparkle sweep
                playMagicalSparkleSweep()
                
                // Speak interactive dialogue
                val interactiveDialogue = when (storyId) {
                    "dino_valley" -> "Prehistoric magic flows! The volcano core is charged."
                    "cosmic_reef" -> "The bioluminescence glows brilliantly across the alien ocean!"
                    "lost_phoenix" -> "The phoenix fiery fire crest is shining intensely!"
                    "galaxy_quest" -> "The cockpit console signals stellar alignment!"
                    else -> "Lumina is excited to guide you! The cavern spell is fully active."
                }
                speakNarrationText(interactiveDialogue)
                
                // Change CTA to flow continuation button
                binding.btnTapInteract.text = "➡️  Continue Story"
                binding.btnTapInteract.setBackgroundResource(R.drawable.bg_button_gradient)
            }
        }

        // Click placeholder to trigger manual scanning too
        binding.llArCharacter.setOnClickListener {
            if (binding.btnArScanAction.visibility == View.VISIBLE && binding.btnArScanAction.isEnabled) {
                binding.btnArScanAction.performClick()
            }
        }
    }

    private fun handleMarkerDetected(detectedMarker: String) {
        runOnUiThread {
            if (isModelUnlocked) return@runOnUiThread
            isModelUnlocked = true

            // Trigger structural success haptics
            binding.root.performHapticFeedback(HapticFeedbackConstants.CONFIRM)

            // Hide scan frames and visual indicators
            binding.flScanFrame.visibility = View.GONE
            binding.btnArScanAction.visibility = View.GONE

            // Inject 3D Model parameter call to WebGL page (no keywords for barcode scans)
            binding.arWebView.loadUrl("javascript:window.showModel('$detectedMarker', [])")

            // Update guidance pill text
            val activeGuidance = when (detectedMarker) {
                "dino_valley" -> "Prehistoric Core Active!"
                "cosmic_reef" -> "Aqua Bioluminescent Core Active!"
                else -> "Magic Crystal of Lumara Active!"
            }
            binding.tvArGuidance.text = activeGuidance

            // Play synthesized magical arpeggio chord chime programmatically!
            playMagicalChord()

            // Trigger TTS Guide Narration
            speakGuideNarration(detectedMarker)

            // Show touch interaction buttons
            binding.btnTapInteract.visibility = View.VISIBLE
        }
    }

    private fun speakGuideNarration(markerType: String) {
        val narrationText = when (markerType) {
            "dino_valley" -> "Amazing! You have discovered the ancient Volcano Ember Core of Dino Valley! Tap the core to awaken the prehistoric powers."
            "cosmic_reef" -> "Magnificent! You have unlocked the Bioluminescent Aqua Shell of the Cosmic Reef! Tap the shell to release the oceanic light."
            else -> "Welcome to the Heart of the Crystal Cave! I am Lumina. Touch the glowing Crystal of Lumara to release its magic."
        }
        speakNarrationText(narrationText)
    }

    private fun speakNarrationText(text: String) {
        if (isSoundEnabled) {
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "NarrationSpeechId")
        }
    }

    // ==========================================
    // PROGRAMMATIC AUDIO SYNTHESIZER ENGINE
    // ==========================================

    private fun playMagicalChord() {
        // Synthesizes a beautiful C-Major arpeggio (C4, E4, G4, C5, E5, G5) programmatically
        playSynthesizedTone(doubleArrayOf(261.63, 329.63, 392.00, 523.25, 659.25, 783.99), 1200, false)
    }

    private fun playMagicalSparkleSweep() {
        // Synthesizes high frequency upward sweep for the sparkle chime effect
        playSynthesizedTone(doubleArrayOf(750.0, 950.0, 1150.0, 1350.0), 900, true)
    }

    private fun playSynthesizedTone(frequencies: DoubleArray, durationMs: Int, sweep: Boolean) {
        if (!isSoundEnabled) return
        
        Thread {
            try {
                val sampleRate = 44100
                val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                val generatedSnd = ShortArray(numSamples)
                
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    
                    // Smooth exponential chime amplitude decay envelope
                    val envelope = Math.exp(-4.5 * t)
                    
                    var sum = 0.0
                    for (f in frequencies) {
                        var freq = f
                        if (sweep) {
                            // Upward pitch sweeping algorithm
                            freq = f + (1600.0 * (t / (durationMs / 1000.0)))
                        }
                        sum += Math.sin(2.0 * Math.PI * freq * t)
                    }
                    val sample = (sum / frequencies.size) * envelope
                    
                    // Write to 16-bit PCM (signed short scale)
                    generatedSnd[i] = (sample * 32767.0).toInt().toShort()
                }

                val audioTrack = AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    generatedSnd.size * 2,
                    AudioTrack.MODE_STATIC
                )
                audioTrack.write(generatedSnd, 0, generatedSnd.size)
                audioTrack.play()
                
                // Cleanup native audio player thread assets safely
                Handler(Looper.getMainLooper()).postDelayed({
                    try {
                        audioTrack.stop()
                        audioTrack.release()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, durationMs.toLong() + 100L)
                
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.start()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }

    override fun onPause() {
        super.onPause()
        textToSpeech?.stop()
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
    }

    // ==========================================
    // JAVASCRIPT TO KOTLIN INTERFACE BRIDGE
    // ==========================================
    inner class AndroidARInterface {
        @JavascriptInterface
        fun onInteractionTriggered(action: String) {
            runOnUiThread {
                if (action == "crystal_sparkle_burst") {
                    Toast.makeText(
                        this@ARScanActivity,
                        "✨ Magical Sparkles Dispersed!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // ==========================================
    // CAMERAX IMAGE ANALYSIS PIPELINE MARKER SCANNER
    // ==========================================
    private class MarkerAnalyzer(private val onMarkerDetected: (String) -> Unit) : ImageAnalysis.Analyzer {
        private val scanner: BarcodeScanner = BarcodeScanning.getClient()

        @OptIn(ExperimentalGetImage::class)
        override fun analyze(imageProxy: ImageProxy) {
            val mediaImage = imageProxy.image
            if (mediaImage != null) {
                // Wrap CameraX frame buffer to ML Kit raw input structure
                val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                
                scanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        for (barcode in barcodes) {
                            val rawValue = barcode.rawValue
                            // Check for custom application prefix e.g. "storyscape:dino_valley"
                            if (rawValue != null && rawValue.startsWith("storyscape:")) {
                                val content = rawValue.substringAfter("storyscape:")
                                onMarkerDetected(content)
                                break
                            }
                        }
                    }
                    .addOnFailureListener {
                        it.printStackTrace()
                    }
                    .addOnCompleteListener {
                        // CRITICAL: Close CameraX ImageProxy to allow frame buffers to process
                        imageProxy.close()
                    }
            } else {
                imageProxy.close()
            }
        }
    }

    private fun bitmapToBase64(bitmap: android.graphics.Bitmap): String {
        val byteArrayOutputStream = java.io.ByteArrayOutputStream()
        val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, 640, 480, true)
        scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return android.util.Base64.encodeToString(byteArray, android.util.Base64.NO_WRAP)
    }

    private fun uploadAndAnalyzeImage(base64: String) {
        val handler = Handler(Looper.getMainLooper())
        runOnUiThread {
            binding.llAiLoading.visibility = View.VISIBLE
            binding.tvAiStatus.text = "📷 Capturing scene illustration..."
        }

        val r1 = Runnable { binding.tvAiStatus.text = "🔍 Scanning visual layout and patterns..." }
        val r2 = Runnable { binding.tvAiStatus.text = "🧠 Analyzing details via NVIDIA NIM..." }
        val r3 = Runnable { binding.tvAiStatus.text = "✍️ Developing dynamic interactive story..." }
        val r4 = Runnable { binding.tvAiStatus.text = "🔮 Weaving custom AR world elements..." }

        handler.postDelayed(r1, 1200)
        handler.postDelayed(r2, 2400)
        handler.postDelayed(r3, 3600)
        handler.postDelayed(r4, 4800)

        ApiClient.apiService.analyzeStoryPage(AnalyzeImageRequest(base64)).enqueue(
            object : retrofit2.Callback<AnalyzeImageResponse> {
                override fun onResponse(
                    call: retrofit2.Call<AnalyzeImageResponse>,
                    response: retrofit2.Response<AnalyzeImageResponse>
                ) {
                    handler.removeCallbacks(r1)
                    handler.removeCallbacks(r2)
                    handler.removeCallbacks(r3)
                    handler.removeCallbacks(r4)

                    val body = response.body()
                    if (response.isSuccessful && body != null && body.success) {
                        if (isLaunchedFromStory) {
                            handleMarkerDetected(body.matchedStoryId)
                        } else {
                            showStoryPreview(body.matchedStoryId, body.keywords, body.title, body.category, body.coverImageRes)
                        }
                    } else {
                        triggerFallbackMatch()
                    }
                }

                override fun onFailure(call: retrofit2.Call<AnalyzeImageResponse>, t: Throwable) {
                    t.printStackTrace()
                    handler.removeCallbacks(r1)
                    handler.removeCallbacks(r2)
                    handler.removeCallbacks(r3)
                    handler.removeCallbacks(r4)
                    triggerFallbackMatch()
                }
            }
        )
    }

    private fun triggerFallbackMatch() {
        runOnUiThread {
            // If launched from a preset story, keep that story; otherwise use crystal_cave as neutral fallback
            val fallbackId = if (isLaunchedFromStory) storyId else "crystal_cave"
            val fallbackKeywords = when (fallbackId) {
                "dino_valley"  -> listOf("dinosaurs", "volcano", "jungle")
                "cosmic_reef"  -> listOf("ocean", "coral reef", "bioluminescence")
                "lost_phoenix" -> listOf("fire bird", "fiery peak", "legendary")
                "galaxy_quest" -> listOf("spaceship", "starfighter", "asteroid")
                else           -> listOf("crystals", "cavern", "runes")
            }

            Handler(Looper.getMainLooper()).postDelayed({
                binding.llAiLoading.visibility = View.GONE
                if (isLaunchedFromStory) {
                    handleMarkerDetected(fallbackId)
                } else {
                    showStoryPreview(fallbackId, fallbackKeywords)
                }
            }, 1200)
        }
    }

    private fun showStoryPreview(
        storyId: String, 
        keywords: List<String>,
        aiTitle: String? = null,
        aiCategory: String? = null,
        aiCoverResName: String? = null
    ) {
        runOnUiThread {
            binding.llAiLoading.visibility = View.GONE
            binding.flStoryPreview.visibility = View.VISIBLE

            val title = aiTitle ?: when (storyId) {
                "dino_valley" -> "Dino Valley Run"
                "cosmic_reef" -> "Cosmic Reef Exploration"
                "lost_phoenix" -> "The Lost Phoenix"
                "galaxy_quest" -> "Galaxy Quest Run"
                else -> "The Crystal Cave"
            }

            val category = aiCategory ?: when (storyId) {
                "dino_valley" -> "Adventure • Jurassic"
                "cosmic_reef" -> "Exploration • Aquatic"
                "lost_phoenix" -> "Fantasy • Mythical"
                "galaxy_quest" -> "Sci-Fi • Space Travel"
                else -> "Magic • Mystery"
            }

            val coverRes = if (!aiCoverResName.isNullOrEmpty()) {
                val res = resources.getIdentifier(aiCoverResName, "drawable", packageName)
                if (res != 0) res else R.drawable.img_crystal_cave_hero
            } else {
                when (storyId) {
                    "dino_valley" -> R.drawable.bg_story_cover_dino
                    "cosmic_reef" -> R.drawable.bg_story_cover_reef
                    "lost_phoenix" -> R.drawable.bg_story_cover_phoenix
                    "galaxy_quest" -> R.drawable.bg_story_cover_galaxy
                    else -> R.drawable.img_crystal_cave_hero
                }
            }

            binding.tvPreviewTitle.text = title
            binding.tvPreviewCategory.text = category
            binding.ivPreviewCover.setImageResource(coverRes)
            binding.tvPreviewKeywords.text = "AI Keywords: " + keywords.joinToString(" • ")

            // Resolve AR scene type from keywords/category for this scan result
            val resolvedScene = resolveArSceneFromScan(storyId, keywords, aiCategory)
            val keywordsJson  = keywordsToJsonArray(keywords)

            // Show the AR compound in the scan-screen WebView
            binding.arWebView.loadUrl("javascript:window.showModel('$resolvedScene', $keywordsJson)")
            isModelUnlocked = true
            binding.flScanFrame.visibility = View.GONE
            binding.btnArScanAction.visibility = View.GONE
            binding.btnTapInteract.visibility = View.VISIBLE

            binding.btnPreviewEnter.setOnClickListener {
                binding.flStoryPreview.visibility = View.GONE
                val intent = Intent(this@ARScanActivity, InteractiveStoryActivity::class.java).apply {
                    putExtra("STORY_ID", storyId)
                    // Pass the resolved AR scene so InteractiveStoryActivity shows the right GLB
                    putExtra(InteractiveStoryActivity.EXTRA_AR_SCENE_TYPE, resolvedScene)
                    putStringArrayListExtra(InteractiveStoryActivity.EXTRA_AR_KEYWORDS, ArrayList(keywords))
                }
                startActivity(intent)
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                finish()
            }
        }
    }

    /**
     * Resolves which AR scene compound to display based on matched storyId, AI keywords, and category.
     * Priority: explicit preset storyId → category → keyword matching → crystal_cave default.
     */
    private fun resolveArSceneFromScan(
        storyId: String,
        keywords: List<String>,
        category: String?
    ): String {
        // Preset story IDs always have a fixed scene
        when (storyId) {
            "dino_valley"  -> return "dino"
            "cosmic_reef"  -> return "reef"
            "lost_phoenix" -> return "phoenix"
            "galaxy_quest" -> return "space"
            "crystal_cave" -> return "crystal_cave"
        }
        // For AI-generated stories, use category first
        when (category) {
            "Adventure" -> return "dino"
            "Space"     -> return "space"
            "Animals"   -> return "animal"
        }
        // Keyword-based fallback
        val kw = keywords.joinToString(" ").lowercase()
        return when {
            kw.contains(Regex("dinosaur|dino|prehistoric|volcano|jurassic")) -> "dino"
            kw.contains(Regex("space|rocket|planet|galaxy|astronaut|star"))  -> "space"
            kw.contains(Regex("ocean|reef|coral|underwater|fish|aquatic"))   -> "reef"
            kw.contains(Regex("phoenix|fire|flame|bird|feather|eagle"))       -> "phoenix"
            kw.contains(Regex("animal|deer|dog|cat|bear|lion|wolf|fox"))      -> "animal"
            kw.contains(Regex("building|city|house|town|architecture"))       -> "building"
            kw.contains(Regex("forest|tree|jungle|nature|woods|man|woman|person|human|child|boy|girl")) -> "forest_human"
            else -> "crystal_cave"
        }
    }

    /**
     * Converts a list of keyword strings to a JSON array string safe for JS injection.
     * e.g. ["man", "forest", "tree"] → '["man","forest","tree"]'
     */
    private fun keywordsToJsonArray(keywords: List<String>): String {
        val escaped = keywords.map { it.replace("\\", "\\\\").replace("\"", "\\\"") }
        return "[" + escaped.joinToString(",") { "\"$it\"" } + "]"
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == GALLERY_PICK_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            val imageUri = data.data
            if (imageUri != null) {
                try {
                    val inputStream = contentResolver.openInputStream(imageUri)
                    val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                    inputStream?.close()
                    if (bitmap != null) {
                        val base64 = bitmapToBase64(bitmap)
                        uploadAndAnalyzeImage(base64)
                    } else {
                        Toast.makeText(this, "Failed to decode image from gallery", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(this, "Error loading gallery image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
