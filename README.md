# StudySpot

StudySpot is a native Android app for discovering places to study around Fullerton and nearby areas. It is built with Kotlin, Jetpack Compose, Room, and Google Play Services Location.


# Group Members

-Joshua Zamora

-Eliot Park

-Paul Whitby

## Problem the application solves

Study Spot provide users a simple to understand UI that can be accessed at anytime, helping individuals locate and keep track of their favorite locations to study.

## Main Features

- Create a local account and sign in with a username or email address
- Search and browse seeded study spots
- Filter results by Wi-Fi, outlets, quiet noise level, distance, and minimum rating
- Sort results by distance, rating, or name
- View venue categories, descriptions, hours, ratings, addresses, amenities, and noise levels
- View optional indoor/outdoor seating, wheelchair-accessibility, and restroom attributes
- Open a spot's address in an Android maps application
- Share spot details with Android's native share sheet
- Add, edit, and delete study spots stored on the device
- Save and remove favorite spots
- Save private, account-specific notes about study spots
- Save personal spot ratings without publishing reviews
- Reopen recently viewed study spots from the home screen
- Use the app's local Room database without a backend or internet API
- Use screen-reader headings and descriptive personal-rating controls, with scrollable layouts for larger text

## Screens

<table>
  <tr>
    <th>Sign In</th>
    <th>Register</th>
    <th>Home</th>
    <th>Study Spots</th>
  </tr>
  <tr>
    <td align="center"><img width="180" alt="Sign in screen" src="https://github.com/user-attachments/assets/4e2ace9e-b3c7-4bad-a453-7f1c4f760a3b" /></td>
    <td align="center"><img width="180" alt="Register screen" src="https://github.com/user-attachments/assets/285f8331-97e4-42e6-a616-d84f2716e438" /></td>
    <td align="center"><img width="180" alt="Home screen" src="https://github.com/user-attachments/assets/28752978-fa90-4815-96ee-54ab2299c859" /></td>
    <td align="center"><img width="180" alt="Study spots screen" src="https://github.com/user-attachments/assets/518c1659-dfa1-4877-9859-d814d3c89d28" /></td>
  </tr>
  <tr>
    <td align="center">Sign in to an existing account</td>
    <td align="center">Create a new account</td>
    <td align="center">Access discovery, favorites, and recently viewed spots</td>
    <td align="center">Search, filter, sort, and select locations</td>
  </tr>
  <tr>
    <th>Manage Spots</th>
    <th>Details</th>
    <th>Favorites</th>
    <th></th>
  </tr>
  <tr>
    <td align="center"><img width="180" alt="Manage spots screen" src="https://github.com/user-attachments/assets/f121bd05-bb30-4990-aab2-2be216a6eb9a" /></td>
    <td align="center"><img width="180" alt="Details screen" src="https://github.com/user-attachments/assets/c48de85e-9298-4555-8bde-a30b3ff05fc1" /></td>
    <td align="center"><img width="180" alt="Favorites screen" src="https://github.com/user-attachments/assets/0b6487be-39ce-488c-af4f-5c7cd709336e" /></td>
    <td align="center"></td>
  </tr>
  <tr>
    <td align="center">Add, edit, and delete study spots</td>
    <td align="center">View amenities, keep private notes and ratings, share a spot, and open directions</td>
    <td align="center">View and remove saved locations</td>
    <td></td>
  </tr>
</table>

## Technology

- Kotlin
- Jetpack Compose and Material 3
- Navigation Compose
- Room database
- AndroidX Lifecycle and ViewModel
- Google Play Services Location
- JUnit for unit tests
- Espresso and Compose UI testing dependencies

## Requirements

- Android Studio with the Android SDK
- Android SDK 37
- A device or emulator running Android 10 (API 29) or newer
- Location services and app location permission for distance-based sorting

The project includes the Gradle 9.6 wrapper, so a separate Gradle installation is not required.

## Run the app

1. Clone the repository.
2. Open the project in Android Studio.
3. Allow Gradle to download and configure the dependencies.
4. Connect a device or start an Android emulator.
5. Select the `app` configuration and run it.

From Windows Command Prompt or PowerShell, the app can also be built with:

```powershell
.\gradlew.bat assembleDebug
```

The debug APK is written to:

```text
app\build\outputs\apk\debug\app-debug.apk
```

Install it on a connected device with:

```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Location permission

Opening the study-spots screen requests fine and coarse location permission. When permission or location data is unavailable, the app falls back to sorting spots alphabetically. The app continues to work without location access.

Map directions use Android's external `geo:` intent, so a compatible maps application must be installed.

## Accounts and local data

The app stores accounts and study spots in the local Room database `studyspot.db`.

- Passwords are stored as salted PBKDF2 hashes, not plaintext
- Account data and favorites remain on the device
- Favorites, notes, ratings, and recent history are private to each local account
- Users can edit their local profile, change their password, and delete their account
- Users can export and import local spot data and account-specific favorites, notes, ratings, and recent history
- Backups never include account credentials or password hashes; importing merges data without deleting existing records
- Local account and study-spot data are excluded from Android cloud backup and device transfer
- Accounts do not sync across devices
- There is no cloud authentication or account server
- The database and sample study spots are created automatically on first launch
- Sample venue hours, ratings, and review counts are illustrative and are not live or verified data
- Sample venue attributes are illustrative and unverified; unknown values are left blank
- Room migrations preserve compatible data across supported schema upgrades

Use **Profile > Local data backup** to create or restore a JSON backup through Android's file picker. Keep exported files somewhere private if they contain personal notes.

The local account implementation is intended for this application, demonstrations, and development. It should not be treated as a production authentication security boundary.

## Tests

GitHub Actions runs the unit tests, compiles Android instrumentation tests, and builds the debug app on pushes and pull requests.

Run all local unit tests:

```powershell
.\gradlew.bat test
```

Run a single unit-test class, for example:

```powershell
.\gradlew.bat testDebugUnitTest --tests com.cpsc411a.projectapp.StudySpotFilterTest
.\gradlew.bat testDebugUnitTest --tests com.cpsc411a.projectapp.PasswordHasherTest
```

Instrumented tests require a connected device or running emulator:

```powershell
.\gradlew.bat connectedAndroidTest
```
