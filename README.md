# NCB Savings — Next Coin Builder

**Developed by:** Naveen CB  
**Platform:** Android  
**Category:** Personal Finance & Savings Tracker  
**Design:** Metaverse Liquid Glass UI  
**Currency:** Indian Rupee (INR)

## 1. About the Application

NCB Savings is a personal savings tracker developed to encourage financial discipline and help users build consistent money-saving habits through a structured 100-day savings challenge.

The application starts with a daily savings target of ₹10 and increases the target by ₹10 every day. By successfully completing the challenge, a user can accumulate ₹50,500.

**Tagline:** Small Savings. Bigger Future.

## 2. Purpose and Objectives

- Develop consistent daily saving habits.
- Encourage financial discipline among students and individuals.
- Track daily savings and financial progress.
- Achieve a structured savings goal within 100 days.
- Provide a secure and personalized savings tracking experience.
- Make saving money engaging through animations and achievements.

NCB Savings is a tracking application, not a banking or payment application. It does not collect, hold or transfer actual money.

## 3. Savings Methodology

The application uses an Arithmetic Progression (AP) to calculate daily and cumulative savings.

### Daily Savings Formula

A(n) = 10 × n

Where n represents the challenge day.

### Cumulative Savings Formula

S(n) = 5 × n × (n + 1)

### Average Daily Savings

Average = Total Savings / Number of Days

Average = ₹50,500 / 100

Average daily savings = ₹505

| Day | Daily Target | Cumulative Savings |
|---|---:|---:|
| 1 | ₹10 | ₹10 |
| 2 | ₹20 | ₹30 |
| 3 | ₹30 | ₹60 |
| 10 | ₹100 | ₹550 |
| 25 | ₹250 | ₹3,250 |
| 50 | ₹500 | ₹12,750 |
| 75 | ₹750 | ₹28,500 |
| 100 | ₹1,000 | ₹50,500 |

**Total savings goal: ₹50,500**

## 4. Application Features

- 100-day savings challenge.
- Daily savings targets and completion tracking.
- Saved, missed, today and upcoming day statuses.
- Custom challenge start date.
- Savings history and streak tracking.
- Planned versus actual cumulative savings charts.
- Milestones and achievements.
- Google account authentication.
- Independent savings profiles for multiple users.
- Firebase cloud synchronization.
- Offline demo functionality.
- Challenge reset with confirmation.

## 5. User Interface and Animations

The application features a futuristic Metaverse Liquid Glass interface.

- Dark purple and black theme.
- Neon cyan, purple and pink gradients.
- Transparent glass cards.
- Floating 3D-style savings orb.
- Animated orbital rings.
- Coin and particle celebration effects.
- Smooth screen transitions.
- Responsive mobile layouts.
- Resolution-independent vector graphics.

## 6. Tools and Technologies Used

| Technology | Purpose |
|---|---|
| Java | Native Android application logic |
| HTML5 | User interface structure |
| CSS3 | Liquid Glass styling and animations |
| JavaScript | Savings calculations and interactive functionality |
| Android WebView | Rendering the application interface |
| Firebase Authentication | Secure Google account authentication |
| Cloud Firestore | Individual user savings records |
| Android Credential Manager | Google sign-in integration |
| Android Studio | Android development and APK compilation |
| VS Code | Source code development and editing |
| Gradle 8.9 | Build automation |
| Android Gradle Plugin 8.7.3 | Android project compilation |
| JDK 17 | Java development environment |
| Android SDK 35 | Android platform development tools |
| Git and GitHub | Version control and source code management |

## 7. Application Architecture

The application uses a Java Android WebView architecture integrated with Firebase.

User Interface → JavaScript Savings Logic → Android Native Layer → Firebase Authentication → Cloud Firestore

Each authenticated user's savings records are stored separately using their unique Firebase Authentication UID.

Database path:

`users/{Firebase Auth UID}`

Firestore security rules must restrict access to the authenticated account owner.

## 8. Security and Privacy

- Google authentication without requesting Gmail passwords.
- Independent savings records for each user.
- Owner-only Firestore access rules.
- No access to Gmail messages, contacts or SMS.
- No bank account access or financial transactions.
- No unnecessary collection of personal information.
- Local demo records remain separate from authenticated cloud records.

The application must undergo security testing before public distribution. Live authentication and database security depend on correct Firebase configuration.

## 9. Installation and Build Requirements

- Android Studio or VS Code with Android build tools.
- JDK 17.
- Android SDK Platform 35.
- Gradle 8.9.
- Firebase project for Google authentication and cloud synchronization.

### Firebase Configuration

1. Create a Firebase project.
2. Register the Android package `com.ncb.savings`.
3. Register the signing certificate SHA-1 and SHA-256 fingerprints.
4. Enable Google authentication.
5. Download `google-services.json`.
6. Place the configuration file inside the `app/` directory.
7. Create a Cloud Firestore database.
8. Publish the supplied owner-only Firestore security rules.
9. Sync Gradle and test authentication on an Android device.

### Generate APK

Open the project root in Android Studio and select the Build APK option.

Alternatively, with Gradle installed, execute:

`gradle :app:assembleDebug`

APK output location:

`app/build/outputs/apk/debug/app-debug.apk`

For public distribution, generate a signed release APK and securely maintain the signing key.

## 10. Future Enhancements

- Daily savings reminder notifications.
- Custom savings amounts and challenge durations.
- Multiple savings challenges.
- Monthly and yearly savings reports.
- Exportable savings statements.
- Additional themes and animations.
- Multilingual support.

## 11. Current Development Status

The source project and interactive interface have been prepared. APK compilation, live Google authentication, cloud synchronization and device-level security verification must be completed before distribution.

Daily reminder notifications are planned but are not implemented in the current version.

## 12. Developer Information

**Developer:** Naveen CB

**Project:** NCB Savings — Next Coin Builder

**Purpose:** Helping individuals develop financial discipline and achieve their savings goals through consistent daily contributions.

© 2026 Naveen CB — NCB Savings.

**Save Today. Build Tomorrow.**