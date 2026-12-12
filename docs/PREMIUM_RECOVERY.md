# IRL premium recovery

## Recovery checkpoint

The restored directory had no Git history. Commit `01f78abebb0c9b753393f9901b40433f9116352b` captures the rejected Creator source before changes. The working session uses `.scratch/premium-recovery-git` as its Git directory. To recover in a separate directory, run `git clone artifacts/IRL-premium-checkpoints.bundle <new-directory>` from the IRL root. The bundle holds project source and documentation. Local secrets, signing keys and app data stay outside the checkpoint.

The release v1 APK and earlier test reports provide the available evidence of previous working behavior. The rejected Creator source had illustrated tour screens, a larger in-app mascot presentation, two UI sound resources, and a lens treatment with less access to underlying screen content. Earlier versions covered task and notification behavior and the report documents their test results. A source-to-source comparison with the earlier working release was unavailable. [Earlier test report](TEST_REPORT.md) · [Rejected Creator APK](../artifacts/IRL-2.0-Creator.apk)

## Changes under review

- The API 33+ dock samples screen content through a native Compose graphics layer and an Android runtime shader. Devices without the shader path get opaque surfaces. A spring moves the selection lens, and directional tab transitions respect system and IRL motion settings.
- Home keeps the robot in a fixed circular control beside Settings. Reactions can appear over Home and while a task or rank is visible. Onboarding starts with an optional name stored locally and updated through tutorial replay. Deleting IRL data clears it. The existing dialogue and recording import workflow remains available.
- Creator Settings previews seven bundled UI sounds and haptics. UI sound and voice have independent controls. Interaction playback respects Android ringer mode and system sound volume. The sound variants can be regenerated with `tools/audio/generate_ui_sounds.py`.
- Adaptive Awareness and Self-Improving Reminders are deferred. [Smart features guide](IRL_SMART_FEATURES_GUIDE.md)

The glass references informed the rendering technique and interaction design. The implementation uses Android and Compose APIs without adding an upstream runtime library. [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass) · [LiquidGlassAndroid](https://github.com/saratlse/LiquidGlassAndroid) · [GlassyUI](https://github.com/alexburlis/glassyui) · [Liquid Glass](https://github.com/bilalgursen/liquid-glass) · [React Bits](https://reactbits.dev/get-started/index)

The bundled UI effects were generated for IRL. The reference sites supplied sound direction. [Bencho](https://bencho.dev/sounds) · [TypeUI](https://www.typeui.sh/ui-sounds)

## Device verification

The test run used the existing API 34 AVD at 720 × 1560 with WHPX and an Intel Iris Xe host GPU. It ran in temporary read-only mode. The rejected and rebuilt Creator APKs installed consecutively with `adb install -r`; Android kept the original install time and the existing onboarding and appearance settings. No physical phone was used. [AVD log](../artifacts/verification/premium-recovery/api34-emulator.log)

- Actual screenshots show the Home robot beside Settings and refracted text under the dock. A recorded sweep visits all four tabs and returns to Home. The emulator still drops frames in rapid switching. In one unrecorded, reduced-motion sweep it reported 13 frames, 11 janky frames, 450 ms at the 95th percentile, and 22 ms GPU time at the 95th percentile. These figures do not establish physical-device performance. [Rejected Home](../artifacts/verification/premium-recovery/rejected-home.png) · [Midnight Home](../artifacts/verification/premium-recovery/home-midnight.png) · [Screen recording](../artifacts/verification/premium-recovery/dock-and-mascot.webm) · [Frame timings](../artifacts/verification/premium-recovery/api34-rapid-unrecorded.log)
- The emulator recorder captured distinct UI sound above the background during interaction. A muted run on the same emulator dropped from a peak of −33.2 dBFS to −76.3 dBFS. This verifies output on the test AVD and does not establish speaker loudness across devices. [Enabled recording](../artifacts/verification/premium-recovery/dock-and-mascot.webm) · [Muted recording](../artifacts/verification/premium-recovery/muted-reduced-motion.webm)
- The regression suite covers local-midnight tracking, usage exclusions, notification restoration, task expiry and dismissal, persistence, widget actions and Compose navigation. [Android instrumentation](../artifacts/verification/premium-recovery/instrumentation.log)

Pending acceptance includes smooth motion on a responsive device, a physical-device audio comfort check, and final mascot voice recordings and rights. The Creator APK uses the local debug signer, which installs on test devices and can upgrade this Creator installation. Public release signing is separate.

GPT-6 Luna High handled the separated audio and mascot implementation tasks. A configured critical reviewer independently checked navigation state, lifecycle and sound overlap. The lead integrated changes and ran device tests. Applied skills included IRL Android engineering, Android Emulator Lab, UI/UX Pro Max, Impeccable and Ponytail. The project uses its existing agentic engineering, routing and regression workflow. No paid API or external audio service was used.
