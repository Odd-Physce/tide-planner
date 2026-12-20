# TIDE Supabase & Google Sign-In Guide

> **TIDE is strictly offline-first.** Signing in is 100% optional, never required, and never blocks local planning.

## 1. Local Configuration (`local.properties`)
Copy `local.properties.example` to `local.properties` (already git-ignored):
```properties
SUPABASE_URL=https://srplhguqocmpabromiom.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
GOOGLE_WEB_CLIENT_ID=your-web-client-id.apps.googleusercontent.com
```
Gradle reads these into `BuildConfig` and **fails clearly** if any value is missing or if a `service_role` key is accidentally placed in `local.properties`.

## 2. Why `GOOGLE_WEB_CLIENT_ID` is `serverClientId`
Android Credential Manager (`GetGoogleIdOption`) mints an ID token whose `aud` (audience) claim equals `serverClientId`. Supabase Auth verifies that `aud` against the **Web OAuth Client ID** configured in the Supabase dashboard. Your **Android OAuth Client ID** is NOT used in code — it only needs your package name (`com.tide.app`) and SHA-1 fingerprints registered in Google Cloud Console.

## 3. Google Cloud Console Setup
1. Create an **OAuth Consent Screen** (External or Internal) with `email`, `profile`, and `openid` scopes.
2. Under **Credentials → OAuth 2.0 Client IDs**:
   - **Web application**: copy its client ID to `GOOGLE_WEB_CLIENT_ID` AND paste it into Supabase Dashboard → Authentication → Providers → Google.
   - **Android**: set package name `com.tide.app` and add:
     - Your **debug SHA-1**: `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`
     - Your **release keystore SHA-1**
     - Your **Google Play App Signing SHA-1** (from Play Console → Setup → App integrity)

## 4. Supabase Dashboard & RLS
- Run [20260101000000_create_profiles.sql](supabase/migrations/20260101000000_create_profiles.sql) once in the Supabase **SQL Editor** (or via `supabase db push`) to create `public.profiles` (`id`, `display_name`, `avatar_url`, `updated_at`), enable **Row Level Security**, add `select`/`insert`/`update`/`delete` policies (`auth.uid() = id`), and install the `on_auth_user_created` and `set_profiles_updated_at` triggers.
- Under **Authentication → Providers → Google**: enable Google and paste the **Web** Client ID & Secret from Google Cloud Console. Leave **"Skip nonce checks"** = **OFF** (TIDE sends the SHA-256 hashed nonce to Google and the raw nonce to Supabase!).

## 5. Security Rules
- **NEVER ship `service_role` in the Android app.** It belongs ONLY on the server (Edge Function runtime).
- Sessions are encrypted at rest via `EncryptedSessionStorage` using **Android Keystore AES-256-GCM** (`noBackupFilesDir`, IO dispatcher).
- Tokens and email addresses are never logged.

## 6. Deploying the `delete-account` Edge Function
Source: [index.ts](supabase/functions/delete-account/index.ts).
```bash
supabase login
supabase link --project-ref srplhguqocmpabromiom
supabase functions deploy delete-account --no-verify-jwt
```
`SUPABASE_URL`, `SUPABASE_ANON_KEY`, and `SUPABASE_SERVICE_ROLE_KEY` are auto-injected by the Supabase Edge Functions runtime (no manual `supabase secrets set` needed for `SUPABASE_*` variables). The function validates the caller's JWT via `userClient.auth.getUser()`, deletes `public.profiles` rows for that user, and calls `adminClient.auth.admin.deleteUser(userId)`. Local Room data on the device is never erased.

## 7. Future Sync (`SyncRepository`)
Full task/note sync is intentionally excluded from this release. All local repositories already separate concerns cleanly, and [SyncRepository](app/src/main/kotlin/com/tide/app/data/repository/Repositories.kt) provides the boundary (`state`, `isAvailable`, `syncNow()`) implemented by `LocalOnlySyncRepository` until a future sync pass opts in.
