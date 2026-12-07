/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['"Noto Sans Devanagari"', '"Noto Sans"', 'system-ui', 'sans-serif'],
      },
      colors: {
        brand: {
          DEFAULT: '#4f46e5',
          soft: '#eef2ff',
        },
        accent: {
          DEFAULT: '#0d9488',
        },
      },
    },
  },
  plugins: [],
};

