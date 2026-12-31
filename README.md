# Zerium G

**The GeckoView edition of [Zerium Browser](https://github.com/ansaribilal14/zerium-browser)** — a free and open-source privacy browser for Android built on Mozilla's Gecko engine, shipped as a standalone app in its own repository.

GPL-3.0 · no accounts · no analytics · no telemetry.

**Update check, not telemetry:** once a day on launch the app fetches a static version manifest from `momoverse.cv` (no identifiers, cookies, or device/version information) and, if a newer build exists, shows a dismissible prompt linking to the APK. Nothing is reported back. See [docs/PRIVACY.md](docs/PRIVACY.md).

## Why a second browser?

Zerium Browser (the original) ships on the Android System WebView because it is small, fast and CI-buildable — but WebView hard-caps what a privacy browser can do. Zerium G moves to GeckoView to remove those caps entirely:

| Capability | Zerium (WebView) | Zerium G (GeckoView) |
|---|---|---|
| Ad/tracker blocking | `shouldInterceptRequest` (app-level) | **Engine-level** `webRequest` blocking + Adblock-syntax subset + cosmetic CSS inside the engine |
| YouTube ad suppression | page-level JSON pruning | **Engine-level** InnerTube response pruning + the proven page-level script |
| Tracking protection | none (WebView limit) | **Strict Enhanced Tracking Protection** built into Gecko |
| Private tabs | shares the WebView cookie jar (documented limitation) | **True private sessions** — separate storage, no persistence |
| Per-site JavaScript | kill-list with reload heuristics | **Per-session switch**, engine-native |
| Desktop site | user-agent swap + reload | **UA + viewport mode**, engine-native |
| Printing / PDF | WebView print bridge | **Engine PDF rendering** (`saveAsPdf`) + system print dialog |
| Password autofill | platform autofill | **Platform autofill** through Gecko's form structure |
| Extensions | impossible | Possible (WebExtensions platform) |

Both apps keep the same honest-scope discipline: everything documented here is in the code, and limitations are stated plainly.

## Features

- **Engine-level blocking (Zerium G Shield)** — a built-in WebExtension cancels requests inside the Gecko engine before the page ever sees them: 79,963 StevenBlack hosts (MIT), 91,450 `||host^` domains and 11,577 path filters compiled from EasyList + EasyPrivacy (CC-BY-SA-3.0), 1,131 exception rules, 84 curated URL patterns — with resource types, `$third-party`, `$domain=` and `$important` support. Site allowlist applies live through native messaging; every block is counted.
- **YouTube suppression at two layers** — player API responses are pruned of ad structures inside the engine (`filterResponseData`), and the WebView edition's battle-tested page script (setter trap, order-independent XHR getters, instant skip, confirmed-ad watchdog) runs at document_start. Client-side scheduled ads are pruned and never appear.
- **Cosmetic filtering** — 4,000 element-hiding rules applied as engine content CSS at document start, so ad containers never paint.
- **Strict ETP + cookie-banner auto-rejection** — social trackers, fingerprinters, cryptominers, email trackers; consent prompts auto-rejected where the engine supports it.
- **Popup blocking** — denied by default, allow once / always per site.
- **Native omnibox suggestions** — while you type in the address bar: the current page (title + URL), local history matches with page title and URL (parameterized, deduplicated SQLite queries), a direct-URL row, and a search row using the selected engine. Optional **remote search suggestions** from the selected provider (Google included) behind a Search Suggestions setting that explains typed text is sent to the provider; requests are debounced (~250 ms), stale responses cancelled, capped at 8 rows, and offline falls back to local history only. Remote suggestions never run in a private tab.
- **True private tabs** — GeckoView private sessions with their own transient storage. Nothing about a private tab lands in history, bookmarks or the session snapshot.
- **Reader view** — Mozilla Readability extraction with reading time and byline, rendered in-session, dark-mode aware.
- **Printing and Save as PDF** — the system print dialog via GeckoView's print bridge, and direct PDF export into the Downloads collection.
- **Site permissions, with memory** — location, camera, microphone, notifications, DRM and storage prompts with per-site remember; tracking and autoplay are never granted. Platform password autofill (bring your own password manager).
- **Per-tab JavaScript and Desktop-site toggles** — engine-native session settings, applied live, with reload.
- **Tabs with live previews and full session restore** — compositor-captured screenshots (never for private tabs), Chrome-style grouped-card grid switcher with a two-mode **Normal / Private** selector (live counts; New Tab and Close All follow the mode, Space chips only in Normal), back/forward history preserved across app restarts.
- **Spaces** — tab groups with per-space logins: isolated spaces each own a real engine profile directory (cookies, site data, cache, installed add-ons), so the same site can stay signed in with a different account per space. Switching spaces switches identity (an honest process restart swaps the engine profile); tabs persist with full session state and the per-space archive keeps memory flat; rename, delete-with-data-wipe and move-tab-between-spaces included.
- **Tab groups inside Spaces** — Chrome-style grouped-card UI within the active space: the overview renders one compact group card per group (colour strip, name/count chip, member preview tiles) instead of flat header rows. Tap a group card to open its dedicated group-detail grid (back, overflow, member grid, "New tab in group" — new tabs join the group and the current Space). Drag a tab onto another tab to start a group, onto a group card to join it, or onto empty space to ungroup; a bare long-press opens the tab menu (add to group / remove from group / move to another Space) and a long-press on a group card opens the overflow (rename, eight-colour swatch palette, ungroup all, delete group). Grouping is pure metadata — moving tabs between groups never recreates the GeckoSession, its history or the space's engine profile, and groups ride along the per-space tab archive. See `docs/issues/tab-groups-inside-spaces.md`.
- **Pull-to-refresh that respects the page** — arms only at the actual top of a page (engine scroll position); edge-swipe tab switching.
- **Find in page** — the engine Finder API with a real x/y counter.
- **Turbo download engine** — a full download manager built into the browser: multi-connection range downloads (up to 8 connections per file where the server supports HTTP ranges, automatic single-connection fallback), pause/resume with persisted partial progress, a bounded download queue, automatic retry with backoff, and background downloading through a foreground service with per-task progress notifications (speed, ETA, pause/resume/cancel actions). Content-Disposition downloads are recorded in the same manager; files are organized into category folders under `Download/Zerium/` (Video, Audio, Images, Docs, Archives, APKs, Other).
- **Media grabber** — "Media on this page" lists the videos, audio tracks, HLS/DASH playlists, direct file links and blob-backed players detected on the page by the shield extension's in-page scanner plus network-level response sniffing; one tap sends any item to the download engine. Blob-backed players are captured in-page and streamed to the app in chunks (300 MB cap). Encrypted (AES-128/SAMPLE-AES) and DRM-protected streams are honestly refused, never silently broken.
- **Jetpack Compose (Material 3) surfaces** — the download manager, media grabber sheet and appearance screen are built with Jetpack Compose and Material 3, matching the app's tonal palette with Material You dynamic color and light/dark schemes.
- **Appearance customization** — theme mode (System/Light/Dark), a Material You dynamic-color toggle (Android 12+), and six accent colors; applies instantly to the Compose screens (classic screens pick the palette up on next launch), stated honestly on the screen itself.
- **Context menus, intent dispatch, honest error pages** — long-press links and images; intent:// and market fallbacks; certificate failures render an explicit error page, never bypassed silently.
- **Custom search engines, text size, content language** — JSON-defined engines beside the six built-ins; 85–150% text scaling; content-language override.
- **Bookmarks & history, start page tiles and block stats** — local SQLite only; most-visited tiles and the lifetime block counter on the start page.
- **Material 3 soft UI** — the same tonal, rounded design language as the WebView edition, with Material You dynamic color on Android 12+.
- **Add-ons (WebExtensions)** — install Mozilla-signed extensions from a curated AMO catalog or a local `.xpi`; manage enable/disable, private-mode access and uninstall per add-on; install-time permission prompts with explicit permission lists; add-on **action popups** render in the toolbar (a puzzle-piece button appears when the active tab has add-on actions, listing them with live badges and opening each add-on's popup UI in an anchored window). The engine's WebExtensions platform means the broad Firefox add-on ecosystem runs in-app (the shared `chrome.*` extension namespace means most Chrome extensions that avoid Chrome-only APIs work when packaged as signed Firefox add-ons).
- **Brave-style menu and start page** — two menus, two jobs: the top ⋮ opens the full sectioned bottom sheet (circular quick-nav row, then browsing, page tools, add-ons and app entries), while the bottom task bar's ⋮ opens a compact quick-actions sheet (new tab / incognito / spaces / downloads row, then bookmarks, history, media, find, desktop site and reader) — so the thumb-zone menu is short and the top menu is complete. The start page carries a Privacy Stats card (Trackers & Ads Blocked / Est. Data Saved / Est. Time Saved — Brave's conservative ≈50 KB + ≈50 ms per-block formula, computed on-device), favicon tiles with monogram fallback, DuckDuckGo suggestions on the start-page search box only, "Search your tabs" filtering in the tab switcher, and a Delete-browsing-data dialog backed by the engine `StorageController`.
- **HTTPS-only mode** — off / private tabs only / all tabs, applied live through the engine.
- **Android link handling** — Zerium G registers as a full browser target for http/https links (`ACTION_VIEW` + BROWSABLE), so "open with" choosers and app-link flows can hand pages to it; a Settings → Links section lets you request **Default browser** (Android 10+ role request) and choose where external links land — default space, current space, or ask every time. The engine runs one profile per process, so links bound for another isolated space are parked and open right after the space-switch restart — never riding another space's cookies. See `docs/issues/android-browser-integration.md`.

## Honest limitations (v1.9.0)

The v1.0.0 list (denied permission prompts, no printing/PDF, no reader view, no autofill wiring, hosts-only blocking, no YouTube layer) and the v1.1.0 list (same, after the resolution release) are **fully resolved**. What remains honest to state:

- The filter engine is an **Adblock-syntax subset**, not the full uBlock DSL: regex and wildcard filters, `$popup`, `$csp`, `$redirect`, `$removeparam`, procedural selectors (`:has-text`, `:-abp-…`) and domain-scoped element hiding are dropped by the generator instead of approximated — see `docs/BLOCKING.md`.
- SSAP server-stitched YouTube mid-rolls are part of the media stream itself; no client-side blocker can remove them. The confirmed-ad watchdog fast-forwards through them (same honest boundary as the WebView edition).
- **Add-ons must be Mozilla-signed** — the Gecko engine enforces signature validation and it cannot be turned off by an embedder: the catalog therefore points at AMO-hosted packages, locally picked files must be signed `.xpi` Firefox add-ons, and raw Chrome `.crx` or unsigned developer builds are rejected with an explicit message.
- **Add-on action popups** render in an anchored toolbar window since v1.3.0; one embedding boundary remains: links inside a popup that force a new-tab open are dropped (the popup session has no tab delegate).
- **Spaces restart the engine on switch** — GeckoView allows one runtime (one engine profile) per process, so switching spaces is a deliberate process restart with tabs persisted and restored. Installed add-ons are per-space: a new isolated space starts with the built-in Shield only.
- Reader view parses the DOM snapshot at load: paywalled or JS-gated content yields what is actually in the DOM.
- Reader-mode renders live in the app cache as a single HTML file and are deleted on exit; a crash between open and exit could leave one behind (app-private storage).
- datetime-local / month / week form prompts are dismissed rather than approximated with a different control.
- **Downloaded streams have real-world limits.** MSE/DASH media delivered as many small encrypted or indexed segments is only partially capturable; DRM (Widevine) streams are never downloadable. Multi-connection speedups only materialize when the server supports HTTP ranges. Blob capture needs the page's cooperation and is capped at 300 MB; on this edition it is relayed to the page through the extension's messaging, and where the engine does not support that relay the tap fails with an explicit message rather than a silent no-op. Torrents are not supported (no engine in-app).
- Filter lists refresh with every release and CI regenerates them weekly; in-app manual refresh is on the roadmap.

## Installation

1. Download `Zerium-G-v*-release.apk` from the [latest release](https://github.com/ansaribilal14/zerium-gecko/releases/latest).
2. Optional: verify with `sha256sum -c SHA256SUMS.txt`.
3. Requires **Android 8.0+** (API 26). Universal APK.

Zerium G and Zerium Browser are separate apps with separate package names — you can run both.

## Releases

Same two-channel model as the main project: an immutable `vX.Y.Z` stable tag and a rolling `latest` tag rebuilt on every successful push to `main`. Every release carries `SHA256SUMS.txt`.

## Building from source

```bash
./gradlew :app:assembleRelease   # JDK 17; APK lands in app/build/outputs/apk/release/
```

CI builds, signs (via the `KEYSTORE_B64` secret), checksums and publishes both channels on every push to `main`. A weekly workflow (`update-rules.yml`) regenerates the blocking rules from upstream EasyList/EasyPrivacy/StevenBlack sources.

## Repository layout

```
app/src/main/java/com/zerium/gecko/   Browser UI, tabs, delegates, storage
app/src/main/assets/extension/        Zerium G Shield (built-in WebExtension):
  manifest.json, background.js        filter engine + InnerTube pruning + native messaging
  blocklist/rules.json                hosts + compiled Adblock subset (generated, reproducible)
  content/cosmetic.css                element-hiding rules
  content/yt-inject.js, reader.js     page-context YT injection, reader extraction
  page/yt-block.js                    the WebView edition's proven YouTube script
scripts/gen_gecko_rules.py            rule compiler (EasyList/EasyPrivacy/StevenBlack)
scripts/test_gecko_shield.js          42-case black-box suite for the shield engine
docs/                                 Privacy, blocking scope, roadmap
.github/workflows/                    CI: build+sign+release; weekly rule refresh
```

## License

GPL-3.0, same as the Zerium Browser project. Third-party: Mozilla GeckoView (MPL-2.0), StevenBlack hosts (MIT), EasyList/EasyPrivacy-derived rules and cosmetic selectors (CC-BY-SA-3.0), Mozilla Readability (Apache-2.0) — see `docs/BLOCKING.md` and the in-repo attributions.

---

## Project status

**Completed project** — verified in the portfolio audit of **7 November 2026** (README, codebase and project state reviewed).

_Last verified: 7 November 2026_
