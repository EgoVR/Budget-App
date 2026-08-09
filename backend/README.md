# Budget App Backend

Stateless Plaid proxy. Holds no user data — every request is forwarded to Plaid
using server-side credentials and the result is handed straight back. The
Android app persists everything locally.

## Endpoints

All require `Authorization: Bearer <APP_SHARED_SECRET>`.

- `POST /api/plaid/create-link-token` → `{ link_token }`
- `POST /api/plaid/exchange-public-token` body `{ public_token }` → `{ access_token, item_id }`
- `POST /api/plaid/sync-transactions` body `{ access_token, cursor? }` → `{ added, modified, removed, next_cursor, has_more }`
- `POST /api/plaid/accounts` body `{ access_token }` → `{ accounts }`

## Setup

1. `npm install`
2. Copy `.env.example` to `.env` and fill in:
   - `PLAID_CLIENT_ID` / `PLAID_SECRET` from https://dashboard.plaid.com/developers/keys (start in `sandbox`)
   - `APP_SHARED_SECRET` — any random 32+ char string; the Android app needs the same value
3. `npm run dev` (runs `vercel dev` locally, needs the [Vercel CLI](https://vercel.com/docs/cli) installed and `vercel login` once)
4. `npm run typecheck` to type-check without running

## Deploy

**Currently deployed** to `https://backend-mu-one-61.vercel.app` (Vercel project
`budget-app8/backend`), with all 4 env vars set on Production.

If `vercel login`'s interactive email-verification flow isn't practical (e.g. no
terminal you can complete it in), use a token instead:
1. Generate one at [vercel.com/account/tokens](https://vercel.com/account/tokens).
2. Save it to `backend/.vercel-token` (gitignored) — nowhere else, and never commit it.
3. Pass `--token="$(cat .vercel-token)"` to every `vercel` command instead of logging in.

To redeploy after changes:
```bash
vercel deploy --prod --token="$(cat .vercel-token)"
```

To add/update an env var:
```bash
printf '%s' "the-value" | vercel env add VAR_NAME production --token="$(cat .vercel-token)" --force
```

First-time setup from scratch (if starting a new Vercel project):
```bash
vercel link --token="$(cat .vercel-token)" --yes
# then add each env var as above, then deploy
```

Note the deployed URL — the Android app's `local.properties` needs it as `BACKEND_BASE_URL`.
