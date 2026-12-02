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
  automatically if the device has no biometric or PIN/pattern enrolled at all,
  and toggleable in Settings
- Settings screen (`ui/settings/`): configurable budget alert threshold, sync
  interval (reschedules the WorkManager job live), unusual-transaction dollar
  threshold, biometric lock toggle, and an "unlink bank account" action
- Unusual-transaction notifications: a separate channel from budget alerts, fires
  when a single newly-synced expense meets the configurable threshold (default $500)
- Income vs. expense chart (last 6 months, grouped columns) alongside the existing
  weekly trend and category breakdown on the Stats screen

**OAuth-based bank institutions are wired up and confirmed working**: `create-link-token`
passes `android_package_name` (Android's alternative to `redirect_uri`); no Android
manifest changes were needed since the Plaid SDK's own bundled manifest already
declares a `plaid://` redirect-handling activity internally. Confirmed end-to-end
with a real linked USAA account and credit card.

**Backend is deployed to Vercel production**: `https://backend-mu-one-61.vercel.app`,
verified live (link token creation succeeds with the shared secret, and is correctly
rejected with 401 without it). All 4 env vars are set on the Vercel project.
`android/local.properties`'s `BACKEND_BASE_URL` points there instead of local dev —
which also incidentally fixes a latent bug, since Android blocks cleartext HTTP by
default and the old `http://10.0.2.2:3000/` dev URL had no cleartext exception
configured.

**Using real (production) Plaid data, not sandbox**: approved for Plaid's Trial
plan (free, up to 10 linked accounts, no expiration — see
[what is the Trial plan?](https://support.plaid.com/hc/en-us/articles/39994173227159-What-is-the-Plaid-Trial-plan)).
`PLAID_SECRET`/`PLAID_ENV=production` are set both locally and on the deployed
backend; verified live — the deployed endpoint returns real `link-production-...`
tokens now, not `link-sandbox-...`. This means Plaid Link in the app now connects
to your actual bank accounts, not fake test data.

**QoL polish**:
- Theme toggle (Light/Dark/System) in Settings — previously only followed the
  system-wide setting; now reactive across the whole app via a `SettingsStore`
  `Flow` even though the theme is applied at the root, above any single screen
- Delete confirmation dialogs on transactions, categories, and goals (previously
  instant, no undo)
- Transaction editing: tap any transaction to edit it. Manual entries are fully
  editable; Plaid-synced transactions allow recategorizing only (amount/date/
  description come from the bank)
- Search + category filter on the Transactions list

**Account visibility** (`ui/accounts/`): each linked account can be hidden (excluded
from dashboard totals, budgets, charts, and the transaction list) or permanently
deleted, cascading to its transactions. Added after discovering that relinking the
same bank creates duplicate accounts with duplicate transaction feeds — Plaid itself
doesn't dedupe across separate link sessions, so this is the cleanup mechanism.
Required a Room migration (`v1 → v2`, `data/local/Migrations.kt`) adding `isHidden`/
`mask` columns to `accounts` — verified safe against the real on-device database
(pulled via `adb ... run-as`, confirmed no data loss, before *and* after the
migration) since this now holds real linked-bank data, not disposable dev data.

**Dashboard**: now shows a per-account balance list (tap "Manage" to reach the
Accounts screen), card-based visual polish, and re-tapping the Dashboard tab while
already on it scrolls back to top instead of no-op'ing.

**Budget pacing insights**: the dashboard shows up to 3 "at this rate you'll be $X
over budget by month-end" cards (`util/BudgetPacing.kt`), projecting each category's
spend from days-elapsed-in-month; the same message is appended to budget-threshold
notifications. Needs at least 3 days into the month before projecting (too noisy
before that).

**Date-range filter on Transactions** (`ui/transactions/TransactionsScreen.kt`):
chips for All/This month/Last 3 months/This year, alongside the existing search +
category filter.

**Merchant rules — category memory and nicknames, now substring-based**
(`data/local/dao/MerchantOverrideDao.kt`, `data/local/entity/MerchantOverride.kt`):
editing a Plaid transaction's category or setting a nickname (e.g. "Steam" instead
of "STEAM GAMES 425-952-0400 WA") creates a reusable rule keyed by a **match text**
substring you choose (e.g. "steam", "amazon") rather than the transaction's exact
raw name — any transaction whose bank name/description *contains* that text matches,
so one rule catches every real-world descriptor variant from the same vendor
("AMAZON.COM*A1B2C3", "AMAZON MKTPLACE PMTS", ...). The edit screen shows a live
"matches N transactions" count as you type the match text, and the category applies
retroactively to every match immediately, with both the category and nickname
remembered for future syncs too. Genuinely different abbreviations for the same
merchant (e.g. "AMZN" vs "AMAZON") don't share a substring, so they need their own
separate rule pointing at the same category/nickname. No schema migration was needed
— the existing `merchant_overrides` table's key column is reinterpreted, not renamed.

**Categories are now editable**: rename a category in place, or merge one into
another (its transactions, merchant rules, and any month it had a budget for but
the target didn't move over; the source category is then deleted). Both are in the
3-dot menu on each row in `ui/categories/CategoriesScreen.kt`, alongside the
existing set-budget and delete actions.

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

**Installing on a physical device** (outside Android Studio): enable Developer
Options + USB debugging on the phone, connect via USB, approve the debugging
prompt, then:
```bash
./gradlew assembleDebug   # or the direct Gradle invocation above
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
`-r` updates in place — your linked bank connection and local data survive.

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

Everything from the original build-out plan, a QoL pass, and account visibility
management is done — confirmed working on a real physical device with real linked
bank accounts (USAA, American Express). Under consideration for later: recurring
transaction/subscription detection, a net-worth-over-time chart. Nothing
outstanding except full Production Plaid access, only needed if you ever exceed
the Trial plan's 10-linked-account cap.
