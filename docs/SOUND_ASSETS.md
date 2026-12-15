# IRL 2.0 Audio & Haptics Asset Provenance

Exported directly from React Bits Sound Lab (`https://www.reactbits.dev/tools/sound-lab`) at default preset tuning (`48 kHz`, `16-bit`, `Stereo`, `WAV`, un-normalized).

Default runtime SFX playback gain: `20%` (`0.2f`).

## Exported Sound Manifest

| Event | Preset | Resource File | Size (B) | Duration | Format | SHA-256 | Status |
|---|---|---|---|---|---|---|---|
| `button` | `Felt` | `app/src/main/res/raw/irl_felt.wav` | 47,388 | 246.6 ms | 48 kHz 16-bit Stereo WAV | `4d70848631403a23dfd6261dd674ec43b62812b869fface6e69853ab9d039947` | Exported & bundled |
| `dock` | `Popover` | `app/src/main/res/raw/irl_popover.wav` | 43,512 | 226.4 ms | 48 kHz 16-bit Stereo WAV | `74ef308385bc8f94862295d633dfd220648be54d5371485d05b0c8ae170ebd18` | Exported & bundled |
| `toggle_on` | `Clasp` | `app/src/main/res/raw/irl_clasp.wav` | 55,448 | 288.6 ms | 48 kHz 16-bit Stereo WAV | `b67ff26b61d55dc316ada8b3e9e628c5319006ffab618850196fb5a9c326f0cb` | Exported & bundled |
| `toggle_off` | `Unclasp` | `app/src/main/res/raw/irl_unclasp.wav` | 54,164 | 281.9 ms | 48 kHz 16-bit Stereo WAV | `d7e544799732813323f13be3c4f5b336da8b4b60076f95b059960e83f109db31` | Exported & bundled |
| `mascot_enter` | `Breeze` | `app/src/main/res/raw/irl_breeze.wav` | 131,764 | 686.0 ms | 48 kHz 16-bit Stereo WAV | `50db15e72ac96e6da47098a79d78f86e24e3402487a68c785860e3b643f6608c` | Exported & bundled |
| `task_complete` | `Chime` | `app/src/main/res/raw/irl_chime.wav` | 310,140 | 1615.1 ms | 48 kHz 16-bit Stereo WAV | `29c5e6d617f8e31c32d8ae96b640e87031e6ec822712c45dcd8bb3dda86229fa` | Exported & bundled |
| `rank_up` | `Upgrade` | `app/src/main/res/raw/irl_upgrade.wav` | 229,656 | 1195.9 ms | 48 kHz 16-bit Stereo WAV | `57ba8ced33e4a93a19b2bf9fec1c73a946dfe057119e21552d5963b969db088c` | Exported & bundled |
| `sheet_open` | `Banner` | `app/src/main/res/raw/irl_banner.wav` | 153,620 | 799.9 ms | 48 kHz 16-bit Stereo WAV | `603bd600d88a66f78d5eea5194f8e0104cb44fa985c7237f223968da961dff37` | Verified in Video category, exported & bundled |
| `awareness_notification` | `Lantern` | `app/src/main/res/raw/irl_lantern.wav` | 193,752 | 1008.9 ms | 48 kHz 16-bit Stereo WAV | `130507ee3b356b72dd598a9586802f81a8bbcca98662eb2dff0b0a5d3423dc48` | Exported & bundled |
| `sheet_close` | — | — | — | — | — | — | Intentional silence |
| `text_input` | — | — | — | — | — | — | Intentional silence |

## License
React Bits MIT + Commons Clause License Condition v1.0 (`Copyright (c) 2026 David Haz`). Exported audio files are permitted inside applications, websites, and products; standalone redistribution of exports or tools is prohibited. See `docs/THIRD_PARTY_NOTICES.md`.

## Haptics
- Routine UI clicks: native `HapticFeedbackConstants.CLOCK_TICK` respecting `Settings -> Haptic feedback` and OS touch feedback settings.
- Task expiry: 5 short non-repeating pulses (`longArrayOf(0L, 30L, 70L, 30L, 70L, 30L, 70L, 30L, 70L, 30L)` — `30 ms on / 70 ms off`) on `task_timers` channel + legacy-channel fallback honoring channel `shouldVibrate()`, DND, ringer mode, and `hapticsEnabled`.
- Gravity Forge reveal: synchronized timeline cues (light confirmation on enter, soft melt cue at 1.10 s, firm formation cue at 4.85 s, two finishing pulses at reveal completion), cancelled on skip/exit.
