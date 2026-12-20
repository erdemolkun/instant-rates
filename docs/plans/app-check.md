# Plan: accept rates requests only from the app (Firebase App Check)

Status: in progress: server done, in monitor mode; app code done, waiting for the Firebase setup · Written 2026-12-20

The rates server (`docs/server.md`) answers anyone who knows its address. A rate limit caps what
one caller can cost, but anyone can still read the rates through it. A key built into the app
wouldn't help: it can be copied out of the APK. Firebase App Check is the way to make the server
accept only requests from the genuine app on a real device.

## How it works

1. The app asks App Check for a token. On a release build, App Check asks Google Play Integrity
   whether this is the genuine app, installed from Play, on a device that passes integrity checks.
   If so, Firebase signs a short-lived token (1 hour by default). The SDK caches and refreshes it,
   so a phone needs only a few integrity checks a day.
2. The app sends the token with every request in the `X-Firebase-AppCheck` header.
3. The server checks the token's signature against Firebase's public keys, and checks that it was
   issued for this project and hasn't expired. Requests without a valid token get `401`.

## Steps

### Setup (by the owner)
`server/deploy/setup-firebase.sh`, run in Cloud Shell, does steps 1–3 except the Play Console link,
and prints the three values:

```
git clone https://github.com/erdemolkun/instant-rates.git && cd instant-rates
bash server/deploy/setup-firebase.sh instant-rates-518310 <app signing key SHA-256>
```

The steps it covers, for reference:

1. **Firebase:** in the Firebase console, add Firebase to the existing Google Cloud project
   `instant-rates-518310`.
2. **Register two Android apps** in that Firebase project:
   - `dynoapps.exchange_rates`, the release app, with the SHA-256 fingerprints of the release
     signing key. With Play App Signing, use the app signing key's fingerprint from Play Console →
     Setup → App signing, plus the upload key's.
   - `dynoapps.exchange_rates.debug`, the debug build, with the debug key's fingerprint
     (`./gradlew signingReport`).

   Then put three values in `gradle.properties`: each app's **App ID** (Project settings → Your
   apps, `1:1019368434528:android:…`) in `firebaseAppId` and `firebaseAppIdDebug`, and the
   Android **API key** (`current_key` in either app's `google-services.json`) in
   `firebaseApiKey`. None of them are secrets.
3. **Play Integrity:** in Play Console → App integrity, link the Google Cloud project. In Firebase →
   App Check, register the app with the Play Integrity provider.
4. **Debug token:** register the debug app with the Debug provider in App Check. A debug build logs
   its debug secret (logcat tag `DebugAppCheckProvider`) the first time it asks for a token; add it
   under App Check → Apps → the debug app → Manage debug tokens. The CI emulator needs a token too,
   stored as a GitHub secret; not done yet.

### App (done)
- `firebase-appcheck-playintegrity` in every build, and `firebase-appcheck-debug` in debug builds
  only. `AppCheckTokens.install` starts Firebase from the values in `gradle.properties`, not from a
  `google-services.json`, and installs the Play Integrity provider in release builds and the debug
  provider in debug builds. While the app IDs are empty, App Check stays off and no token is sent.
- Firebase starts on the first rates server request, off the main thread, not at app start.
- `AppCheckInterceptor`, on the rates server client only, adds `X-Firebase-AppCheck: <token>`. If no
  token can be had, the request goes without one, so the server decides.

### Server (done)
- Verify the token: an RS256 JWT, signed by a key from
  `https://firebaseappcheck.googleapis.com/v1/jwks`. Its `iss` is
  `https://firebaseappcheck.googleapis.com/1019368434528`, its `aud` contains
  `projects/1019368434528`, and it hasn't expired. Cache the public keys for a few hours. A JWT
  library such as Nimbus JOSE + JWT does this.
- Return `401` for a missing or invalid token on `/v1/rates`. Keep `/health` open, since only the
  deploy check and uptime monitors call it, and it is rate-limited.
- Keep the per-address rate limit as well.

### Rollout
1. **Monitor:** the server checks tokens and logs the share of valid ones, but still answers
   everyone. Release the app update.
2. **Enforce** once most active installs send valid tokens: Cloud Run logs show the share. Older app
   versions then get `401` and need the update. Firebase's App Check console shows the same share
   for Firebase services; for our own server, the logs are the measure.

## Decisions needed
- **Installs from outside Play** (e.g. an APK from GitHub Actions) fail Play Integrity, so they
  would be refused once enforced. Either accept that, or give such builds the debug provider and a
  registered debug token, which is weaker.
- **When to enforce:** right away for new installs, or after a grace period for older versions.

## Cost
App Check is free. Play Integrity's standard requests have a free daily quota (10,000 a day by
default, more on request), and with 1-hour tokens each phone uses only a few a day.
