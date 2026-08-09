import type { VercelRequest, VercelResponse } from '@vercel/node';

/**
 * Single-user app: instead of full OAuth, every request must carry the shared
 * secret both sides were configured with. Rejects anything else so a leaked
 * URL can't be used to burn the Plaid quota or probe the proxy.
 */
export function requireSharedSecret(req: VercelRequest, res: VercelResponse): boolean {
  const expected = process.env.APP_SHARED_SECRET;
  const header = req.headers.authorization;
  const provided = header?.startsWith('Bearer ') ? header.slice(7) : undefined;

  if (!expected || !provided || provided !== expected) {
    res.status(401).json({ error: 'unauthorized' });
    return false;
  }
  return true;
}
