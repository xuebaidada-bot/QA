import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (/node_modules\/(?:@vue|vue|pinia|vue-router)\//.test(id)) return 'vue'
          if (/element-plus\/es\/components\/(?:table|table-column|pagination|scrollbar)\//.test(id)) return 'tables'
        }
      }
    }
  },
  server: { host: '127.0.0.1', strictPort: true, proxy: { '/api': 'http://127.0.0.1:8086' } }
})
