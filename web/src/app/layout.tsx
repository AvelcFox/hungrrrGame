import type { Metadata } from 'next';
import './globals.css';

export const metadata: Metadata = {
  title: 'CGC Arena — Турнирный портал и лига',
  description: 'Официальный турнирный портал соревновательного ядра CGC Hunger Games. Турнирные сетки, бан-лист, временные ограничения и регистрация команд.',
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="ru" className="dark h-full antialiased">
      <body className="min-h-full flex flex-col bg-slate-950 text-slate-100 selection:bg-rose-500 selection:text-white">
        {children}
      </body>
    </html>
  );
}
