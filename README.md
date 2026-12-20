# NCB Savings — Android

An original 100-day savings challenge app, with an animated purple Metaverse Liquid Glass interface.

## Architecture
This update retains the existing Java Android WebView and Firebase integration, rather than rewriting it in Kotlin/Compose. The interface uses resolution-independent CSS and vector graphics. Daily reminder notifications are not implemented in this version.

## Features
- Day n target: ₹10 × n. Total target: ₹50,500.
- Daily checklist with saved, missed, today and upcoming statuses.
- Actual amount, completed days, streak, milestones, and correct planned versus actual cumulative charts.
- Custom challenge start date; reset only after confirmation.
- Google account authentication through Android Credential Manager and Firebase.
- Individual Firestore documents at users/{Firebase Auth UID}, with deny-by-default owner-only rules.
- Offline browser demo uses local storage; it never pretends to be Google sign-in.
- This is a savings tracker; it does not store, collect, or transfer money.

## Open in Android Studio
1. Extract this ZIP and open the **NCB-Savings** directory in Android Studio (not just the app folder).
2. Use JDK 17, Android SDK Platform 35, and Gradle 8.9 (compatible with Android Gradle Plugin 8.7.3). Let Android Studio install missing components.
3. This source archive intentionally does not include a binary Gradle wrapper. If needed, select a locally installed Gradle 8.9 distribution in Android Studio's Gradle settings, or run `gradle wrapper --gradle-version 8.9` from the project root with Gradle installed.
4. Sync the project. A private local demo can run even without Firebase setup. For shared usage, finish the following required cloud configuration before distributing an APK.

## Enable multi-user Google sign-in and cloud sync
1. Visit https://console.firebase.google.com/ and create a project you own.
2. Register an Android app using package **com.ncb.savings**.
3. In Android Studio, use the Gradle signingReport task (or `gradle :app:signingReport`) to obtain your signing certificate's SHA-1 and SHA-256. Add these to your Firebase Android app's settings. For distribution, register the fingerprint for the actual release signing key as well.
4. In Firebase Authentication enable the Google sign-in provider and choose the support email if requested.
5. Download the updated **google-services.json** and put it in the **app/** directory. No real service configuration or secret is supplied in this ZIP.
6. Create a Cloud Firestore database in Native mode. In the Firestore Rules tab paste **firestore.rules** from the root of this project, then publish the rules. Do not use public test-mode rules.
7. Sync Gradle again and run the app on an Android device with Google Play services. Tap Continue with Google, select an account and begin the challenge.
8. To verify separate profiles, save Day 1 in account A, sign out, sign in with account B and verify it starts with no savings, then sign back in to account A. On a second device signed in with A, confirm Day 1 syncs. Test that two accounts cannot read/write one another's UID path with the Firestore Rules simulator or Firebase Emulator Suite.

## Build and share
In Android Studio, select Build > Build App Bundle(s) / APK(s) > Build APK(s). A debug APK is suitable for private testing. For distribution, use Android Studio's Generate Signed Bundle/APK option and keep your signing key private; add its corresponding SHA fingerprints in Firebase. Send the resulting APK to your friends. Android may require the receiving user to permit the file-opening app to install APKs from unknown sources.

Command-line alternative with Gradle installed: `gradle :app:assembleDebug`
Output: `app/build/outputs/apk/debug/app-debug.apk`

## Data and privacy
Each account stores only the challenge start date and saved day statuses in Firestore. The UI uses Firebase's authenticated UID, not an email typed into a form. The app never asks for a Gmail password. Different accounts have separate records. Cloud sync requires configuration, network access for initial sign-in, and Firebase service availability. Firestore caches and queues changes for the same account when offline after initial loading; pending sync status is visible. Local demo progress is separate from cloud progress and remains on the device.

The archive was not compiled into an APK because the creation environment does not contain the Android SDK or Gradle. The standalone HTML interface can be tested immediately by opening app/src/main/assets/index.html in a browser. Google sign-in and cloud sync require the setup above and real device verification.

Official references:
- https://firebase.google.com/docs/auth/android/google-signin
- https://firebase.google.com/docs/android/setup
- https://firebase.google.com/docs/firestore/security/rules-conditions
