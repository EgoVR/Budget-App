import type { VercelRequest, VercelResponse } from '@vercel/node';
import { plaidClient } from '../../lib/plaidClient';
import { requireSharedSecret } from '../../lib/auth';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    res.status(405).json({ error: 'method not allowed' });
    return;
  }
  if (!requireSharedSecret(req, res)) return;

  const { public_token } = req.body ?? {};
  if (typeof public_token !== 'string' || !public_token) {
    res.status(400).json({ error: 'missing public_token' });
    return;
  }

  try {
    const response = await plaidClient.itemPublicTokenExchange({ public_token });
    // access_token goes straight back to the app, which stores it encrypted
    // on-device. This server never persists it.
    res.status(200).json({
      access_token: response.data.access_token,
      item_id: response.data.item_id,
    });
  } catch (err: any) {
    console.error('exchange-public-token failed', err?.response?.data ?? err);
    res.status(502).json({ error: 'plaid_error' });
  }
}
