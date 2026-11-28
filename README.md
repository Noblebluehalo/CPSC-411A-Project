# StudySpot

StudySpot is an Android app built with Kotlin and Jetpack Compose to help students and remote workers find local places to study.

## Features

- Browse and search study spots, with Wi-Fi, outlet, noise, and sorting filters.
- View spot amenities and open directions.
- Save favorite spots locally and access them offline.
- Register with a name, username, email, and password; sign in with username or email.

## Accounts and data

Accounts and study spots are stored locally in the Room database on the device. Passwords are stored as salted PBKDF2 hashes, not plaintext. Sign-in is a local app feature: accounts do not sync across devices and are not backed by a cloud authentication service. This local account flow is suitable for development and demos, not as a security boundary for a production service.

The database is created automatically when the app launches. Room migrations preserve existing study-spot data as the schema changes.
