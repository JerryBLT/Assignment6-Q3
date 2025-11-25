package com.example.soundmeter

import android.Manifest
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.soundmeter.ui.theme.SoundMeterTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.*


// did research on the "safe" db levels https://hearinghealthfoundation.org/keeplistening/decibels
// also did research how to convert amplitude to db
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SoundMeterTheme {
                SoundMeterScreen()
            }
        }
    }
}

@Composable
fun SoundMeterScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Check if RECORD_AUDIO permission is granted initially
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    // Permission launcher for asking RECORD_AUDIO permission
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
    }

    // Ask for permission once UI loads if not already granted
    LaunchedEffect(Unit) {
        if (!hasAudioPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    var isRecording by remember { mutableStateOf(false) } // Tracks recording state
    var dbValue by remember { mutableFloatStateOf(0f) } // Current dB value to display
    var debugText by remember { mutableStateOf("") } // Debug info shown in UI

    val threshold = 85f // Threshold for "too loud" warning

    // Function to start audio recording and calculate dB values
    fun startRecording() {
        scope.launch(Dispatchers.Default) {

            val sampleRate = 44100 // Standard audio sampling rate
            // Get minimum buffer size for AudioRecord
            val bufferSize = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )

            // Create AudioRecord instance to capture audio from microphone
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )

            val buffer = ShortArray(bufferSize) // Buffer to hold audio data
            var lastAmplitude = 0.0 // For smoothing amplitude readings

            recorder.startRecording() // Start capturing audio input

            // Loop to read audio data while recording is active
            while (isActive && isRecording) {
                val read = recorder.read(buffer, 0, buffer.size) // Read PCM samples

                if (read > 0) {
                    // Calculate RMS of normalized audio samples [-1,1]
                    var sumSquares = 0.0
                    for (i in 0 until read) {
                        val normalized = buffer[i] / Short.MAX_VALUE.toDouble()
                        sumSquares += normalized * normalized
                    }

                    val rms = sqrt(sumSquares / read)

                    // Low-pass filter to smooth amplitude changes
                    val alpha = 0.15
                    val smooth = alpha * rms + (1 - alpha) * lastAmplitude
                    lastAmplitude = smooth

                    // Convert amplitude to decibels using sound pressure reference
                    val ref = 0.00002
                    var db = 20 * log10(smooth / ref)

                    // Clamp dB values to a reasonable range
                    db = db.coerceIn(0.0, 120.0)

                    dbValue = db.toFloat() // Update state to refresh UI

                    // Update debug text with RMS and dB details
                    debugText = "RMS=${"%.5f".format(smooth)} dB=${"%.1f".format(db)}"
                }
            }

            // Stop and release the AudioRecord when done
            recorder.stop()
            recorder.release()
        }
    }

    // --- UI---

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Blue)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        // Title text
        Text("Sound Meter", color = Color.Black, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        // Display current dB value
        Text("${dbValue.toInt()} dB", color = Color.White, fontSize = 24.sp)
        Spacer(Modifier.height(16.dp))

        // Volume meter bar with color changes based on dB value
        Box(
            Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(Color.Black),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    // Width proportional to dB value relative to max 120 dB
                    .fillMaxWidth((dbValue / 120f).coerceIn(0f, 1f))
                    .background(
                        when {
                            dbValue < 50f -> Color(0xFF4CAF50) // Green for safe
                            dbValue < threshold -> Color(0xFFFFC107) // Amber warning
                            else -> Color(0xFFF44336) // Red danger
                        }
                    )
            )
        }

        Spacer(Modifier.height(16.dp))

        // Warning text when volume exceeds threshold
        if (dbValue > threshold) {
            Text(
                "TOO LOUD!! You may want to decrease the volume",
                color = Color.Red,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(24.dp))

        // Start/Stop button with permission check
        Button(
            onClick = {
                if (!hasAudioPermission) {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }

                if (isRecording) {
                    isRecording = false
                } else {
                    isRecording = true
                    startRecording()
                }
            }
        ) {
            Text(if (isRecording) "Stop" else "Start")
        }

        // Show debug info at bottom of UI
        Spacer(Modifier.height(16.dp))
        Text("Debug: $debugText", color = Color.White, fontSize = 12.sp)
    }
}
