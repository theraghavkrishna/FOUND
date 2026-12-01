import type { Config } from 'tailwindcss';

const config: Config = {
  content: [
    './src/pages/**/*.{js,ts,jsx,tsx,mdx}',
    './src/components/**/*.{js,ts,jsx,tsx,mdx}',
    './src/app/**/*.{js,ts,jsx,tsx,mdx}',
  ],
  theme: {
    extend: {
      colors: {
        porcelain: {
          DEFAULT: '#F4F0E8',
          elevated: '#FAF8F3',
          border: '#E2DBCD',
        },
        carbon: {
          DEFAULT: '#191817',
          elevated: '#23211F',
          muted: '#5E5A55',
        },
        signal: {
          DEFAULT: '#C65D32',
          hover: '#B24F26',
        },
        safe: {
          DEFAULT: '#1D8A56',
          bright: '#34D38B',
        },
      },
      fontFamily: {
        sans: ['var(--font-sans)', 'system-ui', 'sans-serif'],
        serif: ['var(--font-serif)', 'Georgia', 'serif'],
        mono: ['var(--font-mono)', 'monospace'],
      },
    },
  },
  plugins: [],
};

export default config;
