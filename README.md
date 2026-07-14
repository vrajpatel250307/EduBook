# EduBook 📚

> A modern Android e-learning app for reading and managing educational books — built with Jetpack Compose, Hilt, and Firebase.

[![Android](https://img.shields.io/badge/Platform-Android-green?logo=android)](https://android.com)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple?logo=kotlin)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue?logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![Firebase](https://img.shields.io/badge/Backend-Firebase-orange?logo=firebase)](https://firebase.google.com)
[![License](https://img.shields.io/badge/License-MIT-lightgrey)](LICENSE)

---

## Features

- 🔐 **Authentication** — Register and sign in securely with Firebase Authentication (Email/Password)
- 📖 **Book Catalog** — Browse a curated catalog of educational books with cover images, descriptions, and categories
- 📥 **Offline Reading** — Download books to read without an internet connection using WorkManager
- 📄 **PDF Reader** — Built-in reader with page tracking and reading progress saved to Firestore
- 🤖 **AI Assistant** — Ask questions about the book you're reading powered by the Claude API
- 📊 **Reading Progress** — Track your progress across all books, synced to the cloud
- ❤️ **Favorites & Library** — Save books to your personal library and mark favorites
- 🛠️ **Admin Panel** — In-app admin screen (for authorized users) to manage the book catalog directly
- 🎨 **Modern UI** — Clean, dark-mode-friendly design built entirely with Jetpack Compose

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Clean Architecture |
| DI | Hilt |
| Authentication | Firebase Authentication |
| Database | Firebase Firestore |
| File Storage | Google Drive (public share links) |
| Background Work | WorkManager |
| Async | Kotlin Coroutines + Flow |
| Navigation | Compose Navigation |
| PDF Rendering | Android PDF Viewer |

---

## Architecture

```
app/
├── data/
│   ├── repository/       # AuthRepository, BooksRepository, LibraryRepository, DownloadRepository
│   └── model/            # Book, LibraryEntry, User data classes
├── di/                   # Hilt modules (FirebaseModule, AppModule, WorkManagerModule)
├── ui/
│   ├── auth/             # Login, Register screens + ViewModels
│   ├── home/             # Home screen + ViewModel
│   ├── book/             # BookDetail screen + ViewModel
│   ├── reader/           # PDF Reader screen + ViewModel + AI Assistant sheet
│   ├── library/          # Offline library screen + ViewModel
│   ├── profile/          # Profile screen + ViewModel
│   └── admin/            # Admin panel (book management) + ViewModel
└── worker/               # DownloadWorker (WorkManager)
```

---

## Firestore Schema

```
users/{uid}
  ├── fullName, email, createdAt, photoUrl, isAdmin
  └── library/{bookId}
        ├── addedAt, downloadStatus
        ├── lastReadPage, totalPages, progressPercent
        └── lastOpenedAt, isFavorite

books/{bookId}
  ├── title, author, description, category
  ├── coverUrl, driveFileId
  └── pageCount, language, addedAt
```

---

## Getting Started

### Prerequisites
- Android Studio Hedgehog or later
- JDK 17
- A Firebase project with Authentication and Firestore enabled

### Setup

1. **Clone the repo**
   ```bash
   git clone https://github.com/vrajpatel250307/EduBook.git
   cd EduBook
   ```

2. **Firebase setup**
   - Go to [Firebase Console](https://console.firebase.google.com)
   - Create a new project (or use an existing one)
   - Add an Android app with package name `com.vraj.edubook`
   - Download `google-services.json` and place it in the `app/` folder
   - Enable **Email/Password** authentication
   - Create a **Firestore database** in production mode
   - Apply the security rules from [`firestore.rules`](firestore.rules) if included

3. **Build and run**
   - Open the project in Android Studio
   - Sync Gradle
   - Run on an emulator or physical device (API 26+)

> ⚠️ `google-services.json` is intentionally excluded from this repo for security. You must add your own to build the project.

---

## Book Storage

Book PDFs are hosted on Google Drive with public "anyone with the link" access. Each book document in Firestore contains a `driveFileId` field. The app constructs the download URL as:

```
https://drive.google.com/uc?export=download&id={driveFileId}
```

To add a new book, upload the PDF to Google Drive (set sharing to "Anyone with the link"), copy the file ID from the share URL, and create a new document in the `books` Firestore collection via the Firebase Console or the in-app admin panel.

---

## Admin Panel

Users with `isAdmin: true` on their Firestore user document have access to an in-app admin panel (visible on the Profile screen). From there, admins can add, edit, and manage books in the catalog without needing to use the Firebase Console directly.

---

## Contributing

This project is currently in active development. Feel free to open issues or submit pull requests. For major changes, please open an issue first to discuss what you'd like to change.

---

## License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

## Author

**Vraj Patel**
- GitHub: [@vrajpatel250307](https://github.com/vrajpatel250307)
