# HINATA AI (core build)

## Build on PC / Android Studio
1. Open the HinataAI folder and let Gradle sync.
2. Build > Build APK(s).
3. Output: app/build/outputs/apk/debug/app-debug.apk

## Build on Termux
pkg install openjdk-17 gradle
# Install Android SDK command-line tools, then:
sdkmanager "platforms;android-34" "build-tools;34.0.0"
export ANDROID_HOME=$HOME/android-sdk
cd HinataAI && gradle assembleDebug
APK: app/build/outputs/apk/debug/app-debug.apk

## First run
Add your Gemini API key in the app's settings. ElevenLabs is optional and falls back to the built-in voice. Grant microphone permission when asked.

## Not yet included
Foreground service, full settings screen, accessibility service, camera flow,
media control, messaging, coding mode.
