# Assignment6-Q3
This project implements a real-time Sound Meter using the phone’s microphone sensor through the Android AudioRecord API. The app measures ambient sound level, converts amplitude into decibels (dB), and displays a visual sound meter with a threshold alert.

## Features

**Microphone-Based Sound Capture**
- Uses AudioRecord to obtain raw PCM audio samples
- Uses VOICE_RECOGNITION audio source for cleaner input

**Real-Time dB Conversion**
- Computes RMS amplitude
- Applies smoothing to avoid jumpy readings
- Converts amplitude to dB using: <br> <img width="317" height="95" alt="Screenshot 2025-11-24 at 11 23 04 PM" src="https://github.com/user-attachments/assets/909e4d36-4322-40b8-b500-c029f87bb573" />
 </br>

**Visual Sound Meter**
- Dynamic bar that grows with loudness
- Colors indicate intensity (green → yellow → red)
- Displays numeric decibel value

**Loudness Alert**
- Alerts user when noise exceeds 85 dB
- Fully compliant with assignment requirements

**Runtime Permission Handling**
- Requests and verifies microphone permission using Jetpack Compose

## How It Works
- App requests microphone permission
- AudioRecord captures raw 16-bit PCM frames
- RMS amplitude is computed and smoothed
- Amplitude is converted into realistic decibel values
- UI updates reactively using Compose state
- Decibel meter bar and alert respond in real time

## Get Started
- Clone git repository
- Kotlin
- Jetpack Compose
- AudioRecord
- Coroutines
- Material 3 UI

