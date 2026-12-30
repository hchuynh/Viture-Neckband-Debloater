# Changelog

## 1.2.1 (2026-12-30)

- VND Home: switching theme now repaints the Settings window's own background too; it kept the previous theme's colour behind the new buttons.
- TV Home bridge (`TVHome-1.2.0.apk`, still attached to every release so TV Home 1.1.x users find the move): it no longer checks for updates itself, and About points to Move to VND Home.

## 1.2.0 (2026-12-30)

- **TV Home is now VND Home**, with the new package name `com.hoanghuynh.vndhome` (was `com.hoang.vhome`), ahead of Android's developer verification. Same app, same signing certificate, same features.
- Moving over: Android treats a new package name as a different app, so in-app updates cannot cross it. Run `./vnd.sh home install` once: it installs VND Home, moves the Home role, the quick-settings tile and the accessibility service over, removes TV Home and keeps every setting (they live in system settings, not inside the app).
- **TV Home users are guided over**: the release also carries a last TV Home build (`TVHome-1.2.0.apk`, source on the `tvhome-bridge` branch), which TV Home 1.1.1's updater offers as usual. It works as before and shows *TV Home is now VND Home* until you move (Later, Remind me in a month, or Don't remind me again; the move stays in About); **Show me the command** switches Wireless debugging on and shows the exact `./vnd.sh connect … && ./vnd.sh home install` with your address.
- **Updates in one tap**: when the daily check (if switched on) finds a new version, VND Home downloads it in the background and checks it first: same app, newer version, same signing certificate. A file that fails is deleted and never offered. The popup then says the update is ready, with **Install now** first (or Download from GitHub first while Play Protect is on).
- **VND Home in the app list**, with its own icon (a home with the ☰ menu inside, in VND Purple). Opening it shows the ☰ panel; if the controls have stopped, it restarts them first, so a crash no longer needs a computer.
- **Themes**: the ◐ button in the Settings header switches between **VND Purple**, the new default, and **Classic Blue**, the look so far. The change applies at once, and the Settings page keeps its size, with no scrolling.
- **About 80% less memory**: 7.5 MB instead of 37 MB on the device. The overlays are drawn in software (they are small and mostly static, so the GPU renderer and its screen buffers were pure overhead), and the cursor-hiding layer shrinks from full screen to a square around the resting cursor once it knows where that is. Idle CPU stays at zero. The smoke test now fails above 20 MB.
- README: a note on why VND Home is not on the Google Play Store.
- Tests: 94 unit checks.
- `vnd.sh home install | uninstall` replaces `vnd.sh tvhome …`, which still works as an alias. The app's folder is now `vndhome/` and release files are named `VNDHome-<version>.apk`.

## 1.1.1 (2026-12-30)

