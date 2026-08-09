# Budget App

Personal budgeting app for Android: tracks income/spending, live dashboard stats,
category budgets, savings goals, spending trends, and automatic bank sync via Plaid.

```
/backend   Stateless Vercel serverless proxy — brokers Plaid API calls, stores no data
/android   Kotlin + Jetpack Compose app — all data lives locally on-device (Room)
```

## Status

**Phases 1-4 are done and build-verified** (`assembleDebug` succeeds end-to-end on-device,
via `android/gradlew`-equivalent direct Gradle invocation with JDK 21 — see below):

- Room database with Account/Transaction/Category/CategoryBudget/SavingsGoal entities
- Dashboard: live income/expense/net totals and category budget progress bars, all
  reactive via Kotlin Flow — no manual refresh
- Manual transaction entry, transaction list with delete, category management
  with per-category monthly budgets
- Backend's 4 Plaid proxy endpoints, verified end-to-end against real Plaid sandbox
  — zero npm audit vulnerabilities
- Plaid Link screen + sync pipeline (`data/repository/PlaidSyncRepository.kt`) —
  accounts and cursor-paginated transactions merge into Room, auto-creating
  categories from Plaid's taxonomy; manual "sync now" button on the dashboard
- Savings goals screen (`ui/goals/`) with target date, progress tracking
- Spending trend charts (`ui/stats/`, via Vico): weekly spending bar chart + this
  month's category breakdown
- Background sync every 3 hours via WorkManager (`work/SyncWorker.kt`), no-ops until
  a bank is linked
- Budget threshold notifications (80%/100% of a category's monthly limit), deduped
  per category/month so they don't repeat every sync cycle
- Biometric/device-credential app lock (`ui/lock/AppLockGate.kt`) — skipped
  automatically if the device has no biometric or PIN/pattern enrolled at all

**OAuth-based bank institutions are wired up**: `create-link-token` passes
`android_package_name` (Android's alternative to `redirect_uri`), verified against
Plaid sandbox — Plaid rejected it until `com.rgeovany.budgetapp` was added to
"Allowed Android package names" in the Plaid Dashboard, then accepted it. No Android
manifest changes were needed — the Plaid SDK's own bundled manifest already declares
a `plaid://` redirect-handling activity internally. Not yet confirmed: the actual
on-device click-through with a real OAuth-simulating sandbox institution (Plaid's
headless sandbox endpoints bypass the browser/OAuth redirect entirely, so this can
only be verified by tapping through Link in the app).

**Backend is deployed to Vercel production**: `https://backend-mu-one-61.vercel.app`,
verified live (link token creation succeeds with the shared secret, and is correctly
rejected with 401 without it). All 4 env vars (`PLAID_CLIENT_ID`, `PLAID_SECRET`,
`PLAID_ENV=sandbox`, `APP_SHARED_SECRET`) are set on the Vercel project.
`android/local.properties`'s `BACKEND_BASE_URL` now points there instead of local
dev — which also incidentally fixes a latent bug, since Android blocks cleartext
HTTP by default and the old `http://10.0.2.2:3000/` dev URL had no cleartext
exception configured.

**Not built**: spending-trend charts don't yet include an income view or
multi-month comparison; no "unusual transaction" detection (only category-budget
thresholds); no settings screen to tune notification thresholds or sync interval;
Plaid production access hasn't been requested yet (still on `PLAID_ENV=sandbox`,
both locally and on the deployed backend).

## Getting the app running

1. Open the `android/` folder in Android Studio, let Gradle sync (pinned to 8.14.5
   in `gradle/wrapper/gradle-wrapper.properties` — set the Gradle JDK to a real JDK
   21 under **Settings → Build Tools → Gradle** if your bundled IDE runtime is newer,
   e.g. JDK 25, which Gradle 8.x can't run on).
2. `android/local.properties` already has `BACKEND_SHARED_SECRET` matching
   `backend/.env`, and `BACKEND_BASE_URL` pointed at the deployed backend
   (`https://backend-mu-one-61.vercel.app/`) — no local server needed to run the app.
3. Run on an emulator or device (API 26+). Manual transaction entry, goals, and
   stats all work offline; tap the bank icon on the dashboard for Plaid Link.

## Backend

Deployed to Vercel production (see above). See [backend/README.md](backend/README.md)
for full setup, or to run it locally instead:
```bash
cd backend
npm install
npm run dev   # runs `vercel dev`, needs the Vercel CLI + `vercel login` once
```
Redeploy after backend changes with `vercel deploy --prod` (needs a token from
[vercel.com/account/tokens](https://vercel.com/account/tokens) — see `.vercel-token`,
gitignored, not checked in).

## Next step

Request Plaid production access (a compliance questionnaire in the Plaid Dashboard —
the slowest-moving piece, worth starting whenever). Smaller items for later: a
settings screen, unusual-transaction detection, multi-month chart views.
