<script setup lang="ts">
// 响应式 API
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
// 地球库
import Globe from 'globe.gl'
// 底部导航
import BottomNav from '@/components/BottomNav.vue'
// 关系 store
import { useCoupleStore } from '@/stores/couple'
// 点位类型，对应后端 MapPointVO 再加一个前端算的距离
interface CouplePoint {
    // 用户 ID
    userId: number
    // 昵称
    name: string
    // 纬度
    lat: number
    // 经度
    lng: number
    // 是否我
    isMe: boolean
    // 头像
    avatar: string
    // 城市
    city: string
    // 完整位置名
    locationName: string
    // 一句话
    snippet: string
    // 颜色
    color: string
    // 在一起天数
    daysTogether: number
    // 是否设了位置
    hasLocation: boolean
    // 前端算的距离文案
    distance: string
}
// store 实例
const couple = useCoupleStore()
// 地球容器
const globeEl = ref<HTMLElement | null>(null)
// 地球实例
let globe: any = null
// 渲染点位：从后端点位派生，补上距离文案
const points = computed<CouplePoint[]>(() => {
    // 取后端数据
    const raw = couple.mapPoints
    // 不足两点，距离留空
    if (raw.length < 2) {
        // 直接映射
        return raw.map(p => ({ ...p, distance: '' }))
    }
    // 算球面距离
    const km = haversine(raw[0].lat, raw[0].lng, raw[1].lat, raw[1].lng)
    // 两点都有位置才显示距离
    const text = raw.every(p => p.hasLocation) ? `两地相距：${km} km` : 'TA 还没设置位置'
    // 返回带距离的点位
    return raw.map(p => ({ ...p, distance: text }))
})
// 球面距离算法，单位公里
function haversine(lat1: number, lng1: number, lat2: number, lng2: number): number {
    // 地球半径公里
    const R = 6371
    // 角度转弧度
    const rad = (d: number) => d * Math.PI / 180
    // 纬度差
    const dLat = rad(lat2 - lat1)
    // 经度差
    const dLng = rad(lng2 - lng1)
    // 公式中间量
    const a = Math.sin(dLat / 2) ** 2 +
        Math.cos(rad(lat1)) * Math.cos(rad(lat2)) * Math.sin(dLng / 2) ** 2
    // 返回结果，保留整数
    return Math.round(2 * R * Math.asin(Math.sqrt(a)))
}
// 用当前点位重刷地球图层
function renderPoints() {
    // 地球没初始化不画
    if (!globe) return
    // 有位置的点才渲染标记
    const located = points.value.filter(p => p.hasLocation)
    // 重新绑定 HTML 点位
    globe.htmlElementsData(located)
        // 纬度字段
        .htmlLat((d: CouplePoint) => d.lat)
        // 经度字段
        .htmlLng((d: CouplePoint) => d.lng)
        // 悬浮高度
        .htmlAltitude(0.05)
        // 自定义卡片 DOM
        .htmlElement((d: CouplePoint) => {
            // 创建容器
            const div = document.createElement('div')
            // 类名
            div.className = 'globe-marker'
            // 卡片内容，颜色来自后端字段
            div.innerHTML = `
                <div class="pin" style="background:${d.color};box-shadow:0 0 12px ${d.color}"></div>
                <div class="card">
                  <img class="avatar" src="${d.avatar || '/default-avatar.png'}" />
                  <div class="info">
                    <div class="nick">${d.name}</div>
                    <div class="city">${d.city || d.locationName || '未知地点'}</div>
                    <div class="distance">🧑‍🤝‍🧑 ${d.distance || '等待 TA 设置位置'}</div>
                    <div class="snippet">❤️ ${d.snippet}</div>
                    <div class="snippet">在一起 ${d.daysTogether} 天</div>
                  </div>
                </div>`
            // 鼠标进入显示卡片
            div.addEventListener('mouseenter', () => div.classList.add('show-card'))
            // 鼠标离开隐藏卡片
            div.addEventListener('mouseleave', () => div.classList.remove('show-card'))
            // 返回 DOM
            return div
        })
    // 只有两点且都有位置才画连线
    const arcs = located.length === 2
        // 构造连线数据
        ? [{
            // 起点纬度
            startLat: located[0].lat,
            // 起点经度
            startLng: located[0].lng,
            // 终点纬度
            endLat: located[1].lat,
            // 终点经度
            endLng: located[1].lng,
            // 渐变色
            color: [located[0].color, located[1].color]
        }]
        // 否则清空连线
        : []
    // 重刷连线
    globe.arcsData(arcs)
        // 颜色字段
        .arcColor('color')
        // 虚线长度
        .arcDashLength(0.4)
        // 虚线间隔
        .arcDashGap(0.2)
        // 动画时间
        .arcDashAnimateTime(1500)
        // 线宽
        .arcStroke(0.5)
    // 重刷涟漪
    globe.ringsData(located)
        // 纬度字段
        .ringLat((d: CouplePoint) => d.lat)
        // 颜色渐变
        .ringColor(() => (t: any) => `rgba(56,240,255,${1 - t})`)
        // 最大半径
        .ringMaxRadius(3)
        // 扩散速度
        .ringPropagationSpeed(2)
        // 重复周期
        .ringRepeatPeriod(1200)
    // 两点时飞到中点，单点飞到我
    if (located.length === 2) {
        // 中点定位
        globe.pointOfView({
            // 纬度中点
            lat: (located[0].lat + located[1].lat) / 2,
            // 经度中点
            lng: (located[0].lng + located[1].lng) / 2,
            // 高度
            altitude: 2.2
        }, 900)
    } else if (located.length === 1) {
        // 单点定位
        globe.pointOfView({ lat: located[0].lat, lng: located[0].lng, altitude: 2.2 }, 900)
    }
}
// 点位数据变化时重刷
watch(points, renderPoints, { deep: true })
// 挂载
onMounted(async () => {
    // 初始化地球
    // @ts-ignore
    globe = Globe()(globeEl.value!)
        // 地球贴图
        .globeImageUrl('/textures/earth-dark.jpg')
        // 地形贴图
        .bumpImageUrl('/textures/earth-topology.png')
        // 关闭大气层
        .showAtmosphere(false)
        // 大气颜色
        .atmosphereColor('#38f0ff')
        // 大气高度
        .atmosphereAltitude(0.25)
    // 像素比
    globe.renderer().setPixelRatio(Math.min(window.devicePixelRatio, 0.8))
    // 多边形过渡
    globe.polygonsTransitionDuration(0)
    // 加载国界数据
    // 先拉点位，不等国界数据
    await couple.loadMapPoints()
    renderPoints()
    // 国界数据失败也不影响点位
    const countries = await fetch('/data/countries.geojson')
        .then(r => r.json())
        .catch(() => ({ features: [] }))
    globe.polygonsData(countries.features)
        // 顶面色
        .polygonCapColor(() => 'rgba(10,20,40,0.35)')
        // 侧面色
        .polygonSideColor(() => 'rgba(10,20,40,0.1)')
        // 边框色
        .polygonStrokeColor(() => '#7fd4ff')
        // 海拔
        .polygonAltitude(0.01)
    // 先拉后端点位
    await couple.loadMapPoints()
    // 手动刷一次
    renderPoints()
})
// 卸载销毁地球
onBeforeUnmount(() => { globe?._destructor?.() })
</script>

