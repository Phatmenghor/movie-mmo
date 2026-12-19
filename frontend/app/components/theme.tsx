'use client';
import { Moon, Sun } from 'lucide-react';
import { useEffect, useState } from 'react';

export default function Theme() {
  const [dark, setDark] = useState(true);
  useEffect(() => { setDark(document.documentElement.classList.contains('dark')); }, []);
  return <button className="icon-button" type="button" aria-label={dark ? 'Use light theme' : 'Use dark theme'} onClick={() => {
    document.documentElement.classList.toggle('dark', !dark);
    localStorage.setItem('movie-theme', dark ? 'light' : 'dark');
    setDark(!dark);
  }}>{dark ? <Sun size={18} /> : <Moon size={18} />}</button>;
}
