<div align="center">

<img src="./.github/assets/mihon-duo-icon.png" alt="Mihon Duo icon" width="128"/>

# Mihon Duo

### Mihon, made for dual-screen handhelds like the AYN Thor

Read manga as a two-page spread across both screens, and turn pages with the triggers, shoulder buttons or D-pad.

[![Latest release](https://img.shields.io/github/v/release/liltbsp/mihonDUO?labelColor=27303D&color=F47920&label=latest)](https://github.com/liltbsp/mihonDUO/releases/latest)
[![License: Apache-2.0](https://img.shields.io/github/license/liltbsp/mihonDUO?labelColor=27303D&color=5B6670)](/LICENSE)

</div>

## What it adds

Mihon Duo is a fork of [Mihon](https://github.com/mihonapp/mihon) with everything Mihon does, plus:

- **Two-page spreads across both screens.** Hold the Thor sideways like a book and the bottom screen shows the page
  next to the one on the top screen. Pages go in the right order for your reading direction, so right-to-left manga
  starts on the right.
- **Page turns move a whole spread.** The triggers, tap zones and volume keys turn both screens at once. Swipe the top
  screen to move a single page and fix spreads that are paired one page off.
- **It follows how you hold it.** The bottom screen's page rotates to stay upright. Flip the device the other way and
  the pages swap sides to keep the book order.
- **Every gamepad button is mappable.** L1, L2, R1, R2, the D-pad, A/B/X/Y, Start, Select, L3 and R3 can each do one of
  16 things: turn a page or a spread, move a single page to re-pair spreads, jump to the first or last page, change
  chapter, show the menu, open the reader settings or reading modes, open the page actions (save, share, set as cover),
  bookmark the chapter, turn crop borders or the dual screen on or off, or leave the reader. Ready-made layouts set
  them all at once for holding the Thor sideways either way or upright. Analog triggers work too.
- **Adjustable border cropping.** With crop borders on, a slider sets how much of each border to keep, from none to
  all of it.
- **Installs alongside Mihon.** It has its own app ID (`app.mihon.duo`), name and icon, so it can sit next to regular
  Mihon.

Tapping the bottom screen shows or hides the menu, and you can pinch-zoom on both screens.

## Install

**With [Obtainium](https://github.com/ImranR98/Obtainium) (recommended, gets you updates):**
Add App → `https://github.com/liltbsp/mihonDUO` → Add.

**By hand:** download `mihon-duo.apk` from the [latest release](https://github.com/liltbsp/mihonDUO/releases/latest)
and install it.

Your library and settings are separate from regular Mihon. To bring your library over, go to More → Settings →
Data and storage, use Create backup in Mihon, then use Restore backup in Mihon Duo. Then add your extension repos again.

## Setup

| Setting (under More → Settings) | Set to |
| --- | --- |
| Reader → Default rotation | **Portrait**. Or **Reverse portrait** to lock it with the top screen on the left. |
| Reader → Dual screen | On (default) |
| Gamepad buttons (also at the bottom of Reader) | Pick a button layout, then change any button you like |
| Reader → Crop borders, Border to keep | How much of each page's border is left (also in the reader's settings sheet) |
| Reader → Override forced landscape | On, if you keep the Thor's forced landscape on for everything else. Needs Shizuku. |
| Advanced → Use high quality renderer | **Off** (default). The dual screen only works with the standard reader. |

**Forced landscape:** the Thor's forced landscape makes the system hold every app in landscape, so the reader can't
turn to portrait by itself. With **Override forced landscape** on, the reader switches forced landscape off while you
read and turns it back on when you leave, even if Mihon Duo is closed or killed from recents while the reader is open.
Android only lets this setting be changed by the system, so it goes through [Shizuku](https://shizuku.rikka.app/):
install it, start it (wireless debugging works without a computer, but it has to be started again after each reboot),
and allow Mihon Duo when it asks. If Shizuku stops while you read, Mihon Duo can't turn forced landscape back on and
says so; start Shizuku again and open Mihon Duo, and it puts it back.

The dual screen works in the paged reading modes (right to left, left to right, vertical). Webtoon and long-strip modes
use only the top screen, but the gamepad buttons still scroll them.

### Default buttons, with the Thor held sideways (top screen on the left)

| Action | Buttons |
| --- | --- |
| Next page | L1, L2, D-pad right, D-pad down |
| Previous page | R1, R2, D-pad left, D-pad up |
| Show/hide menu | Start |
| Reader settings | Select |
| Nothing (keeps its normal job, e.g. B is Back) | everything else |

The D-pad doesn't rotate with the screen, so each D-pad entry in the settings also says which way it points when you
hold the device sideways.

## Other devices

Mihon Duo was made on the AYN Thor. It shows the second page on any second display Android offers apps for
presentations, so other dual-screen handhelds or an external monitor may work too. They haven't been tested.

## Building

Every push to `main` builds a signed APK with GitHub Actions and publishes it as a release. To build locally:
`./gradlew assembleRelease` (JDK 21), or open the project in Android Studio.

## Credits

All the reader, library, extension and tracking features are [Mihon](https://github.com/mihonapp/mihon)'s, made by the
Mihon Open Source Project and the Tachiyomi developers before them. Mihon Duo only adds the dual-screen and gamepad
features on top. It isn't affiliated with or supported by the Mihon project, so please report Mihon Duo problems
[here](https://github.com/liltbsp/mihonDUO/issues), not to Mihon.

### Disclaimer

The developer(s) of this application does not have any affiliation with the content providers available, and this
application hosts zero content.

### License

<pre>
Copyright © 2015 Javier Tomás
Copyright © 2024 Mihon Open Source Project

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
</pre>
