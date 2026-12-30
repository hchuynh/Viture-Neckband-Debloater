# Viture Neckband Debloater (VND)

**Unofficial community tool. Not affiliated with or endorsed by VITURE. Read the [Disclaimer](DISCLAIMER.md) before use.**

Longer battery life, a quieter system and a microphone that only listens when you ask, for the VITURE Neckband. No root, no uninstalls, no flashing, and every change has an undo.

> [!IMPORTANT]
> **TV Home is now VND Home (1.2.0).** The helper app has a new name and package (`com.hoanghuynh.vndhome`, was `com.hoang.vhome`), the script command is now `./vnd.sh home install` (`tvhome` still works), and the app's folder is `vndhome/`. Already on TV Home? Its next update shows how to move, or run `./vnd.sh home install` once: it replaces TV Home and keeps all your settings. More in [section 7](#7-vnd-home-and-head-gaze-navigation).

<p align="center"><img src="docs/img/terminal-status.png" alt="vnd.sh status showing every module applied" width="760"></p>

---

## Contents

1. [What VND is](#1-what-vnd-is) (including [battery results](#battery-results))
2. [What it changes](#2-what-it-changes)
3. [How it keeps your device safe](#3-how-it-keeps-your-device-safe)
4. [Before you start](#4-before-you-start)
5. [Step-by-step guide](#5-step-by-step-guide)
6. [The configurator](#6-the-configurator)
7. [VND Home and head-gaze navigation](#7-vnd-home-and-head-gaze-navigation) (the helper app, its permissions, signing, [APK download](#downloading-the-apk))
8. [Undoing changes](#8-undoing-changes)
9. [Living with a tuned neckband](#9-living-with-a-tuned-neckband)
10. [Using VND with Claude](#10-using-vnd-with-claude)
11. [Command reference](#11-command-reference)
12. [Troubleshooting](#12-troubleshooting)
13. [FAQ](#13-faq)
14. [Contributing](#14-contributing)
15. [Legal](#15-legal)
16. [Support](#16-support)

---

## 1. What VND is

The VITURE Neckband is an Android 13 computer with a 6 nm Qualcomm 8-core processor (SM7325) and active cooling that drives VITURE XR glasses. Out of the box it also runs a hand-tracking camera, two AI assistants, a hotword listener, telemetry services from several vendors and a 3D home environment that keeps a full processor core busy while it is on screen.

VND is a shell script that talks to the neckband over Android's standard wireless debugging (`adb`). It switches those extras off in small, documented modules, records every change in a rollback journal, and includes a 12 KB companion app that makes Google TV your home screen with a quick-settings button for head tracking.

Every item in VND comes from measurement: two days of Android battery statistics, per-process CPU sampling and camera logs on a real device. The method and the numbers are in [docs/FINDINGS.md](docs/FINDINGS.md).

**Supported device:** VITURE Neckband, model `V1231` (Android reports the device as `Neckband_Pro`), tested on Android 13 build `TKQ1.240621.001`. VND refuses to run on anything else unless you pass `--force`.

---

### Battery results

Measured on one refurbished unit (model `V1231`, Android 13, build `TKQ1.240621.001`) with VITURE Beast glasses, using `./vnd.sh battery-test`, on 29 October 2026: one full run from 100% to automatic shutdown.

| Setup | Result |
|---|---|
| Stock: 3D home, hand gestures, AI services (owner's real-world experience) | about **1 hour** |
| VND `recommended` + VND Home, full run from 100% to shutdown | **2 h 22 min** |
| of which: menus and settings, first 58 min | 29.3% per hour |
| of which: continuous YouTube live stream, steady phase | 34.9% per hour |

<p align="center"><img src="docs/img/battery-test.png" alt="Battery level and voltage over the 2 h 22 min test" width="760"></p>

**What the curve shows.** For almost two hours the battery drained at a steady pace. Below about 40% the voltage fell under 3.4 V and the reported level collapsed: the last 40% lasted 29 minutes. That pattern points to a worn cell on this refurbished unit; at the steady streaming rate a healthy battery would have reached roughly 2 h 50 min. Conditions: screen always on, head gaze on, hand gestures off, battery at 26 to 29 °C, moderate glasses brightness. Your unit, firmware and brightness will give different numbers; measure your own with `battery-test`.

## 2. What it changes

Changes are grouped in modules. You can apply a module, a profile of modules, or pick single items in the [configurator](#6-the-configurator).

| Module | What it does | Trade-off | Risk |
|---|---|---|---|
| `radios` | Stops Wi-Fi and Bluetooth "always scanning", turns off mobile data (the neckband has no SIM in normal use) and location, lets the device sleep after 10 minutes and while charging | Apps that need location need it switched back on from quick settings | Safe |
| `ui` | Animations at half length; internal display fixed at 60 Hz | None noticed in the glasses, which run at 60 Hz | Safe |
| `bloat` | Disables telemetry and loggers (modem vendor, Eden/Viture platform, Google feedback), screensavers, print services, Google Meet, Messages, Digital Wellbeing, Maps Timeline, an AOSP sample app | Those apps are unavailable until re-enabled | Safe |
| `ai` | Disables Viture AI and its background service, the Google app (Assistant, "Hey Google", Discover), Android System Intelligence and Private Compute Services; clears the default assistant; revokes microphone access | Voice search, Live Caption and smart suggestions stop working | Moderate |
| `startup` | Disables boot-time services with no use on a neckband: setup restore, system tracing, dynamic system updates, carrier calling (IMS), Qualcomm metrics | None for normal use | Safe |
| `gestures` | Switches hand gestures off (stops the tracking camera) and **Headgaze Navigation** on | Volume keys are disabled while head gaze is on (Viture behavior); see [section 7](#7-vnd-home-and-head-gaze-navigation) | Safe |
| `background` | Blocks Teams, Outlook and streaming apps from running in the background | Their notifications arrive late or only when opened | Trade-off |
| `experimental` | Disables Eden's assistant and gamepad service | Bluetooth game controllers may need it | Experimental |

**Profiles:** `recommended` = `radios ui bloat ai startup gestures`. `all` = every module.

To see every single setting with its stock value, and every app with its risk rating and a one-line explanation:

```bash
./vnd.sh list            # everything
./vnd.sh list ai         # one module
```

<p align="center"><img src="docs/img/terminal-list.png" alt="vnd.sh list gestures" width="760"></p>

---

## 3. How it keeps your device safe

| Safeguard | What it means for you |
|---|---|
| **Nothing is uninstalled** | Apps are disabled with Android's `pm disable-user`. Their data stays; one command brings them back exactly as they were. |
| **No root, no unlocking, no flashing** | VND only uses options Android offers to every user through developer settings. System partitions are never touched. |
| **Never-touch list** | [lists/never_touch.txt](lists/never_touch.txt) protects the XR layer, Viture's launcher and settings, updates, licensing, system UI, Google Play services, the Play Store, the keyboard and Bluetooth. VND refuses to disable them, even with `--force`, and the configurator does not show them. |
| **Rollback journals** | Every run writes the previous value of everything it touched to `state/journals/`. Rollback replays them in reverse. |
| **Restore to stock** | `restore-stock` puts every setting VND knows back to Viture's shipping value and re-enables every listed app, with or without journals. |
| **Dry run** | `--dry-run` prints exactly what would change and changes nothing. |
| **Model check** | VND stops on any device other than the VITURE Neckband. |
| **Remote recovery** | If the glasses ever stop responding, your computer still reaches the neckband over wireless debugging, so you can roll back without touching the device. |

---

## 4. Before you start

### What you need

- A VITURE Neckband with the glasses, charged above 30%.
- A computer on the **same Wi-Fi network** as the neckband (macOS, Linux, or Windows with Git Bash or WSL). A VPN mesh such as Tailscale also works.
- About 20 minutes.

### Install adb (Android platform-tools)

| System | Install | Check |
|---|---|---|
| macOS | Install [Homebrew](https://brew.sh), then `brew install android-platform-tools` | `adb version` |
| Windows | `winget install Google.PlatformTools`, then use **Git Bash** ([git-scm.com](https://git-scm.com)) or **WSL** to run VND | `adb version` |
| Linux (Debian/Ubuntu) | `sudo apt install adb` | `adb version` |
| Any | Download the [official platform-tools](https://developer.android.com/tools/releases/platform-tools), unzip, then `export ADB=/path/to/platform-tools/adb` | `$ADB version` |

`adb pair` needs platform-tools 30 or newer. Recent packages are fine; very old Linux distribution packages may not be.

### Get VND

```bash
git clone https://github.com/hchuynh/Viture-Neckband-Debloater.git
cd Viture-Neckband-Debloater
chmod +x vnd.sh
./vnd.sh help
```

Without git: on the GitHub page choose **Code → Download ZIP**, unzip it and open a terminal in the folder.

Using Claude? You can skip this step and give Claude the repository address instead; see [section 10](#10-using-vnd-with-claude).

---

## 5. Step-by-step guide

### Step 1: Enable Developer options and wireless debugging

On the neckband (menu names can differ slightly between firmware versions):

1. Open **Settings → About** and tap **Build number** seven times until Android says you are a developer.
2. Go back and open **Developer options** (usually under **Settings → System**).
3. Switch on **Wireless debugging** and accept the prompt for your network.
4. Tap **Wireless debugging** to open its screen. Keep it open for the next step.

### Step 2: Pair your computer (once)

On the Wireless debugging screen, tap **Pair device with pairing code**. A popup shows an address with a port and a six-digit code. Keep the popup open: the code stops working when it closes.

```bash
./vnd.sh pair <ip:pairing-port> <code>
```

Replace both with what your popup shows, without the `<` `>`. For example, if it shows `192.168.1.40:41445` and `276798`, run `./vnd.sh pair 192.168.1.40:41445 276798`.

You should see `Successfully paired`. Pairing is remembered; you only repeat it if you revoke authorizations or change computer.

### Step 3: Connect

Close the popup. The top of the Wireless debugging screen shows **IP address & Port**. That port is different from the pairing port.

```bash
./vnd.sh connect <ip:port>
```

For example `./vnd.sh connect 192.168.1.40:44079`, with the address and port from your screen.

VND confirms the model, Android version and build. The connection port changes whenever the neckband sleeps, reboots or switches wireless debugging off. When that happens, run `connect` again with the new port; no new pairing is needed.

**Tip:** while you work, raise the screen timeout in Display settings so the neckband does not sleep and drop the connection.

### Step 4: Back up

```bash
./vnd.sh backup --no-media     # settings, app list and install files of your apps
./vnd.sh backup                # the same, plus a copy of shared storage (photos, downloads)
```

Backups go to `state/backups/<date>/`. Android does not allow app data (logins, saved progress) to be copied without root, so a backup restores apps, not their data.

### Step 5: See what is draining your battery

```bash
./vnd.sh analyze
```

The output has four parts:

- **Top processor time since the last battery reset.** This breaks down the "Android System" entry of the battery screen, which hides about 40 processes sharing the system identity, Viture's services included.
- **Hardware energy.** Android's estimate per component: screen, CPU, camera, Wi-Fi, Bluetooth.
- **Camera sessions.** Hand-gesture tracking runs on the camera; a high count means gestures have been active.
- **Live 20-second CPU sample.** What is busy right now.

A full snapshot is saved in `state/snapshots/<date>/`. For a clean reading, run `./vnd.sh reset-stats`, use the device normally for 30 to 60 minutes, and analyze again.

### Step 6: Preview

```bash
./vnd.sh apply recommended --dry-run
```

Every line starting with `would` is a change VND would make. Items already in the desired state are shown with a tick and left alone.

### Step 7: Apply

Either the whole recommended profile:

```bash
./vnd.sh apply recommended
```

or one module at a time, which is the better choice the first time:

```bash
./vnd.sh apply radios
./vnd.sh apply bloat
./vnd.sh apply startup
./vnd.sh apply ui
./vnd.sh apply ai
./vnd.sh apply gestures
```

Each run prints the path of its rollback journal.

### Step 8: Check in the glasses

Sit down and put the glasses on:

- [ ] Moving your head moves a cursor, and a neckband button press clicks.
- [ ] A single press on the neckband Settings key still opens Viture's 3D home; a long press still recenters.
- [ ] Your streaming apps open and play.
- [ ] Wi-Fi and Bluetooth audio work.

If anything is wrong, run `./vnd.sh rollback --last` and see [Troubleshooting](#12-troubleshooting).

### Step 9 (optional): VND Home

```bash
./vnd.sh home install
```

See [section 7](#7-vnd-home-and-head-gaze-navigation) for how it behaves. The APK is also attached to each [release](https://github.com/hchuynh/Viture-Neckband-Debloater/releases) if you want it on its own; see [Downloading the APK](#downloading-the-apk).

### Step 10: Confirm and finish

```bash
./vnd.sh status
```

Each module shows how many of its items are applied. Then switch **Wireless debugging off** on the neckband until you need VND again.

---

## 6. The configurator

Modules are the fast path. The configurator is the precise one: every service and setting VND manages, one per line, with its live state on your device.

```bash
./vnd.sh configure
```

<p align="center"><img src="docs/img/terminal-configure.png" alt="The interactive configurator" width="760"></p>

| You type | Effect |
|---|---|
| `14` or `3 7 12` | Switch those items between tuned and stock |
| `4-9` | Switch a range |
| `tune bloat` / `stock bloat` | Set a whole module |
| `rec` | Select the recommended set |
| `stock all` | Select stock for everything |
| `reset` | Discard pending choices |
| `apply` | Show the pending changes, confirm, apply, journal |
| `export my.conf` | Save the current choices to a file |
| `q` | Quit without applying |

Items marked `n/a` are not installed on your device. Apps on the never-touch list never appear.

### Configuration files

```bash
./vnd.sh configure --export my.conf             # one editable line per item
./vnd.sh configure --import my.conf --dry-run   # preview what the file would change
./vnd.sh configure --import my.conf             # make the device match it
```

A line looks like this:

```
T bloat        com.meig.logger                    # [safe] Diagnostic logger from the modem vendor (MeiG)
```

`T` means tuned (debloated), `S` means stock. Change the letter, save, import. Keep one file per use case, share yours with other owners, or let Claude edit it for you. Configuration files contain only item names and choices, no personal data.

---

## 7. VND Home and head-gaze navigation

### The helper app in one minute

**VND Home** (`com.hoanghuynh.vndhome`, about 65 KB) is a small companion app that ships with VND in [vndhome/](vndhome/), source code included. It was called **TV Home** (`com.hoang.vhome`) until 1.1.1; if you have it, run `./vnd.sh home install` once to move over, keeping all its settings. VND's script changes settings; VND Home adds the few things a settings change cannot do:

> [!NOTE]
> **Why VND Home is not on the Google Play Store.** VND Home is made for tinkering: it reaches into the neckband further than a store app is allowed to, so it needs developer permissions that only a computer can grant over adb.
> - **Secure settings** (`WRITE_SECURE_SETTINGS`), for head gaze, gestures and Wireless debugging, cannot be granted by any store; `./vnd.sh home install` grants it over adb.
> - **Wi-Fi and Bluetooth switches** work only for apps that target Android 9, while the Play Store now requires apps to target a recent Android version. Meeting that rule would remove the switches and the profiles built on them.
> - **The floating controls** use an accessibility service for navigation rather than for accessibility needs, which the Play Store reviews strictly.
>
> So VND Home is distributed here, with its source code, signed by the maintainer (see [Why the app is signed with a private key](#why-the-app-is-signed-with-a-private-key)), and installed by `vnd.sh`.

| Part | What it does | Why it is needed |
|---|---|---|
| **Home toggle** | Home opens Google TV; Home again opens the stock app list | Android only lets a real home app decide what Home opens |
| **Head gaze and gestures at startup** | Switches Headgaze Navigation on, and hand gestures off if you chose so, at every boot | Viture's firmware resets both at each restart |
| **Head gaze button** | A quick-settings button to switch head tracking on and off | Viture disables volume keys while head gaze is on |
| **Floating controls** | A hidden ☰ button in the taskbar, also opened by a controller's Menu key, with Wi-Fi, Bluetooth and battery at the top, Close app, Close all, Notifications, Volume, Head gaze, Settings and Profile | The plain interface relies on swipes and drags a head-gaze cursor cannot perform |
| **Hold volume up** | Holding the neckband's volume-up button opens the scroll and media controls (or the panel) in the middle of the view, from anywhere | Reaching a corner or an edge with your head every time is slow |
| **Profiles** | Standard, Cinema, Work, Airplane and Custom: one click sets head gaze, gestures, Wi-Fi, Bluetooth and two automatic rules (head gaze steps aside during full-screen video, or while a keyboard or mouse is connected) | Bed, commute and desk need different setups |
| **Edge controls** | A scrollbar on the left or right edge, and a media bar while something plays | Head gaze can click but cannot drag, so long lists and pages are hard to scroll |
| **Settings popup** | Home choice, volume-up hold, startup choices, Wireless debugging with its address (and Tailscale, if installed), edge controls, sleep timer, button remapping, About | Changing these otherwise needs a computer and adb |
| **Welcome tour and updates** | A short tour on first use; optional daily check for a new version on GitHub, installed after your confirmation | Sideloaded apps get no store updates |

It has no app screen of its own (everything lives in the panel), no background activity beyond the startup check, no analytics, and it stores nothing. Its only internet use is the optional update check, **off by default**: once a day it reads the public page of this repository's latest release on GitHub, and nothing about you or the device is sent.

### What it enables, and why

`./vnd.sh home install` grants each of these over adb; none of them needs root.

| Permission or role | Used for | How to revoke |
|---|---|---|
| **Default home app** | Deciding what Home opens | Settings → Apps → Default apps → Home app |
| **Usage access** | Knowing which app was last in front, so Home can toggle between Google TV and the app list | Settings → Apps → Special app access → Usage access |
| **Write secure settings** (`WRITE_SECURE_SETTINGS`, grantable only over adb) | Switching Viture's head-gaze setting from the button, the panel and at boot; switching Wireless debugging on or off from the Settings popup | `adb shell pm revoke com.hoanghuynh.vndhome android.permission.WRITE_SECURE_SETTINGS` |
| **Run at startup** (`RECEIVE_BOOT_COMPLETED`) | The head-gaze check after each boot | Uninstall the app |
| **Display over other apps** (`SYSTEM_ALERT_WINDOW`) | Letting the panel open a page while another app is in front: the Wireless debugging page (to read the port) and the GitHub link in About. Android blocks such launches from background apps otherwise | Settings → Apps → Special app access → Display over other apps |
| **Network state** (`ACCESS_NETWORK_STATE`, granted automatically) | Showing the neckband's Wi-Fi and VPN addresses next to Wireless debugging. This is not internet access | Uninstall the app |
| **Internet** (`INTERNET`, granted automatically) | Only the update check and download, from `api.github.com` and GitHub's release files. Nothing is contacted while *Check for updates automatically* is off, unless you press *Check now* | Switch the check off in About |
| **Install apps** (`REQUEST_INSTALL_PACKAGES`) | Handing a downloaded update to Android's installer, which asks you to confirm and accepts only a file signed with the same key | Settings → Apps → Special app access → Install unknown apps |
| **Wi-Fi and Bluetooth** (`CHANGE_WIFI_STATE`, `ACCESS_WIFI_STATE`, `BLUETOOTH`, `BLUETOOTH_ADMIN`, granted automatically) | The Wi-Fi and Bluetooth switches at the top of the panel and in the profiles. Android lets apps switch the radios directly only when they target Android 9, so VND Home targets API 28; it runs normally on the neckband's Android 13 | Uninstall the app |
| **Accessibility service** "VND Home controls" | Drawing the controls over full-screen apps, performing the Recents swipe to close apps, opening notifications, listening for the buttons you remap, reading the port on the Wireless debugging page | Settings → Accessibility → VND Home controls |
| **Quick-settings tile** | The Head gaze button in the pull-down panel | Edit the quick-settings panel |

`./vnd.sh home uninstall` removes the app, all of the above and the app's own settings (`vnd_boot_head_gaze`, `vnd_adb_next_boot`, `vnd_keymap` and the others listed in `vnd.sh`) in one step, and the `home` rollback journal restores the previous home app, accessibility settings and app settings.

### Why the app is signed with a private key

Android installs only apps that carry a digital signature. The signature does not unlock anything or grant permissions; it identifies the publisher, and Android uses it to accept an **update** only when it is signed with the same key as the installed copy. That is what stops someone from replacing your app with a modified version.

- **To install the prebuilt app, you need nothing.** `vndhome/VNDHome.apk` is already signed by the maintainer, and `home install` installs it. The same file is attached to every [release](https://github.com/hchuynh/Viture-Neckband-Debloater/releases) (see [Downloading the APK](#downloading-the-apk)).
- **The APK does not contain the private key.** It carries a signature and the maintainer's *public* certificate, which only let Android check who signed it; neither can be used to sign another app. Sharing the APK is safe.
- **The maintainer's private key is not in this repository and never will be.** Anyone holding it could publish fake updates that Android would accept over your copy. `.gitignore` blocks key files from being committed.
- **You can check the signature yourself.** With the Android build tools: `apksigner verify --print-certs vndhome/VNDHome.apk`. The official build's certificate SHA-256 fingerprint is
  `ef3dac4a5106867af16d63b4a3bbed9ecf48791c9c454b06415aba150dfb88f0` (from 1.0.0; the 0.x versions used `f3b8e7b88ac32dcdf4315f0250ce0003933d1685059b45979d0dbd38cc2c4287`, so moving from 0.x to 1.0.0 needs `./vnd.sh home install`, which reinstalls the app and keeps its settings; in-app updates work from 1.0.0 on).
- **If you build the app from source**, `vndhome/build.sh` creates a key of your own (`vndhome/vndhome.keystore`). Keep it if you want to update your own build later. Because your key differs from the maintainer's, Android refuses to install your build over the official one; `home install` detects this, uninstalls the old copy and installs yours.

### Downloading the APK

Every [GitHub release](https://github.com/hchuynh/Viture-Neckband-Debloater/releases) has the matching VND Home build attached as `VNDHome-<version>.apk` (for example `VNDHome-1.2.1.apk` on v1.2.1). It is the same file as `vndhome/VNDHome.apk` in that release's source, signed with the certificate above. Check it before installing:

```bash
apksigner verify --print-certs VNDHome-1.2.1.apk | grep SHA-256
# must print ef3dac4a5106867af16d63b4a3bbed9ecf48791c9c454b06415aba150dfb88f0
```

**The recommended way to install it is still `./vnd.sh home install`**: it installs the app, grants every permission, journals the previous home app and accessibility settings so you can roll back, and removes everything with `home uninstall`.

Installing the downloaded file by hand works too, but the app only becomes useful once the permissions below are granted, and nothing is journaled:

```bash
adb install -r VNDHome-1.2.1.apk
adb shell pm grant com.hoanghuynh.vndhome android.permission.WRITE_SECURE_SETTINGS
adb shell appops set com.hoanghuynh.vndhome GET_USAGE_STATS allow
adb shell appops set com.hoanghuynh.vndhome SYSTEM_ALERT_WINDOW allow
adb shell cmd package set-home-activity --user 0 com.hoanghuynh.vndhome/.HomeActivity
adb shell cmd statusbar add-tile com.hoanghuynh.vndhome/.HeadGazeTile
adb shell settings put global vnd_tvhome_controls 1
```

Then switch on **Settings → Accessibility → VND Home controls** on the neckband (or with adb, keeping any services already listed in `enabled_accessibility_services`). To go back, set the stock launcher as home in **Settings → Apps → Default apps** and uninstall VND Home.

### Why head gaze matters

The plain Android interface has no pointer for the neckband buttons, which is why most owners stay in Viture's 3D home or keep the phone remote app open. The 3D home is also the single most expensive thing the device does. **Headgaze Navigation**, switched on by the `gestures` module, gives you a cursor driven by the glasses' motion sensors in the plain interface, so you can leave the 3D home and still navigate with your head. It does not use the camera.

### What VND Home does

| You do | Result |
|---|---|
| Press Home from any app or from the app list | Google TV opens (or the Android home or Viture's 3D home, if you chose it under **Home button opens**) |
| Press Home while that home is already in front | The other one opens |
| Press Back out of Google TV | The stock app list opens |
| Restart the neckband | It starts in Google TV, with head gaze on (and gestures off if you chose so) |
| Single press on the neckband Settings key | Viture's 3D home, unchanged |
| Long press on the Settings key | Recenter, unchanged |

VND Home has no interface of its own and uses practically no resources. It needs permissions that `home install` grants over adb: **usage access**, to know whether Google TV is in front; **secure settings**, for the head-gaze button and startup routine; and the **accessibility service** for the floating controls. It requires the Google TV app to be installed.

### Floating controls

The plain Android interface relies on gestures a head-gaze cursor cannot perform: closing an app means swiping its card up in Recents, and the notification shade only opens with a drag from the top edge. Full-screen apps also hide the taskbar.

VND Home adds a **☰ button** in the taskbar row, just left of Back, Home and Recents, in the same shape and color. It is **invisible until you move the cursor onto its spot**, then fades in; it fades out again about 2.5 seconds after the cursor stops moving over it, also when head gaze is switched off with the pointer still on it. It works the same over full-screen apps that hide the taskbar, without covering them. Click it to open a panel above it:

<p align="center"><img src="docs/img/button-hover.png" alt="The control button is invisible at rest and appears when the cursor reaches its spot next to Back, Home and Recents" width="640"></p>
<p align="center"><img src="docs/img/panel.png" alt="The control panel" width="300"></p>

Every item highlights while the pointer is over it and flashes when pressed, so you always see what a click will hit.

| Button | What it does |
|---|---|
| **Wi-Fi · Bluetooth · battery** (top) | Switch Wi-Fi and Bluetooth on or off (filled when on, slashed when off). The battery shows "charging", or an estimate such as "72% · 2 h 40 min" worked out from the remaining charge and the current drain |
| **Close app** | Closes the app you are using (opens Recents, swipes its card up, returns Home) |
| **Close all apps** | Clears Recents (uses Android's Clear all button when available, otherwise swipes each card) |
| **Notifications** | Opens the shade, with notifications and quick settings together (on this device both open the same shade) |
| **Vol − / Vol +** | Changes media volume, also while head gaze has the volume keys disabled |
| **Head gaze** | The switch on the right shows the current state; click the row to change it |
| **Settings** | Opens the Settings popup described below |
| **Profile** › | The active profile and its switches as icons; opens the profile list (see [Profiles](#profiles)) |

The panel stays open until you **click outside it**, **click the ☰ button again** or press **Back**. Volume and Head gaze keep it open, so you can press Vol + several times in a row; the other buttons close it because they take you somewhere else. A click outside the panel also reaches whatever is underneath, as with any Android overlay, so click an empty area to close it.

**From an external controller.** The **Menu** key opens and closes the panel too. Touchpad remotes such as the CheerTouch have a dedicated Menu button, which modern Android apps ignore, so nothing is lost by giving it this job. The key is consumed and does not also reach the app underneath. You can give it another job, or give this job to another button, under **Settings → Buttons**.

### Hold volume up

With head gaze on, Viture uses the neckband buttons itself: **volume down** is the mouse button (hold it to drag), a short press of **volume up** is Back, and **holding volume up** is Home. VND Home is the Home app, so it gets that hold and can give it a better job, reachable wherever you are looking:

| Settings → Hold volume up | Holding volume up |
|---|---|
| **Scroll and media** (default) | Brings the app in front straight back and opens, in the middle of the view, the media bar with ▲ above and ▼ below while something plays, or only ▲ and ▼ when nothing plays, plus the scrollbar on the right. They close about 2 seconds after the pointer leaves them |
| **Quick menu** | Opens the ☰ panel in the middle of the view |
| **Home** | Goes home, as on stock Viture |

Holding again closes what the first hold opened. The taskbar Home button and VND Home's own Home actions still go home: VND Home recognises the taskbar click that comes just before them. Android shows the home screen for an instant before the app comes back, a short flicker that cannot be avoided.

### Profiles

<p align="center"><img src="docs/img/profiles.png" alt="Profile list: Standard, Cinema, Work, Airplane and Custom, each with its switches as icons" width="480"></p>

A profile is a combination of six switches, shown as icons on every profile (slashed when off): head gaze, hand gestures, watch mode, keyboard or mouse rule, Wi-Fi and Bluetooth. Choosing one applies it at once and closes the list; head gaze and gestures also stay that way after a restart.

| Profile | On | Off |
|---|---|---|
| **Standard** | Head gaze, Wi-Fi, Bluetooth | Gestures, watch mode, keyboard or mouse rule |
| **Cinema** | Head gaze, watch mode, Wi-Fi, Bluetooth | Gestures, keyboard or mouse rule |
| **Work** | Head gaze, keyboard or mouse rule, Wi-Fi, Bluetooth | Gestures, watch mode |
| **Airplane** | Head gaze | Everything else |
| **Custom** | Your choice: *Edit ›* opens a switch for each item, then *Save and activate* | |

- **Watch mode.** While a video plays full screen, head gaze switches off within about 2 seconds, so the pointer stops drifting. A neckband volume button (or any other way of switching head gaze on) brings it back; once the pointer has rested for 3 seconds, watch mode steps aside again. Leaving full screen gives head gaze back. It only looks at the screen while something plays and the screen is on.
- **Keyboard or mouse rule.** When an external keyboard, mouse or trackpad connects, head gaze switches off; it comes back when the last one disconnects. The glasses' own camera and the neckband buttons do not count. Android announces connected devices, so nothing runs in the background.
- Changing head gaze or gestures in Settings turns the active profile into Custom, so the label never disagrees with the device.

### The Settings popup

<p align="center"><img src="docs/img/settings.png" alt="VND Home settings in VND Purple: Home button, Hold volume up, startup choices, cursor, controls and buttons" width="640"></p>

#### Themes

VND Home comes in **VND Purple** (default) and **Classic Blue**, which matches the stock Viture taskbar. The ◐ button in the Settings header switches between them; the ☰ button, panels, popups, switches and edge controls change at once.

<p align="center"><img src="docs/img/themes.png" alt="The Settings popup in VND Purple and in Classic Blue, side by side" width="760"></p>

| Setting | What it does |
|---|---|
| **Hold volume up** | *Scroll and media* (default), *Quick menu* or *Home*; see [Hold volume up](#hold-volume-up) |
| **Theme** (◐ button in the Settings header) | Switches between *VND Purple* (default) and *Classic Blue*, which matches the stock taskbar; applies at once to the ☰ button, panels, popups and edge controls |
| **Home button opens** | *Google TV* (default), *Android home* or *Viture 3D*. Home opens the one you choose; pressing Home again while it is in front opens its partner (Google TV and the Android home swap with each other; Viture 3D swaps with the Android home). *Viture 3D* brings back the original experience, at the cost of the 3D home's battery use (about one processor core); it is offered only when Viture's launcher is installed and enabled |
| **At startup: Head gaze** | On by default. Switch it off if you prefer to start without head tracking |
| **At startup: Hand gestures** | On is Viture's default. Off switches the gesture camera off at once and keeps it off after every restart, the biggest single battery saving (the same flag `apply gestures` sets) |
| **`</>`** (top right) | Shows or hides the Wireless debugging row below. Hidden by default, since everyday users never need it. It only changes what VND Home shows: Android's Developer options and Wireless debugging itself are not touched |
| **Wireless debugging** (with `</>` on) | Switches it on or off now; the line below shows the neckband's addresses (Wi-Fi first, then VPN such as Tailscale) and the port. Android does not let apps read the port, so VND Home briefly opens the system Wireless debugging page behind the popup, reads its "IP address & Port" line and steps back (only while the row is shown). It also picks the port up whenever you open that page yourself |
| **Tailscale** (with `</>` on, only when Tailscale is installed) | Connects or disconnects Tailscale with the switch Tailscale offers to automation apps, and shows *Connected* or *Off*. Handy when you reach the neckband's Wireless debugging over Tailscale. VND Home cannot see whether Tailscale is logged in: if it is not, the switch does nothing |
| *(advanced)* Wireless debugging after the next restart | `adb shell settings put global vnd_adb_next_boot 1` before rebooting: VND Home turns it on once after the restart and shows the new address and port on screen |
| **Cursor: Hide when still** | On by default; see below |
| **Controls: Edge controls** | On by default; see below |
| **Controls: Sleep timer** | Off by default. Each click steps through 15, 30, 60 and 90 minutes and back to Off. When time is up, playback pauses and the screen locks, so the glasses go dark. While it runs, the ☰ panel shows the time left with a one-click cancel. It does not survive a restart |
| **Buttons: Remap buttons** | See below |
| **ⓘ** (top right) | About: a word from the author, a link to this repository, *Play tutorial again*, *Check for updates automatically* (off by default, also offered at the end of the tour), *Check now*, licence |
| **Update available** (footer, right) | Appears when a newer version is known; opens the update popup |

Back closes the popup, or returns to the previous page inside it. The panel and the popup also close when the app behind them changes screen, so they never stay on top of something else.

Leave Wireless debugging off when you are not using a computer: anyone you paired can reach the neckband while it is on.

**Buttons.** Choose a new job for the neckband volume buttons, the controller Menu key, or any other controller button (*Add another button*, then press it): open VND Home controls, Back, Home, Recent apps, Notifications, Close app, Play/pause, Head gaze on/off, Volume up/down, Do nothing, or its original function. Two limits come from the system, not from VND Home:

- While head gaze is on, Viture uses the neckband volume buttons to click. Their new job applies only while head gaze is off.
- The power button and the neckband mode button are handled by the system before any app sees them, so they cannot be remapped.

<p align="center"><img src="docs/img/buttons.png" alt="Button remapping" width="420"></p>

### Welcome tour and updates

The first time VND Home runs (and once after updating to 1.0.0), a short tour explains the controls button, the edge controls, the hiding cursor and Settings, with bouncing arrows pointing at the ☰ button and at the screen edges as it talks about them. Its last page asks whether VND Home may check for updates; the answer can be changed any time in About, where the tour can also be replayed.

With automatic checks on, VND Home reads the latest release of this repository on GitHub at most once a day. When a newer version exists, it downloads it in the background (about 65 KB) and checks it before offering anything: the file must be VND Home, newer than the installed version, and signed with the same certificate. A file that fails the check is deleted and never offered. Then a popup says *VND Home x.y.z is ready to install*, with **Install now**, **Download from GitHub**, **Not now** or **Skip this version** (never asked again for that version), and the Settings footer shows *Update available* on the right.

- **Install now** hands the checked file to Android's installer: one tap, then Android's own confirmation, and your settings are kept. It works only while **Google Play Protect** scanning is off: Play Protect blocks an app with an accessibility service from installing its own update (it reports it as a harmful app), so with Play Protect on, VND Home puts Download from GitHub first, greys Install now out and explains why. Switching Play Protect off is your call and your risk; switch it back on after updating. `./vnd.sh home install` grants the install permission; a copy installed by hand asks once to allow installing apps.
- **Download from GitHub** opens the release page in the browser; open the downloaded `VNDHome-<version>.apk` to install it, or run `./vnd.sh home install` from a computer.

### Hide the cursor when still

With **Cursor → Hide when still** on (the default), the head-gaze cursor disappears after about 5 seconds without moving, so it does not sit in the middle of a film. It comes back as soon as you really move your head, or when you click.

A head is never perfectly still, so "still" allows for tremor: VND Home smooths the cursor position and only counts a move when it leaves a radius of about 90 dp around the resting point, or when the head turns quickly (fast for at least three cursor samples in a row, so a twitch does not count). A click while the cursor is hidden is not lost: VND Home brings the cursor back and passes the same tap, press or drag to the app underneath.

How it works, for the curious: Android gives apps no global cursor position. Apps do report when the cursor passes over a new element, so 5 seconds without such a report means "probably still". VND Home then places an invisible full-screen layer without a pointer icon, which hides the cursor and, from then on, sees the exact position used for the tolerance above. The layer is removed the moment you move or click. Switching the option off also stops the hover reports, so it costs nothing when unused.

### Edge controls

Head gaze can point and click but not drag, which makes long lists, web pages and settings hard to scroll. Push the cursor against the **left or right edge** of the screen and a thin **scrollbar** appears on that side, set slightly in from the edge. While something is **playing**, a **media bar** also appears in the middle of the screen.

<p align="center"><img src="docs/img/edge-context-right.png" alt="Edge controls on screen: the scrollbar on the right edge and the media bar in the middle, over Android's Display settings" width="720"></p>
<p align="center"><sub>Cursor pushed against the right edge: the scrollbar opens on the right. The media bar in the middle appears only while something is playing (shown here over Android's Display settings for illustration).</sub></p>

<p align="center"><img src="docs/img/edge-context-left.png" alt="The same controls opened from the left edge: the scrollbar sits on the left" width="720"></p>
<p align="center"><sub>Cursor pushed against the left edge: the same scrollbar opens on the left.</sub></p>

**Scrollbar**

<img src="docs/img/edge-scroll.png" alt="The edge scrollbar: top half scrolls up, bottom half scrolls down" height="220" align="right">

- **Click** the top or bottom half to scroll one page up or down.
- **Double-click** a half to jump to the top or the bottom.
- **Press and drag** along it to scroll continuously; the further you drag, the faster it goes.

It scrolls the main list of the app in front: the one that scrolls vertically and covers the middle of the screen, chosen once when the bar opens and kept while it stays open, so it works in lists, settings, web pages and app stores alike, and sideways rows (YouTube's Shorts and topic chips) do not steal it. Scroll commands run one at a time in the background: when an app is busy (YouTube loading previews), steps are skipped instead of piling up and arriving all at once.

<br clear="right">

**Media bar**

<p align="center"><img src="docs/img/edge-media.png" alt="The media bar: scroll up above; previous, back, play/pause, forward, next; scroll down below" width="400"></p>

Previous, skip back, play/pause, skip forward, next, with a **scroll up** button centred above the bar and a **scroll down** button below it: in YouTube Shorts and similar feeds they move to the previous or next clip without leaving the media controls. When nothing plays it stays hidden. In YouTube, which ignores the standard skip keys, the skip buttons double-tap the left or right part of the player, exactly as you would with a finger (10 seconds by default, adjustable in YouTube's settings); other apps get the standard media keys and choose their own skip length.

Both stay open while you use them (pressing a media button never closes them), and close on a click anywhere else or 2 seconds after the cursor was last on them. A cursor that only sweeps past the edge does not open them: it has to rest there for a moment. Switch the feature off in Settings if you never want it. Neckband buttons cannot open them, because Viture keeps the volume buttons for itself while head gaze is on.

The invisible spot still answers clicks, so it works even if a cursor never sends hover events. It is the size of one taskbar button; the rest of the screen is unaffected. The icons are original line drawings made in code, so the app bundles no third-party icon set.

The controls run as an Android **accessibility service** called *VND Home controls*, the only kind of app allowed to draw over full-screen apps and perform gestures without root. It reads the screen in two cases only: the Recents screen when you press a Close button, and the "IP address & Port" line of the system Wireless debugging page. It does nothing else in the background, and stores or sends nothing. `home install` enables it next to any accessibility services you already use; `home uninstall` removes only it. You can also switch it off in **Settings → Accessibility → VND Home controls**. Viture's firmware clears enabled accessibility services at every boot, so VND Home switches its own service back on during its startup routine (and only its own); to keep it off permanently, run `home uninstall` or roll back its journal.

Closing apps is about tidiness, not battery: Android's app freezer already freezes apps left in the background after about 10 minutes, so they stop using power.

### Head gaze on and gestures off at every startup

Viture's firmware switches Headgaze Navigation off, and hand gestures back on, at every boot. Unless you switched *Head gaze* off under *At startup* in the Settings popup, VND Home switches it back on as soon as the device starts, then checks again after 20 seconds, 1 minute and 3 minutes, while Viture's XR layer finishes starting. You can still switch it off during a session with the button below; the next restart turns it on again.

Hand gestures are handled the same way, but only if you chose them off: `apply gestures` sets the flag `vnd_gestures_off`, and while it is set VND Home switches gestures off again after each boot, which keeps the tracking camera from draining the battery. Rolling back the `gestures` journal or running `restore-stock` removes the flag, and VND Home then leaves gestures alone. A double press on the Settings key still toggles gestures during a session.

### The Head gaze button

<img src="docs/img/headgaze-tile.png" alt="The Head gaze quick-settings tile" width="200" align="right">

`home install` adds a **Head gaze** button to the pull-down quick settings panel. Tap it to switch head tracking on or off. Viture disables volume keys while head gaze is on, so this is also the quick way to change volume: switch it off, adjust, switch it on.

### Removing VND Home

```bash
./vnd.sh home uninstall
```

Without a computer: **Settings → Apps → Default apps → Home app** and choose the stock launcher.

### Building it yourself

The source is in [vndhome/](vndhome/). With a JDK and the Android SDK:

```bash
BUILD_TOOLS=~/Android/Sdk/build-tools/34.0.0 ANDROID_JAR=~/Android/Sdk/platforms/android-33/android.jar ./vndhome/build.sh
```

A self-built APK is signed with your own key; see [Why the app is signed with a private key](#why-the-app-is-signed-with-a-private-key).

---

## 8. Undoing changes

From the most precise to the most complete:

| Command | Undoes |
|---|---|
| `./vnd.sh journals` | Lists every journal (`.undone` marks those already rolled back) |
| `./vnd.sh rollback --last` | The latest run |
| `./vnd.sh rollback <journal>` | One specific run |
| `./vnd.sh rollback --all` | Every run, newest first |
| `./vnd.sh configure` → `stock all` → `apply` | Everything, item by item, with a preview |
| `./vnd.sh restore-stock` | Every setting to Viture's stock value, every listed app re-enabled, VND Home removed |

Without a computer, a disabled app can be re-enabled from **Settings → Apps → See all apps → (app) → Enable**. A factory reset restores everything in the worst case, and erases your data.

---

## 9. Living with a tuned neckband

- **Sleep instead of shutting down.** A short press on the power button sleeps the device; it resumes in about a second. Deep sleep uses very little battery. Unplug the glasses for long pauses.
- **Brightness is your biggest remaining lever.** The neckband powers the glasses; lower brightness and the dimming level save more than any setting.
- **Avoid resting in the 3D home.** Open your app and stay there, or use VND Home.
- **Watch the Settings key double press.** It switches hand gestures, and the camera, back on. Double press again to switch them off, or run `apply gestures`.
- **After a Viture system update,** run `./vnd.sh status`. Updates can re-enable system apps; `apply recommended` puts your choices back.
- **Location.** Switch it on from quick settings when an app needs it.

---

### Measure your battery life

Battery estimates on the screen are averages of recent history and lag behind changes. VND includes a real test that logs the battery once per minute on the neckband itself, so it keeps running when wireless debugging disconnects.

```bash
./vnd.sh battery-test start      # resets battery statistics and starts the logger
./vnd.sh battery-test status     # check it is running, see the latest lines
./vnd.sh battery-test report     # after the test: runtime, drain per hour, milestones
```

For a result you can compare with other owners:

1. Charge to 100%, then unplug. The report counts from the first minute unplugged at 100%.
2. Use the device as you normally do, glasses on, with the same brightness throughout. Streaming video is the most common reference.
3. Let it run until the neckband shuts down. If the automatic power-off timer is enabled on your unit, switch it off first so it does not end the test early.
4. Restart the neckband, `connect` again and run `battery-test report`.

The report shows start and end, duration, drain per hour, projected time from 100% to 0%, the time at which each 10% step was reached, the share of time with the screen on, head gaze and hand gestures, battery temperature and the apps in the foreground. The log stays on your computer in `state/` and on the neckband in `Download/vnd_battery_test.csv`.

## 10. Using VND with Claude

VND was built with Claude and is designed so anyone can let Claude operate it. There are two ways to start.

### Point Claude at the repository (no download needed)

You do not have to download or unzip anything. Give Claude the repository address and it creates its own working folder, clones VND into it and operates from there; journals, backups and snapshots stay in that folder's `state/` directory.

> Use the Viture Neckband Debloater from https://github.com/hchuynh/Viture-Neckband-Debloater to tune my VITURE Neckband. Clone it into a working folder, read CLAUDE.md first and follow it. Pair with `<ip:pairing-port>` code `<code>`, connect to `<ip:port>`, take a backup and an analysis, explain the results in plain words, and show me the dry run of `recommended`. Wait for my OK before applying anything.

### Or open a folder you already downloaded

Open the VND folder in an environment where Claude can run commands and paste the same request, replacing the first sentence with "Use the Viture Neckband Debloater in this folder".

### Where Claude must run

`adb` has to reach the neckband over your network, so Claude must work **on a computer in the same network as the neckband**: Claude Code on your computer, or a Claude desktop session linked to your computer. A session running only in the cloud cannot see devices on your home Wi-Fi unless you connect them through a private network such as Tailscale and give Claude that address. If Claude says the device is unreachable, check this first.

### What Claude follows

[CLAUDE.md](CLAUDE.md) gives the agent its operating rules: back up first, dry-run before applying, never touch the protected list, ask before `experimental` and `background`, use configuration files for per-item choices, ask for the new port when the connection drops, and have you check in the glasses after `gestures`. It also asks you to accept the [Disclaimer](DISCLAIMER.md) before the first change. Review its proposals before approving them.

---

## 11. Command reference

```
Setup
  pair <ip:port> <code>        pair once
  connect <ip:port>            connect and remember the target

Look
  status                       what is applied, module by module
  list [module]                every change, stock value and risk
  analyze                      snapshot + battery and CPU ranking + live CPU sample
  reset-stats                  reset battery statistics for a clean measurement

Change
  configure                    interactive per-item configurator
  configure --export <f>       save current choices to an editable file
  configure --import <f>       make the device match a file
  apply <module...>            radios ui bloat ai startup gestures background experimental
  apply recommended | all
  home install | uninstall   Google TV home + Head gaze button

Undo
  journals                     list rollback journals
  rollback --last | --all | <journal>
  restore-stock                everything back to Viture's stock values

Safety
  backup [--no-media]          settings, app list, apks, shared storage

Measure
  battery-test start [--keep]  log battery every minute on the device (--keep: append to the current log)
  battery-test status | stop
  battery-test report          runtime, drain per hour, milestones, conditions

Flags
  --dry-run                    show, change nothing
  --yes                        no confirmation prompts
  --force                      skip the model check (unsupported devices)

Environment
  ADB=/path/to/adb             use a specific adb
  VITURE_TARGET=ip:port        override the saved target
  VND_NO_MDNS=1                work around adb mDNS crashes in some VMs
```

---

## 12. Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `adb not found` | Install platform-tools (section 4) or set `ADB=/path/to/adb`. |
| `device unreachable` or `Connection refused` | The connection port changed. Open Wireless debugging and `connect` to the new **IP address & Port**. |
| `failed to authenticate` or `unauthorized` | Pair again (step 2). Accept the prompt on the neckband if one appears. |
| `adb pair` is not a known command | Your adb is older than platform-tools 30. Install a current version. |
| adb crashes with `fdsan` or `daemon didn't ACK` | Some adb builds crash on mDNS inside virtual machines. Prefix commands with `VND_NO_MDNS=1`. |
| `this is '…', not a VITURE Neckband` | VND only supports model `V1231`. `--force` overrides it at your own risk. |
| Volume keys do nothing | Head gaze is on (Viture behavior). Use the floating ☰ button → Volume, or switch head gaze off. |
| Hand gestures came back | A double press on the Settings key toggles them: double press again. After a reboot they are switched off automatically once `apply gestures` has run with VND Home installed. |
| No cursor in the plain interface | Head gaze is off. Use the floating ☰ button → Head gaze, or `apply gestures`. |
| The ☰ button is missing | It is invisible until the cursor hovers over its spot, just left of Back/Home/Recents. If it never appears after a reboot, you are on VND Home 0.6.0 or older, whose service is switched off by the firmware at boot: run `home install` again to get the current version, which restores it by itself. |
| Close app did nothing | Recents took longer than usual to open. Press it again; on a slow first launch after boot this can happen once. |
| A Bluetooth controller stopped working | Roll back the `experimental` journal or `configure` → set `com.eden.vaservice` to stock. |
| An app you need is missing | It was disabled. `configure`, set it to stock, `apply`. |
| Something came back after a system update | Updates can re-enable apps. `status`, then `apply recommended`. |
| Battery estimate still looks low | Android averages recent history. `reset-stats`, use the device 30 to 60 minutes, `analyze`. |
| Windows: `bash: ./vnd.sh: No such file` | Run it from Git Bash or WSL, not PowerShell or cmd. |

When opening an issue, include the output of `./vnd.sh status` and the failing command. **Do not attach the `state/` folder**; it contains your device data.

---

## 13. FAQ

**Can this brick the device?**
It is designed to make that very unlikely. VND never flashes, roots or uninstalls, and the components the device needs to start, display and update are on the never-touch list. Disabled apps can always be re-enabled over adb. A factory reset restores everything in the worst case.

**Does it void the warranty?**
VND uses developer options available to every Android user and changes settings for your user profile only. Whether that affects your warranty depends on VITURE's terms and your local law; check them. See the [Disclaimer](DISCLAIMER.md).

**Will I lose data?**
No app data is deleted. Disabled apps keep their data and come back as they were.

**Does VND collect anything?**
No. It runs on your computer, talks only to your neckband and has no analytics.

**How much battery does it save?**
It depends on how you use the device. The largest savings come from switching hand gestures off and from not resting in the 3D home; [docs/FINDINGS.md](docs/FINDINGS.md) shows what was measured on one unit.

**Why does a streaming stick seem more frugal?**
A streaming stick runs on wall power, sends decoded video straight to HDMI and has no displays to feed. The neckband powers the glasses from its battery, composes every frame through the XR layer for a virtual screen, and runs full phone Android on a phone-class chip. Details in [docs/FINDINGS.md](docs/FINDINGS.md).

**Does it work on other VITURE products?**
VND targets the VITURE Neckband (model `V1231`). Other devices may use some of the same package names, but the model check refuses them unless you pass `--force`, and you would be testing on your own.

**How do I update VND?**
`git pull` in the folder, or download the new ZIP. Your `state/` folder (journals, backups) stays untouched.

---

## 14. Contributing

Contributions are welcome, especially measurements from other firmware versions.

- **Adding an app or setting** to a list needs evidence: what the package does, how you measured its cost or confirmed it is unused, and what breaks without it. Use the existing format (`package|risk|what it is`).
- **Never move items out of** `lists/never_touch.txt` without a test on a real device and a rollback plan in the pull request.
- **Do not commit** device snapshots, backups, signing keys or anything from `state/`.
- **Do not add** VITURE firmware files, extracted APKs, logos, screenshots of copyrighted UI or text copied from VITURE documentation. Link to public sources and paraphrase.
- **Screenshots** in `docs/img/` show only VND and VND Home over neutral Android screens. Any screenshot with third-party content (posters, artwork, other brands' icons) or personal data (account names, network names, profile pictures) must be blurred before it is committed.
- Keep `vnd.sh` compatible with bash 3.2 (macOS default) and run `shellcheck` before submitting.
- **VND Home changes** pass the three test layers in [docs/TESTING.md](docs/TESTING.md): `vndhome/test/run-unit-tests.sh`, the read-only `vndhome/test/device-smoke.sh` on a neckband, and the manual checklist with the glasses on.

---

## 15. Legal

VND is released under the [MIT License](LICENSE). Read the full [Disclaimer](DISCLAIMER.md): unofficial project, no warranty, warranty and terms of service, security of wireless debugging, privacy, physical safety, AI agents, trademarks and copyright.

VITURE and related product names are trademarks of their respective owner. Android, Google, Google TV, Google Play, Chromecast and YouTube are trademarks of Google LLC. Qualcomm and Snapdragon are trademarks of Qualcomm Incorporated. All other product names are trademarks of their respective owners. They are used only to identify compatible products, and their use implies no affiliation or endorsement.

The repository contains no VITURE firmware, code, images, logos or documentation. Facts about VITURE's behavior are paraphrased from public sources such as [VITURE Academy](https://www.viture.com/academy/neckband/pro).

## 16. Support

If you like the project and want to support it, you can [buy me a coffee](https://buymeacoffee.com/aetheros). Thank you!
