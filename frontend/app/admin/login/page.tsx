'use client';
import { useRouter } from 'next/navigation';
import { useState, type FormEvent } from 'react';
import { request, tokenKey } from '../client';

export default function Login() {
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  async function signIn(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setError('');
    const fields = new FormData(event.currentTarget);
    try {
      const session = await request<{ token: string }>('/api/auth/login', { method: 'POST', body: JSON.stringify(Object.fromEntries(fields)) });
      sessionStorage.setItem(tokenKey, session.token);
      router.replace('/admin');
    } catch (problem) {
      setError((problem as Error).message);
    } finally {
      setBusy(false);
    }
  }
  return <section className="panel login"><h1>Admin sign in</h1>
    <form className="stack" onSubmit={signIn}>
      <label>Email<input autoComplete="username" name="email" type="email" required /></label>
      <label>Password<input autoComplete="current-password" name="password" type="password" required /></label>
      {error && <p className="danger" role="alert">{error}</p>}
      <button className="btn primary" disabled={busy}>{busy ? 'Signing in…' : 'Sign in'}</button>
    </form></section>;
}
