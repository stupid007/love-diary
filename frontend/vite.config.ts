// node:url 提供 fileURLToPath/URL，用来算绝对路径，比 path.resolve 更稳定，不受运行目录影响
import { fileURLToPath, URL } from 'node:url'

// vue 单文件组件编译插件
import vue from '@vitejs/plugin-vue'

// 带类型提示的 Vite 配置包裹函数
import { defineConfig } from 'vite'

export default defineConfig({
  // 插件列表
  plugins: [vue()],

  // 路径别名解析
  resolve: {
    alias: {
      // 以后写 import { xxx } from '@/api/auth' 就等于 src/api/auth
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },

  // 开发服务器
  server: {
    // 前端端口
    port: 5173,

    // 启动后自动打开浏览器
    open: true,

    // 代理配置
    proxy: {
      // 后端接口代理
      '/api': {
        // 后端地址
        target: 'http://127.0.0.1:8090',
        // 伪装 Host
        changeOrigin: true,
        // 去掉 /api 前缀
        rewrite: path => path.replace(/^\/api/, '')
      },

      // DataV GeoAtlas 代理：解决浏览器跨域问题
      '/datav': {
        // DataV 域名
        target: 'https://geo.datav.aliyun.com',
        // 伪装 Host
        changeOrigin: true,
        // 去掉 /datav 前缀
        rewrite: path => path.replace(/^\/datav/, '')
      }
    }
  }
})
