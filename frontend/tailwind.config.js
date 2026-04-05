/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{ts,tsx}"],
  theme: {
    extend: {
      colors: {
        brand: {
          50: "#eaf3ff",
          100: "#d7e8ff",
          200: "#b0d2ff",
          300: "#79afff",
          400: "#3d83f6",
          500: "#1a61dd",
          600: "#0f4cb5",
          700: "#0d3e92",
          800: "#113575",
          900: "#152f63"
        }
      },
      boxShadow: {
        card: "0 18px 50px -20px rgba(17, 53, 117, 0.4)"
      }
    },
  },
  plugins: [],
};
