# Pose Camera 1.1

An Android project for composing photos with an adjustable line drawing over a live preview. Android 10 or newer. No ads, accounts, shot caps, analytics or network permission.

## Try it

Open the app and grant Camera access. Denying access leaves the pose library available. Tap the center prompt to retry or open Settings. Use Poses to pick a guide. Categories scroll horizontally. New shows all 200 additions. Men first and Open are discovery collections. Anyone can use any pose. Next cycles through the last collection.

Drag or pinch the outline. Adjust changes opacity and size or resets the position. Flip reflects only the guide. Guide hides it. Grid is separate. Tap Tips for subject direction and an angle or framing suggestion. Keep movements comfortable. Use stable seats and safe locations away from traffic, edges and active tracks.

Tap the preview to request metering where supported. Swap, Lens and Flash depend on CameraX capabilities. Timer cycles between off, three seconds and ten seconds. Tap the shutter to start or Stop to cancel. Photo reopens the latest saved image from Pictures/Pose Camera.

## Privacy and capture

The preview and CameraX ImageCapture share a viewport. The guide, grid and timer are drawn by Android Views. The camera saves JPEGs directly through MediaStore. The app keeps a selected pose index, permission-prompt state and latest photo URI locally. It does not scan a gallery or upload files. Android or another installed app may independently sync a shared Pictures folder. The front camera requests mirrored EXIF metadata. Different viewers may render that metadata differently.

## Build

Use JDK 17 or 21, Gradle 8.11.1, Android SDK 35 and Android Build Tools 35.0.0. Point ANDROID_HOME to the SDK. Leave BUILD_MIRROR unset for Google Maven and Maven Central. The first build downloads dependencies. If using an installed Gradle, run `gradle testDebugUnitTest assembleDebug`. The APK goes under build/outputs/apk/debug.

The test build uses package dev.pose.sarthak and version code 2. Debug keys are deliberately absent from source. A new checkout normally uses a different debug certificate. Confirm signer continuity before attempting an update. Do not distribute the debug APK as a production release.

## Catalog and review

The 110 original entries remain at indexes 0 through 109. Studio.kt adds 30 street, 26 architecture, 26 seated, 24 close-up, 22 editorial, 20 travel, 18 sport, 16 window, 10 action and eight duo guides. There are 140 men-first and 60 open additions. MainActivity renders the picker, permission handling, controls and photo viewer. Guide.kt renders both thumbnails and the independent overlay. Catalog.kt contains joint math, search filters and the original collection.

See docs/PROVENANCE.md and THIRD_PARTY_NOTICES.md. Dependency notices apply only to dependencies. No license grant is specified for the original app or pose guides.

The next feature under consideration is an optional on-device reference selected with Android Photo Picker. It is outside this build. Preserve clean capture and avoid broad storage permissions.
