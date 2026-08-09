import type { VercelRequest, VercelResponse } from '@vercel/node';
import { CountryCode, Products } from 'plaid';
import { plaidClient } from '../../lib/plaidClient';
import { requireSharedSecret } from '../../lib/auth';

// Single-user app — no account system, so a fixed Plaid client_user_id is fine.
const CLIENT_USER_ID = 'budget-app-single-user';

// Must match applicationId in android/app/build.gradle.kts, and must be added
// to "Allowed Android package names" in the Plaid Dashboard. Android uses this
// instead of redirect_uri — Plaid derives the OAuth redirect from it automatically.
const ANDROID_PACKAGE_NAME = 'com.rgeovany.budgetapp';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    res.status(405).json({ error: 'method not allowed' });
    return;
  }
  if (!requireSharedSecret(req, res)) return;

  try {
    const response = await plaidClient.linkTokenCreate({
      user: { client_user_id: CLIENT_USER_ID },
      client_name: 'Budget App',
      products: [Products.Transactions],
      country_codes: [CountryCode.Us],
      language: 'en',
      android_package_name: ANDROID_PACKAGE_NAME,
    });
    res.status(200).json({ link_token: response.data.link_token });
  } catch (err: any) {
    console.error('create-link-token failed', err?.response?.data ?? err);
    res.status(502).json({ error: 'plaid_error' });
  }
}
