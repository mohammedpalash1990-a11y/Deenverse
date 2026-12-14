# Play Protect appeal — Deenverse (draft, not submitted)

Form: https://support.google.com/googleplay/android-developer/contact/playprotect
Needs: email, developer name, package name, SHA-256 of APK uploaded to VirusTotal, explanation.
Decisions are final, no response guaranteed.

- Package: com.mohammedpalash.deenverse
- Version: 4.5 (versionCode 36)
- APK SHA-256: 8c5cacce731248f7bfd7e49bd3a7d772d9c100fa208914817e103cd515b9255d
- Warning seen: "Harmful app blocked / This app may be harmful" on sideload install.

## Explanation draft (English)
Deenverse is a free Quran/Hadith/prayer app by Mohammed Palash, distributed from
https://deenverse-bkc.pages.dev/download. It contains no ads, no third-party SDKs,
no analytics, and collects no personal data. Permissions: INTERNET (Quran/hadith/
prayer APIs), ACCESS_COARSE_LOCATION (prayer times/Qibla, runtime-requested),
POST_NOTIFICATIONS + RECEIVE_BOOT_COMPLETED (daily hadith/prayer alerts),
FOREGROUND_SERVICE_MEDIA_PLAYBACK + WAKE_LOCK (background tilawat audio),
REQUEST_INSTALL_PACKAGES (user-initiated self-update from our own site only,
installer always shown). We removed fine location and unused permissions in 4.5.
Please re-review the classification.

## Before submitting
1. Upload exact Deenverse-4.5.apk to VirusTotal, note result.
2. Confirm SHA-256 matches uploaded file.
3. Submit once with Mohammed's email.
