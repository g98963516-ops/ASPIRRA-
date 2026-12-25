# Security Architecture — ASPIRRA

## Authentication & Secret Boundaries
- **No plaintext passwords** are ever stored in Room, DataStore, or logs.
- **No `service_role` key** is ever referenced, bundled, or requested in the Android client.
- Only the public/publishable `SUPABASE_ANON_KEY` and `SUPABASE_URL` are read via `BuildConfig` (injected through AI Studio Secrets / `.env`).
- All network calls use HTTPS (`https://` enforced before Retrofit initializes).
- Link URLs saved in Notes & Resources are restricted to `http://` or `https://` schemes.

## Row Level Security (RLS)
Every user-owned PostgreSQL table in `supabase/migrations/001_initial_schema.sql` enables RLS with strict `auth.uid() = user_id` (or `auth.uid() = id` on `profiles`) policies for `SELECT`, `INSERT`, `UPDATE`, and `DELETE`.

Client-controlled admin or moderator flags are never trusted: `review_submissions` prevents users from inserting rows with `approved_by_moderator = true`.

## Data Minimization & Privacy
- Registration collects only display name, email, and password.
- No phone number, home address, or date of birth is requested.
- Test records and personal journals are private by default (`is_private = true`).
- Users can export their records as JSON or delete their local profile and records permanently from Settings.
- All Room DAO queries use parameterized bindings and scope records by `userId`.
