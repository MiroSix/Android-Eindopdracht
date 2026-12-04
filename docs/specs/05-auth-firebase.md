# 05 — Authentication and Firebase

## Setup

- Firebase project with an Android app for `be.vives.optijd` (debug and release SHA-256 registered for App Check).
- `google-services.json` in `app/` is **gitignored**; the README explains how to obtain it.
- Dependencies via the Firebase BoM: `firebase-auth`, `firebase-appcheck-playintegrity`, `firebase-appcheck-debug` (debug only, `debugImplementation`).

## Firebase Authentication (email/password)

`AuthRepository` (interface + `FirebaseAuthRepository`):

```kotlin
interface AuthRepository {
    val currentUserId: Flow<String?>      // callbackFlow over FirebaseAuth.AuthStateListener
    val currentEmail: String?
    suspend fun signIn(email: String, password: String)
    suspend fun register(email: String, password: String)
    suspend fun sendPasswordReset(email: String)
    fun signOut()
}
```

- Uses `kotlinx-coroutines-play-services` `await()` on Firebase Tasks.
- Firebase exceptions are mapped to Dutch string resources in the `LoginViewModel`:
  - `FirebaseAuthInvalidCredentialsException` / `InvalidUser` → "E-mail of wachtwoord is onjuist"
  - `FirebaseAuthUserCollisionException` → "Er bestaat al een account met dit e-mailadres"
  - `FirebaseAuthWeakPasswordException` → "Wachtwoord moet minstens 6 tekens hebben"
  - `FirebaseNetworkException` → "Geen internetverbinding"
- Firebase keeps the session; a returning user goes straight to Routes, also offline.

## Authorisation

- Data is local only. Authorisation = scoping: every Route query filters on `currentUserId`; Trip Observations are reached through their Route.
- ViewModels obtain the uid from `AuthRepository`; a missing uid means the auth gate is showing Login.
- On sign-out: cancel the logging worker (06), reset the back stack to Login. Local data stays on the device.

## App Check (extra point)

In `OpTijdApplication.onCreate()` before any Firebase use:

```kotlin
Firebase.initialize(this)
Firebase.appCheck.installAppCheckProviderFactory(
    if (BuildConfig.DEBUG) DebugAppCheckProviderFactory.getInstance()
    else PlayIntegrityAppCheckProviderFactory.getInstance()
)
```

- Debug: the debug token printed in Logcat is registered in the Firebase console (README step).
- Enforcement enabled for Authentication in the Firebase console.

## Non-goals

- Google Sign-In, email verification, account deletion, Firestore.

## Acceptance criteria

- Register, log in, log out, password reset mail work against a real Firebase project.
- Wrong password shows the Dutch message; the app does not crash offline on the Login screen.
- User A never sees user B's Routes or Log on the same device.
- App Check debug provider works in debug builds; release builds use Play Integrity.
