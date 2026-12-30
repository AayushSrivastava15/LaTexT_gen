import { firebaseAuth } from '@/lib/firebase/config';

export class UnauthorizedError extends Error {
  constructor(message = 'Authentication required') {
    super(message);
    this.name = 'UnauthorizedError';
  }
}

export async function getCurrentIdToken(forceRefresh = false): Promise<string | null> {
  const user = firebaseAuth?.currentUser;
  if (!user) return null;
  try {
    return await user.getIdToken(forceRefresh);
  } catch {
    return null;
  }
}

/**
 * Fetch wrapper that attaches Firebase ID Token via Authorization: Bearer header
 * and retries once with a forced token refresh on HTTP 401.
 */
export async function authFetch(input: RequestInfo | URL, init: RequestInit = {}): Promise<Response> {
  const buildHeaders = (token: string | null): Headers => {
    const headers = new Headers(init.headers);
    if (token) {
      headers.set('Authorization', `Bearer ${token}`);
    }
    return headers;
  };

  let token = await getCurrentIdToken(false);
  let response = await fetch(input, {
    ...init,
    headers: buildHeaders(token),
  });

  if (response.status === 401 && firebaseAuth?.currentUser) {
    token = await getCurrentIdToken(true);
    response = await fetch(input, {
      ...init,
      headers: buildHeaders(token),
    });
  }

  return response;
}
