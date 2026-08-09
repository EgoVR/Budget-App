import type { VercelRequest, VercelResponse } from '@vercel/node';
import { plaidClient } from '../../lib/plaidClient';
import { requireSharedSecret } from '../../lib/auth';

export default async function handler(req: VercelRequest, res: VercelResponse) {
  if (req.method !== 'POST') {
    res.status(405).json({ error: 'method not allowed' });
    return;
  }
  if (!requireSharedSecret(req, res)) return;

  const { access_token, cursor } = req.body ?? {};
  if (typeof access_token !== 'string' || !access_token) {
    res.status(400).json({ error: 'missing access_token' });
    return;
  }

  try {
    // The app loops this endpoint (advancing cursor) until has_more is false,
    // same pattern as Plaid's own /transactions/sync recommendation.
    const response = await plaidClient.transactionsSync({
      access_token,
      cursor: typeof cursor === 'string' && cursor ? cursor : undefined,
    });

    res.status(200).json({
      added: response.data.added,
      modified: response.data.modified,
      removed: response.data.removed,
      next_cursor: response.data.next_cursor,
      has_more: response.data.has_more,
    });
  } catch (err: any) {
    console.error('sync-transactions failed', err?.response?.data ?? err);
    res.status(502).json({ error: 'plaid_error' });
  }
}
