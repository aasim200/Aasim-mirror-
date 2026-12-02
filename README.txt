AASIM MIRROR - BOTH MODE STARTER PROJECT

Includes:
- Live Android screen capture using MediaProjection permission.
- Phone-local Wi-Fi HTTP server; TV browsers load /screen.
- Up to five TVs are the intended target on the same Wi-Fi LAN.
- Photo slideshow and text/blank modes controlled from the phone.
- Local-only operation after installation; internet is not required for LAN use.

IMPORTANT ENGINEERING NOTES / LIMITATIONS:
- This is a starter source project, not a certified or production-tested APK.
- This implementation sends JPEG screen frames using periodic HTTP polling. It is genuine screen-content mirroring, but not Chromecast/Miracast quality: expect reduced frame rate, latency and higher phone/network load, especially with five TVs.
- Android may restrict screen capture depending on OS version/device policy. User must approve the system MediaProjection prompt.
- Phone must remain on the same Wi-Fi, app/server must stay alive, and battery optimization may need to be disabled for testing.
- TV browser must support modern JavaScript and local HTTP. Router must not isolate wireless clients.
- For smooth 30/60fps video mirroring, replace JPEG polling with WebRTC and implement per-TV peer negotiation; this starter is not that.
- Connected TV count is not implemented yet; five is the design target, not enforced.
- Test on the exact phone and TV models before business deployment.

BUILD:
1. Install Android Studio and Android SDK Platform 35.
2. Open this project folder in Android Studio and allow Gradle sync.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Install debug APK on the phone.
5. Connect phone and TVs to the same Wi-Fi.
6. Open the phone app, note http://PHONE_IP:8765/screen, open that URL in each TV browser.
7. Tap Start live mirror and approve Android's capture prompt.

PRIVACY:
Screen mirroring may expose notifications, passwords or personal content. Only mirror when appropriate; stop sharing when finished.


ONLINE APK BUILD (NO ANDROID STUDIO NEEDED ON YOUR DEVICE):
1. Create/sign in to a GitHub account at https://github.com.
2. Create a NEW repository, for example: aasimmirror.
3. Upload all files and folders from this project ZIP into the repository root
   (including the hidden .github folder). The easiest route is GitHub website:
   Add file > Upload files, then drag the extracted project contents.
4. Open the repository's Actions tab.
5. Select "Build AASIM MIRROR APK" and press "Run workflow"
   (or wait for the build to start after pushing to main/master).
6. When the run finishes with a green check, open that run and download
   "AASIM-MIRROR-debug-apk" under Artifacts.
7. Extract the downloaded artifact ZIP. It contains app-debug.apk.

This produces a DEBUG APK for testing, not a Play Store release-signed APK.
The GitHub build requires internet access. Once installed, the app's intended
phone-to-TV LAN features work locally on the same Wi-Fi, subject to the
limitations above.
