import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  build: {
    rolldownOptions: {
      output: {
        codeSplitting: {
          minSize: 20_000,
          maxSize: 450_000,
          groups: [
            {
              name: 'three-core',
              test: /node_modules[\\/]three[\\/]/,
            },
            {
              name: 'react-three',
              test: /node_modules[\\/]@react-three[\\/]/,
            },
            {
              name: 'motion',
              test: /node_modules[\\/]framer-motion[\\/]/,
            },
          ],
        },
      },
    },
  },
})
