/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['"DM Sans"', 'system-ui', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'monospace'],
        display: ['"Syne"', 'system-ui', 'sans-serif'],
      },
      colors: {
        ink: {
          DEFAULT: '#0A0A0F',
          50: '#F5F5FA',
          100: '#E8E8F0',
          200: '#C4C4D4',
          300: '#9696B0',
          400: '#68688A',
          500: '#3D3D5C',
          600: '#2A2A40',
          700: '#1A1A28',
          800: '#111119',
          900: '#0A0A0F',
        },
        signal: {
          DEFAULT: '#6C63FF',
          light: '#8B85FF',
          dark: '#4D44E0',
        },
        wave: {
          DEFAULT: '#00D4AA',
          light: '#33DDBB',
          dark: '#00A882',
        },
        amber: {
          DEFAULT: '#F5A623',
          light: '#F7BC56',
          dark: '#D48A0A',
        }
      },
      animation: {
        'pulse-slow': 'pulse 3s cubic-bezier(0.4, 0, 0.6, 1) infinite',
        'wave': 'wave 1.5s ease-in-out infinite',
        'fade-in': 'fadeIn 0.3s ease-out',
        'slide-up': 'slideUp 0.3s ease-out',
      },
      keyframes: {
        wave: {
          '0%, 100%': { transform: 'scaleY(0.5)' },
          '50%': { transform: 'scaleY(1.5)' },
        },
        fadeIn: {
          from: { opacity: '0' },
          to: { opacity: '1' },
        },
        slideUp: {
          from: { opacity: '0', transform: 'translateY(12px)' },
          to: { opacity: '1', transform: 'translateY(0)' },
        }
      }
    }
  },
  plugins: []
}