- TV Home 1.1.1: hand gestures stay off. Viture's XR layer could turn them back on after the last boot re-check (for example when the glasses connect late), leaving the tracking camera draining the battery until the next reboot. The control service now watches `eden_gesture_mode` while `vnd_gestures_off` = 1 and switches it back off within a moment; the 20/60/180 s re-checks stay as a fallback. Reported, diagnosed and tested by MMagTech ([#1](https://github.com/hchuynh/Viture-Neckband-Debloater/issues/1)).
- README, Step 2 and Step 3: placeholders instead of example values that looked like a command to copy, and a note to keep the pairing popup open ([#2](https://github.com/hchuynh/Viture-Neckband-Debloater/issues/2)).

## 1.1.0 (2026-11-01)

- TV Home 1.1.0, **profiles**: Standard, Cinema, Work, Airplane and Custom, chosen from the new last row of the ☰ panel (with a › and the profile's switches as icons). Each sets head gaze and gestures (now and at startup), Wi-Fi, Bluetooth and two automatic rules: **watch mode** (head gaze steps aside during full-screen video; a volume button, or switching it on any other way, brings it back, and it steps aside again after the pointer rests 3 seconds) and the **keyboard or mouse rule** (head gaze off while one is connected). Choosing a profile closes the list; changing head gaze or gestures in Settings turns it into Custom.
- **Panel header**: Wi-Fi and Bluetooth switches and a battery estimate. TV Home now targets Android 9 (API 28), the only way Android lets an app switch the radios; it runs normally on Android 13.
- **Hold volume up** (Viture sends Home for it): opens the scroll and media controls in the centre (default), the panel in the centre, or goes Home, chosen in Settings. The taskbar Home button still goes home.
- **Tailscale switch** under Wireless debugging in developer mode, when Tailscale is installed.
- **Edge scrolling**: one target per opening (vertical lists at the centre first), explicit up/down commands, and a background worker that skips steps while the app is busy, which fixes dead clicks, delayed bursts and double-click to the top on YouTube home.
- Hover and press feedback on every item; the ☰ button always fades, also when the pointer stops on it or during full-screen video.
- Battery: events are requested only while a feature needs them; watch mode does nothing with the screen off. Measured idle cost: 0 CPU ticks per minute, about 19 MB of memory, no wakelocks.
- Tests: 81 unit checks (`tvhome/test/run-unit-tests.sh`), a read-only device smoke test (`tvhome/test/device-smoke.sh`) and a manual regression checklist ([docs/TESTING.md](docs/TESTING.md)).
- New settings `vnd_profile`, `vnd_profile_custom` and `vnd_hold_volume_up`, journaled and removed with `tvhome uninstall`.

## 1.0.0 (2026-10-31)

First stable release. Earlier releases are renumbered as 0.x (formerly 1.0 to 1.8): v1.4.0 → v0.5.0, v1.5.0 → v0.6.0, v1.6.0 → v0.7.0, v1.7.0 → v0.8.0, v1.8.0 → v0.9.0.

- TV Home 1.0.0, welcome tour: six short pages on first use (controls button, edge controls, hiding cursor, Settings, updates). Its last page asks whether to check for updates. Replay it from About.
- Update checks from GitHub releases, off by default: at most one check a day; a popup offers Download from GitHub, Install here, Not now or Skip this version; the Settings footer shows *Update available*. Install here hands the APK to Android's installer (same signature only) and works only with Google Play Protect scanning off, since Play Protect blocks accessibility apps that update themselves; with it on, the popup says so and points to GitHub. New permissions: `INTERNET` (GitHub only) and `REQUEST_INSTALL_PACKAGES`; `tvhome install` grants the install appop.
- Tour arrows: bouncing arrows point at the ☰ button and at both screen edges while the tour talks about them; the ☰ button stays visible on those pages.
- Media bar: scroll up and scroll down buttons centred above and below it, for Shorts-style feeds.
- Hide when still tolerates more head jitter: about 90 dp radius, a faster turn sustained for three samples, and stronger smoothing.
- About page rewritten: a note from the author, GitHub link, *Play tutorial again*, *Check for updates automatically*, *Check now*, and a closing quote.
- New signing certificate (SHA-256 `ef3dac4a…88f0`). Android treats 1.0.0 as a different publisher from the 0.x versions, so install it once with `./vnd.sh tvhome install` (it reinstalls and keeps TV Home's settings); later versions update in place.
- New settings `vnd_update_check` and `vnd_onboarded`, journaled and removed with `tvhome uninstall`.

## 0.9.0 (2026-10-31)

- TV Home 0.9.0: hide the head-gaze cursor after 5 seconds without moving (Settings, Cursor, on by default). Head tremor is tolerated: positions are smoothed and only a move beyond about 60 dp, or a sustained quick turn, brings the cursor back. A click while hidden reveals it and is passed on to the app.
- Media bar: pressing a button no longer closes it; the edge controls close 2 seconds after the cursor leaves them.
- README: edge controls shown in context (right and left edge over Android's Display settings).
- Settings: new full-width **Home button opens** row on top (Google TV, Android home or Viture 3D, the last only when Viture's launcher is enabled; Home again opens the partner home); new Cursor section; Wireless debugging is a full-width row under the two columns, shown only after pressing `</>` in the header (hidden by default; this does not change Android's Developer options); small version label at the bottom.

## 0.8.0 (2026-10-30)

- TV Home 0.8.0, edge controls: rest the cursor on the left or right edge to get a thin scrollbar on that side (click a half for one page, double-click for top or bottom, drag for continuous scrolling that speeds up with distance), plus a centred media bar while something plays (in YouTube the skip buttons double-tap the player, since it ignores the media skip keys). They close on a click elsewhere or 3 seconds after the cursor was last on them. On by default, switchable in Settings.
- Sleep timer (off by default): 15, 30, 60 or 90 minutes, then playback pauses and the screen locks. Time left and a cancel button appear in the panel.
- Settings popup: "Hand gestures" is now a plain switch (on is Viture's default; off turns the camera off at once and after every restart); the debugging port is read automatically, with the system page opening behind the popup and closing again in exactly two steps; new layout with At startup and Wireless debugging on the left, Controls (edge controls, sleep timer, buttons) and About on the right; the one-shot "Wireless debugging at next startup" switch moved to an adb setting (`vnd_adb_next_boot`).
- Back closes the panel and the popup; both also close when the app behind them changes screen.
- Efficiency: TV Home measured idle at 0 CPU ticks per minute, no wakelocks, no jobs, about 9.5 MB of memory. Builds now strip debug information (smaller APK and code in memory), and app updates no longer schedule the three boot-time re-checks.
- Finding: with head gaze on, Viture handles the neckband volume buttons itself, so apps cannot see short or long presses.

## 0.7.0 (2026-10-30)

- TV Home 0.7.0, panel: Notifications and Quick settings merged into one Notifications button (both open the same shade on this device); Vol − and Vol + side by side; Head gaze as a row with an on/off switch; new Settings button. Back closes the panel and popups.
- Settings popup: head gaze at startup (on by default), hand gestures off at startup, Wireless debugging now or at the next startup only, the neckband's Wi-Fi and VPN addresses with the debugging port, button remapping, and About with the repository link.
- Wireless debugging at next startup: turned on once after the restart, then a popup shows the address and port to connect to.
- Button remapping for the neckband volume buttons (while head gaze is off) and any controller button; replaces `vnd_menu_key`, which is still honoured if no mapping was saved.
- New permissions: display over other apps (granted by `tvhome install`, needed to open the Wireless debugging page and the About link from the background) and network state (addresses only, no internet access).
- `tvhome install` journals and `tvhome uninstall` removes TV Home's own settings.
- FINDINGS: why a centred head-gaze pointer is not possible without a Viture firmware change, and which buttons can be remapped.

## 0.6.1 (2026-10-30)

- TV Home 0.6.1: switches its control service back on at every boot. Viture's firmware clears the list of enabled accessibility services at startup, which made the ☰ button disappear after a reboot. Other enabled services are kept; only active while the flag `vnd_tvhome_controls` is set.
- `tvhome install` sets `vnd_tvhome_controls`; `tvhome uninstall` and the rollback remove it, so switching the service off for good means uninstalling TV Home or rolling back.
- Upgrading from 0.6.0: run `./vnd.sh tvhome install` again.

## 0.6.0 (2026-10-29)

- TV Home 0.6.0: also switches hand gestures off at every boot (Viture's firmware turns them back on), only while the flag `vnd_gestures_off` is set.
- `gestures` module sets `vnd_gestures_off`; its rollback and `restore-stock` remove it, so other users' gesture choice is never overridden.

## 0.5.0 (2026-10-29)

- README and FINDINGS: final battery results of a full `battery-test` run (stock about 1 h; tuned 2 h 22 min from 100% to shutdown, 34.9% per hour while streaming), with a level and voltage chart showing the worn-cell collapse below 40%.
- TV Home 0.5.2: the Menu key of an external controller (for example the CheerTouch touchpad) opens and closes the panel; configurable with `vnd_menu_key`, `0` disables it.
- Wider gap between icons and labels in the panel (lost in 0.4.1).
- Fix: the control button now fades out after the cursor leaves (Android reports the exit at the last position inside the button) and after closing the panel with the button itself.
- README: screenshots of the status, list and configurator output, the hidden/revealed button, the panel and the Head gaze tile; screenshot policy for contributors.

## 0.4.0 (2026-10-29)

- README: the helper app explained (its four parts, every permission it uses and how to revoke it, why it is signed and how to verify the certificate fingerprint); using Claude by pointing it at the repository URL, and where Claude must run to reach the neckband.
- TV Home 0.4.1: the control button is invisible until the cursor hovers over its spot in the taskbar row and fades out 1.5 s after the cursor leaves, so it never covers full-screen apps. Clicking the spot also reveals it.
- The panel stays open until a click outside it or a second click on the button. Volume down/up and Head gaze keep it open (Head gaze updates its label in place); Close app, Close all, Notifications and Quick settings close it.

## 0.3.1 (2026-10-29)

- TV Home 0.3.1: the control button sits in the taskbar row next to Back/Home/Recents, matching its color; the panel opens upward above it.
- Original line icons for every control (close, close all as stacked windows, bell, toggles, speaker, eye) replace text symbols.

## 0.3.0 (2026-10-29)

- TV Home 0.3.0: floating ☰ control button over every app, with Close app, Close all apps, Notifications, Quick settings, Volume down/up and Head gaze, for head-gaze navigation where Android expects swipes and drags.
- `tvhome install` enables the control service alongside existing accessibility services (journaled); `tvhome uninstall` removes only it.
- Build script: resources and lambda support.

## 0.2.0 (2026-10-29)

- `battery-test start | status | stop | report`: on-device logger (one line per minute, survives disconnects) and a report with runtime from 100% to shutdown, drain per hour, 10% milestones and test conditions.
- TV Home 0.2.0: switches Headgaze Navigation on at every boot (Viture resets it), re-checked after 20 s, 1 min and 3 min.

## 0.1.1 (2026-10-29)

- DISCLAIMER.md: unofficial status, no warranty, warranty and terms of service, security of wireless debugging, privacy, physical safety, AI agents, trademarks, copyright.
- One-time disclaimer acknowledgement before the first change.
- README rewritten as a complete step-by-step guide with troubleshooting, FAQ and contribution rules.
- CLAUDE.md: security, privacy and legal rules for agents.

## 0.1.0 (2026-10-29)

- First release: `vnd.sh` with modules `radios`, `ui`, `bloat`, `ai`, `startup`, `gestures`, `background`, `experimental`.
- Configurator: `configure` (interactive, per item, with live device state), `configure --export` / `--import` for portable text configurations.
- Journaled rollback (`rollback --last | --all | <journal>`) and `restore-stock`.
- `analyze`: snapshot, CPU ranking that breaks down "Android System", live CPU sample.
- `backup`: settings, package list, user APKs, shared storage.
- TV Home 0.1.1: Google TV as home with a Home toggle to the app list, Head gaze quick-settings tile.
