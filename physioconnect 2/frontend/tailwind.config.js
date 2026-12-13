/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        brand: { 50: '#effaf9', 100: '#d8f2ef', 500: '#129c9a', 600: '#087d7c', 700: '#066362' },
        ink: '#17324d',
      },
      boxShadow: { card: '0 10px 30px rgba(20, 65, 92, .08)' },
    },
  },
  plugins: [],
}
