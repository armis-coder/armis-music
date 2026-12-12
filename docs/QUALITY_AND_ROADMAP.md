# Quality gates and roadmap

## Design decisions

- Native Java views, Android min API 26 / target API 35, Media3 1.6.1, AGP 8.7.3, Gradle 8.9 and JDK 17. Pin dependencies; update with regression tests. No analytics, ads, required login, or self-hosted streaming server.
- User searches are sent directly to enabled providers. Metadata and the Jamendo public client ID are private app preferences; no cloud sync, no provider secrets. Streaming buffers are temporary. No download endpoints or gated-stream bypasses.
- Preserve provider-qualified track IDs. Do not deduplicate different recordings by title alone. Cross-provider exact-version matching and automatic fallback are deferred until validated with a real catalogue.
- Concurrent bounded worker count, explicit network timeouts, response size cap, stale-response suppression. A long search sequence can still queue requests; cancellation/debouncing and list recycling are next steps.
- Local import uses persisted SAF permissions. Revoked file access produces an error. Local import metadata currently uses file names; no ID3 extraction. Stored Jamendo audio links may expire; source refresh is a follow-up. No persistent playback position or named playlists in this release.
- Audio access is restricted to HTTPS provider links and Android content URIs. Provider payloads are not treated as instructions. Only same-app controllers may supply new media sources. Review redirect security and API terms before broader distribution.

## Acceptance matrix (pending device/CI except core tests)

| Check | Pass condition | Status |
|---|---|---|
| Core source rules | 16 assertions pass | PASS (JDK) |
| Build | assembleDebug produces APK | Pending |
| Lint | lintDebug passes | Pending |
| Install | Launches on Redmi A1+ Android 12 | Pending |
| Audius | Trending + search + full permitted playback | Pending |
| Jamendo | Valid client ID, search and full permitted playback | Pending |
| Local | Import MP3, play after relaunch, airplane mode playback | Pending |
| Background | 15 minutes screen off, notification controls, next track | Pending |
| Interruptions | Phone call/audio focus, unplug headset, Bluetooth controls | Pending |
| Reliability | Disconnect network, recover and retry, invalid IDs, no results | Pending |
| Library | Likes survive restart, queue controls, recent entries update | Pending |
| Performance | APK <15 MB, cold launch <3s, typical PSS <100 MB | Pending |

Measure device performance using `adb shell am start -W -n com.armis.music/.MainActivity` after a force stop, and `adb shell dumpsys meminfo com.armis.music` while actively streaming. Record median cold start of five trials and PSS after 5 minutes. Use existing device ADB setup if available. Do not treat targets as results. The app may be restricted by OEM battery settings; test normal settings first.

## Catalogue validation — most important next milestone

Populate `catalogue_benchmark.csv` with 30–50 exact artist/title/version targets, including favorites, regional music, popular releases, older recordings and remixes. Search enabled sources manually or through the app; record exact recording, authorized full playback, source and result. A cover or preview is not an exact match. Measure exact playable tracks / number of targets. Working acceptance goal: >=90% coverage, not an assumed result. If misses dominate, evaluate authorized SoundCloud, Apple Music, Spotify subscription integrations or a separate YouTube embed/external handoff (no audio extraction, background bypass or concealed player), plus local files. Provider terms and availability must be evaluated before integration.

## Release sequence

- v0.1.0 source preview: UI, adapters, queue, media service, local import, likes and history. Build/device validation still required.
- v0.1.1 stabilization: fix build/device/API failures, add adapter fixture tests, network cancellation, list recycling and privacy/security review.
- v0.2.0 coverage: user music benchmark, better source identification, explicitly labeled exact-match fallback, additional authorized provider adapters, refresh expired links.
- v0.3.0 personal library: named playlists, metadata/artwork where permitted, saved queue and resume, import/export library and persistent signing key.
- v0.4.0 experience: richer discovery, lightweight recommendation ranking, bandwidth settings where supported, accessibility and performance tuning. No AI dependency unless beneficial.

## References

- Xiaomi device specifications: https://www.mi.com/pk/product/redmi-a1-plus/specs/
- Android background playback: https://developer.android.com/media/media3/session/background-playback
- Media3 versions: https://developer.android.com/jetpack/androidx/releases/media3
- Audius: https://docs.audius.co/api/
- Jamendo: https://developer.jamendo.com/v3.0/tracks
