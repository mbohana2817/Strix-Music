# Strix Music — Auralys feature comparison status

## Project identity applied

- Display name: **Strix Music**
- Developer credit: **Muhammad Bohana**
- Location credit: **Cirebon, Indonesia**
- Existing Kotlin namespace and application ID remain `com.music.bitchord` for this first branding pass. This avoids a risky package/URI/native-JNI migration before the app is built and tested.
- Release APK asset prefix changed to `Strix-Music-`.

## Source project baseline

The supplied ZIP contains a substantial native Android/Kotlin project (871 files under `app/src`). Its README documents YouTube Music browsing/playback, hi-res source modules, gapless playback and crossfade, Automix, offline downloads, local music, background playback, synchronized lyrics, Spotify integration, Discord Rich Presence, Last.fm/ListenBrainz scrobbling, proxies, dynamic artwork theming, sleep timer, speed control, skip silence, system EQ, USB bit-perfect output, and playback statistics.

## Auralys APK observations

The supplied Auralys 4.3.5 file is a compiled APK, not an editable source project. Static inspection of its DEX strings reveals MetroList package/class identifiers and feature-related code names/strings for items including lyrics providers, podcast models, recognition/Shazam components, playlists, local library, backup/restore, listening statistics/recap/streak view models, widgets, equalizer profiles, and Listen Together. These are evidence of code paths or labels, not proof that every feature is enabled or works in the supplied build.

## Known comparison gaps to investigate

A first source search did not find clear equivalents for Auralys' Shazam/recognition flow, streak views, Dynamic Island presentation, or remote-history merge. Some other concepts (podcasts, recap, Apple Music artwork, Listen Together, lyrics, playlists, local music, and equalizer) do have possible matches in the Strix/BitChord source. Each match needs a code-level and runtime check before it can be called equivalent.

## Important limitation

The Auralys APK is not its source code. Decompiled strings alone cannot provide the original Compose screens, service logic, backend behavior, API credentials, or full feature configuration. A safe feature-complete port requires either Auralys' corresponding source repository/version or a documented feature-by-feature reverse-engineering and implementation process. No claim of 100% parity is made at this stage.

## Validation

This branding pass has not yet been compiled or device-tested. Build validation is still required before installing or distributing an APK.
