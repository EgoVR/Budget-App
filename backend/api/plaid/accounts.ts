import type { VercelRequest, VercelResponse } from '@vercel/node';
import { plaidClient } from '../../lib/plaidClient';
import { requireSharedSecret } from '../../lib/auth';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    res.status(405).json({ error: 'method not allowed' });
    return;
  }
  if (!requireSharedSecret(req, res)) return;

  const { access_token } = req.body ?? {};
  if (typeof access_token !== 'string' || !access_token) {
    res.status(400).json({ error: 'missing access_token' });
    return;
  }

  try {
    const response = await plaidClient.accountsGet({ access_token });
    res.status(200).json({ accounts: response.data.accounts });
  } catch (err: any) {
    console.error('accounts failed', err?.response?.data ?? err);
    res.status(502).json({ error: 'plaid_error' });
  }
}
