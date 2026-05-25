/** @type {import('tailwindcss').Config} */
module.exports = {
  content: [
    './pages/**/*.{js,ts,jsx,tsx,mdx}',
    './components/**/*.{js,ts,jsx,tsx,mdx}',
    './layouts/**/*.{js,ts,jsx,tsx,mdx}',
    './orchestration/**/*.{js,ts,jsx,tsx,mdx}',
    './memory/**/*.{js,ts,jsx,tsx,mdx}',
    './world_model/**/*.{js,ts,jsx,tsx,mdx}',
    './observability/**/*.{js,ts,jsx,tsx,mdx}',
    './safety/**/*.{js,ts,jsx,tsx,mdx}',
    './robotics/**/*.{js,ts,jsx,tsx,mdx}',
    './app/**/*.{js,ts,jsx,tsx,mdx}',
  ],
  theme: {
    extend: {},
  },
  plugins: [],
};