<template>
    <div class="globe-wrap">
        <div ref="globeEl" class="globe-canvas"></div>
        <h1 class="title">恋爱ing</h1>
        <p class="subtitle">记录我们的每一次心跳</p>
    </div>
    <BottomNav />
</template>

<style scoped>
.globe-wrap {
    position: relative;
    width: 100%;
    height: 100vh;
    background: #070713;
    overflow: hidden;
}

.globe-canvas {
    width: 100%;
    height: 100%;
}

.title {
    position: absolute;
    top: 22px;
    left: 50%;
    transform: translateX(-50%);
    margin: 0;
    color: #fff;
    font-size: 22px;
    letter-spacing: 3px;
    background: linear-gradient(90deg, #38f0ff, #ff5fa2);
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
}

.subtitle {
    position: absolute;
    top: 56px;
    left: 50%;
    transform: translateX(-50%);
    margin: 0;
    color: #8c9db5;
    font-size: 13px;
}

:deep(.globe-marker) {
    position: relative;
    width: 22px;
    height: 22px;
    cursor: pointer;
    pointer-events: auto;
}

:deep(.pin) {
    width: 22px;
    height: 22px;
    border-radius: 50%;
    background: #38f0ff;
    box-shadow: 0 0 12px #38f0ff;
}

:deep(.pin.ta) {
    background: #ff5fa2;
    box-shadow: 0 0 12px #ff5fa2;
}

:deep(.card) {
    position: absolute;
    bottom: 30px;
    left: 50%;
    transform: translateX(-50%) scale(0);
    opacity: 0;
    transition: all .25s ease;
    width: 210px;
    padding: 12px;
    border-radius: 12px;
    background: rgba(10, 20, 40, .85);
    border: 1px solid #ff5fa2;
    backdrop-filter: blur(8px);
    color: #fff;
    pointer-events: none;
    z-index: 20;
}

:deep(.globe-marker.show-card .card) {
    transform: translateX(-50%) scale(1);
    opacity: 1;
}

:deep(.card .avatar) {
    width: 38px;
    height: 38px;
    border-radius: 50%;
}

:deep(.card .nick) {
    font-weight: 600;
    margin: 4px 0;
}

.title,
.subtitle {
    position: absolute;
    z-index: 10;
}
</style>