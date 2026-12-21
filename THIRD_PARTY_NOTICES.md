# Third-party software notices

This notice records the resolved debug runtime graph. The included notices/dependencies.tsv identifies 51 distinct modules by Maven coordinates, version and POM license declaration. AndroidX, CameraX, Kotlin, kotlinx.coroutines and associated annotations and supporting modules declare Apache 2.0. CameraX camera-core 1.4.2 additionally declares a BSD license for libyuv. Retain all three notice texts alongside the APK.

- notices/Apache-2.0.txt is the complete [Apache license](https://www.apache.org/licenses/LICENSE-2.0.txt) supplied for dependencies.
- notices/embedded-notices.txt reproduces license entries found inside the resolved archives.
- notices/libyuv-LICENSE.txt reproduces the [upstream LibYuv copyright, BSD conditions and disclaimer](https://chromium.googlesource.com/libyuv/libyuv/+/refs/heads/main/LICENSE). No endorsement is implied.
- Use an installed Gradle 8.11.1; the binary wrapper is not included. SDK, build system distributions and build caches are not distributed.

These licenses continue to govern the dependencies. They are not relicensed as guide artwork. The Android SDK and separately installed tools have their own terms. This preliminary check does not certify the exact native dependency revision or all toolchain components. Recheck the actual release variant and upstream notices before publication.
