// 响应式与 Pinia
import { ref } from 'vue'
// 定义 store
import { defineStore } from 'pinia'
// 关系与资料接口
import {
    inviteApi, bindApi, confirmApi, getStateApi, unbindApi,
    getProfileApi, updateProfileApi, getMapPointsApi,
    type CoupleStateVO, type CoupleProfileVO,
    type CoupleProfileUpdateParams, type MapPointVO
} from '@/api/couple'

// 定义关系 store
export const useCoupleStore = defineStore('couple', () => {
    // 四态数据（everBound + couple）
    const state = ref<CoupleStateVO | null>(null)
    // A 端生成的邀请码
    const inviteCode = ref('')
    // B 端是否已提交申请
    const applied = ref(false)
    // 情侣资料，进入资料页时加载
    const profile = ref<CoupleProfileVO | null>(null)
    // 地图点位，进入首页时加载
    const mapPoints = ref<MapPointVO[]>([])
    // 关系轮询定时器句柄
    let stateTimer: number | null = null

    // 拉取四态
    async function loadState() {
        state.value = await getStateApi()
    }
    // 生成邀请码并刷新四态
    async function invite() {
        const res = await inviteApi()
        inviteCode.value = res.code
        await loadState()
    }
    // 提交邀请码
    async function bind(code: string) {
        await bindApi({ code })
        applied.value = true
        await loadState()
    }
    // 确认绑定
    async function confirm(coupleId: number) {
        await confirmApi(coupleId)
        await loadState()
    }
    // 解绑并重置本地态，包括资料和点位
    async function unbind() {
        await unbindApi()
        inviteCode.value = ''
        applied.value = false
        profile.value = null
        mapPoints.value = []
        await loadState()
    }
    // 拉取情侣资料
    async function loadProfile() {
        profile.value = await getProfileApi()
    }
    // 保存情侣资料并重新拉取，保证表单回显是后端最新值
    async function saveProfile(data: CoupleProfileUpdateParams) {
        await updateProfileApi(data)
        await loadProfile()
        await loadMapPoints()
    }
    // 拉取地图点位；未绑定也能返回单点，不会报错
    async function loadMapPoints() {
        mapPoints.value = await getMapPointsApi()
    }
    // 启动关系轮询（3 秒一次）
    function startStatePolling() {
        if (stateTimer) return
        stateTimer = window.setInterval(() => loadState(), 3000)
    }
    // 停止关系轮询
    function stopStatePolling() {
        if (stateTimer) {
            clearInterval(stateTimer)
            stateTimer = null
        }
    }

    // 暴露给组件
    return {
        state, inviteCode, applied, profile, mapPoints,
        loadState, invite, bind, confirm, unbind,
        loadProfile, saveProfile, loadMapPoints,
        startStatePolling, stopStatePolling
    }
})
