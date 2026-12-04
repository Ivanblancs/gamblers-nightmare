# Setup guide

You need: your Android phone (Android 10 or newer), a computer, and a USB cable. This takes about 15 minutes.

**Try it on a debug build first.** It has a 10-minute test lock, so you can check that everything works before you lock yourself in for months.

## 1. Get ADB on your computer

Download **SDK Platform-Tools** for your computer from Google's Android developer site and unzip it.
Open a terminal (Command Prompt on Windows) in that folder.

## 2. Turn on USB debugging on the phone

1. Settings, then About phone. Tap **Build number** 7 times.
2. Settings, then System, then Developer options. Turn on **USB debugging**.

## 3. Remove accounts from the phone (temporarily)

Android only allows Device Owner when the phone has **no accounts**.

1. Settings, then Passwords & accounts (or Accounts). Remove **every** account: Google, Samsung, Facebook, Messenger, and so on.
2. Write down your passwords first so you can add the accounts back afterward. Your data stays in the cloud.
3. If the phone has a second user or a work profile, remove that too.

Or do a factory reset and skip the Google sign-in during setup.

## 4. Install the app and make it Device Owner

Connect the phone by USB, accept the "Allow USB debugging" prompt, then run:

```
adb install app-release.apk
adb shell dpm set-device-owner com.gamblersnightmare/.AdminReceiver
```

You should see `Success: Device owner set to package ...`.

If it says there are already accounts on the device, go back to step 3. Some phones hide accounts in apps like WhatsApp Business, Samsung Pass or Xiaomi Cloud.

## 5. Add your accounts back

Add your Google account and the others again. Device Owner stays.

## 6. Turn on protection

Open **Gambler's Nightmare**, pick a lock period and tap **Turn on protection**.
The app sets Private DNS, locks the settings and turns off developer options and USB debugging.

To check it works, open a gambling site in your browser. It should fail to load.

## Removing it later

1. Wait until the lock period ends.
2. In the app, tap **Ask to unlock**, then wait 72 hours. You can cancel during the wait.
3. Tap **Remove protection**. Now you can uninstall the app.
4. Gambling sites **stay blocked** because Private DNS is left on.
