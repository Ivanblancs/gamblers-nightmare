# Gambler's Nightmare

A self-exclusion app for Android that blocks gambling websites and apps, and is very hard to undo.
You install it on your own phone, for yourself.

## How it works

| Part | What it does | Stays after uninstall? |
| --- | --- | --- |
| Private DNS filter | Sets Android's Private DNS to `manual.betblocker.org`, BetBlocker's free gambling-blocking DNS. Gambling sites don't load in any browser or app. | **Yes.** It's a phone setting, not part of the app. |
| Settings lock | While locked: no uninstalling the app, no changing Private DNS, no VPNs, no changing the clock, no reset from Settings, no safe mode, no extra users or profiles, no installing apps from outside the Play Store, no developer options. | No, but the app can't be uninstalled while locked. |
| Browser fix | Turns off the built-in "secure DNS" in Chrome, Edge and Brave so they can't skip the filter. | No |
| App freezer | Every 15 minutes, freezes installed apps whose name matches `app/src/main/assets/gambling_app_keywords.txt`. | No |
| Lock timer | You pick 30, 90, 180 or 365 days. It can be made longer, never shorter. When it ends, you ask to unlock and wait 72 hours before protection is removed. | n/a |

The locks need **Device Owner** mode, a special Android mode meant for company phones. It is set once
from a computer. See [SETUP.md](SETUP.md).

## Honest limits

- **Factory reset from the recovery menu** (hardware buttons) can't be blocked by any app. It erases the whole phone.
- **After the app is removed,** Private DNS stays on, but Android lets the owner turn it off in Settings again.
- **The filter depends on BetBlocker's DNS server.** If it ever goes down, the internet stops working until it's back, because Android won't fall back to an unfiltered DNS.
- **Browsers with their own built-in VPN** (for example Opera) could get around DNS blocking. Add them to the keyword list if needed.
- **The app freezer matches by keywords.** It can miss apps or freeze the wrong one. Edit the two lists in `app/src/main/assets/`.

## Build

```
gradle assembleRelease   # Gradle 8.9, or open the folder in Android Studio
```

Or push to GitHub, and the **Build APK** workflow builds it and attaches the APK files to the run.
Debug builds offer a 10-minute test lock with a 5-minute wait, so you can try the whole flow quickly.
