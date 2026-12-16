import { defineConfig } from 'vite'
import { tanstackStart } from '@tanstack/react-start/plugin/vite'
import viteReact from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

// SPA 모드: 서버 렌더링 없이 정적 파일만 만들어 Capacitor 웹뷰에 넣는다.
// 비밀 키가 필요한 일은 전부 server/ API로 (createServerFn 안 씀)
export default defineConfig({
  resolve: { tsconfigPaths: true },
  plugins: [
    tanstackStart({
      spa: {
        enabled: true,
        prerender: { outputPath: '/index.html' },
      },
    }),
    viteReact(),
    tailwindcss(),
  ],
})
