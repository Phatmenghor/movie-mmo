const SESSION_MARKER = "shadowmovies-session";
let accessToken: string | undefined;

export function getToken() {
  return accessToken;
}

export function storeToken(token: string | undefined) {
  accessToken = token;
  try {
    if (token) localStorage.setItem(SESSION_MARKER, "1");
  } catch {
    // The active page still has its in-memory credential.
  }
}

export function clearToken() {
  accessToken = undefined;
  try {
    localStorage.removeItem(SESSION_MARKER);
  } catch {
    /* Storage disabled */
  }
}

export function hasAuthSession() {
  try {
    return Boolean(accessToken || localStorage.getItem(SESSION_MARKER));
  } catch {
    return Boolean(accessToken);
  }
}
