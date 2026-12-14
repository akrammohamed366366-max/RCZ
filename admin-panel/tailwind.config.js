/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        'brand-blue': '#4E8EF7',
        'premium-violet': '#8B5CF6',
        'success-green': '#22C55E',
        'streak-orange': '#F97316',
        'coin-gold': '#EAB308',
        'danger-red': '#EF4444',
        'dark-bg': '#0F0F14',
        'dark-surface': '#161822',
        'light-bg': '#F8F9FC',
      },
      fontFamily: {
        sans: ['"IBM Plex Sans Arabic"', '"Instrument Sans"', 'sans-serif'],
        display: ['"Afacad Flux"', '"IBM Plex Sans Arabic"', 'sans-serif'],
      },
    },
  },
  plugins: [],
};
