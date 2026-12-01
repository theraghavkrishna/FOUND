import type { Metadata } from 'next';
import './globals.css';

export const metadata: Metadata = {
  title: 'FOUND — Your earbuds. Always accounted for.',
  description:
    'Native Android earbud accountability and recovery. Know before you leave an earbud or charging case behind, remember where it was last detected, and find it when it matters.',
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en">
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="anonymous" />
        <link
          href="https://fonts.googleapis.com/css2?family=Instrument+Serif:ital@0;1&family=JetBrains+Mono:wght@400;500;600&family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap"
          rel="stylesheet"
        />
      </head>
      <body className="min-h-screen bg-porcelain text-carbon antialiased selection:bg-signal/20 selection:text-carbon">
        {children}
      </body>
    </html>
  );
}
