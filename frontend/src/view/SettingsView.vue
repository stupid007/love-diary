<script setup lang="ts">
// 响应式 API
import { ref } from 'vue'

// Element Plus 轻提示
import { ElMessage } from 'element-plus'

// 行政区划数据与转文字工具
import { regionData, codeToText } from 'element-china-area-data'

// 位置保存接口
import { updateLocationApi } from '@/api/geo'

// 关系 store，保存后刷新地球点位
import { useCoupleStore } from '@/stores/couple'

// 底部导航
import BottomNav from '@/components/BottomNav.vue'

// 关系 store 实例
const couple = useCoupleStore()

// 选中的省市区编码
const selected = ref<string[]>([])

// 详细地址
const detail = ref('')

// GeoJSON 文件缓存
const geoCache = new Map<string, any>()

// 兜底坐标：中国中心，绝不用 [0,0]
const FALLBACK: [number, number] = [116.4, 39.9]

// 懒加载指定 adcode 的 GeoJSON
async function loadGeo(code: string): Promise<any> {
    // 已加载过就直接返回缓存
    if (geoCache.has(code)) return geoCache.get(code)

    // 通过 Vite 代理请求 DataV，避免跨域
    const res = await fetch(`/datav/areas_v3/bound/${code}_full.json`)

    // 文件不存在就抛出明确错误
    if (!res.ok) throw new Error(`GeoJSON 加载失败：${code}_full.json`)

    // 解析 GeoJSON
    const geo = await res.json()

    // 写入缓存
    geoCache.set(code, geo)

    // 返回结果
    return geo
}

// 从指定 GeoJSON 中按候选 adcode 找中心点
async function centerFrom(fileCode: string, candidates: string[]): Promise<[number, number] | null> {
    // 文件编码为空时不请求
    if (!fileCode) return null

    // 尝试加载并匹配
    try {
        // 加载对应层级 GeoJSON
        const geo = await loadGeo(fileCode)

        // 按候选编码依次匹配
        for (const code of candidates) {
            // 跳过空编码
            if (!code) continue

            // 找到带 center 的要素
            const hit = geo.features?.find((f: any) =>
                String(f.properties?.adcode) === code && f.properties?.center
            )

            // 命中后返回中心点
            if (hit) return hit.properties.center as [number, number]
        }
    } catch (e) {
        // 某级文件缺失不算致命，继续回退
        console.warn(`跳过区划文件 ${fileCode}_full.json`, e)
    }

    // 未命中
    return null
}
// 把 element-china-area-data 的 2/4/6 位编码补全成 DataV 的 6 位 adcode
function toAdcode(code: string): string {
    // 34    -> 340000
    // 3418  -> 341800
    // 341882 -> 341882
    return code + '000000'.slice(code.length)
}
// 按区县 → 城市 → 省份逐级找中心点
async function findCenter(codes: string[]): Promise<[number, number]> {
    // 把省、市、区编码统一补成 DataV 的 6 位 adcode
    const provinceCode = toAdcode(codes[0] || '')
    const cityCode = toAdcode(codes[1] || '')
    const districtCode = toAdcode(codes[2] || '')

    // 先用城市文件找区县，例如 341800_full.json 找 341882
    const districtHit = await centerFrom(cityCode, [districtCode, cityCode])
    if (districtHit) return districtHit

    // 再用省份文件找城市，例如 340000_full.json 找 341800
    const provinceHit = await centerFrom(provinceCode, [districtCode, cityCode, provinceCode])
    if (provinceHit) return provinceHit

    // 最后用全国文件找省份，例如 100000_full.json 找 340000
    const nationalHit = await centerFrom('100000', [provinceCode])
    if (nationalHit) return nationalHit

    // 都不命中才使用兜底坐标
    return FALLBACK
}


// 保存位置
async function submit() {
    // 没选到区县
    if (selected.value.length < 3) {
        ElMessage.warning("请先选到区/县")
        return
    }

    // 编码转中文名
    const names = selected.value.map(code => codeToText[code])

    // 逐级回退找中心点，注意 center 是 [lng, lat]
    const [lng, lat] = await findCenter(selected.value)

    try {
        // 调后端保存
        await updateLocationApi({
            // 完整位置名
            locationName: names.join('') + detail.value,
            // 省份
            province: names[0],
            // 城市
            city: names[1],
            // 区县
            district: names[2],
            // 纬度
            lat,
            // 经度
            lng
        })

        // 立刻重拉地图点位
        await couple.loadMapPoints()

        // 提示成功
        ElMessage.success("位置已保存，回首页地球看看吧~")
    } catch (e) {
        // 控制台留痕
        console.error(e)

        // 前端提示
        ElMessage.error("位置保存失败，请稍后重试")
    }
}
</script>

<template>
    <!-- 神圣婚礼背景根，与情侣页统一 -->
    <div class="settings-holy">
        <!-- 主体卡片 -->
        <div class="settings-card">
            <!-- 标题 -->
            <h2 class="settings-title">我的位置</h2>

            <!-- 副标题 -->
            <p class="settings-sub">选一个坐标，让 TA 在地球上找到你</p>

            <!-- 字段区域：用 gap 统一控制间距 -->
            <div class="form-fields">
                <!-- 省市区选择 -->
                <div class="field-wrap">
                    <el-cascader
                        v-model="selected"
                        :options="regionData"
                        placeholder="请选择省 / 市 / 区"
                        class="field"
                    />
                </div>

                <!-- 详细地址 -->
                <div class="field-wrap">
                    <el-input v-model="detail" placeholder="详细地址（选填）" class="field" />
                </div>
            </div>

            <!-- 保存按钮 -->
            <el-button class="save-btn" @click="submit">保存位置</el-button>
        </div>
        <!-- 底部导航 -->
        <BottomNav />
    </div>
</template>

<style scoped>
/* 背景根：深蓝夜空 */
.settings-holy {
    position: relative;
    min-height: 100vh;
    padding: 90px 20px 100px;
    background: radial-gradient(circle at 50% 0%, #1a2350 0%, #0b1026 60%);
    color: #eaeaf2;
}

/* 主体卡片：深色磨砂 + 金边 */
.settings-card {
    max-width: 460px;
    margin: 0 auto;
    padding: 32px 30px;
    border-radius: 18px;
    background: rgba(255, 255, 255, .08);
    border: 1px solid rgba(255, 213, 150, .55);
    box-shadow: 0 0 40px rgba(94, 200, 255, .15);
    backdrop-filter: blur(12px);
}

/* 标题 */
.settings-title {
    margin: 0 0 6px;
    text-align: center;
    font-size: 24px;
    letter-spacing: 4px;
    color: #ffd596;
}

/* 副标题 */
.settings-sub {
    margin: 0 0 18px;
    text-align: center;
    font-size: 13px;
    color: #5ec8ff;
    letter-spacing: .5px;
}

/* 字段区域：用 flex + gap 统一控制间距 */
.form-fields {
    display: flex;
    flex-direction: column;
    gap: 24px;
    margin-top: 8px;
}

/* 单个字段包裹层 */
.field-wrap {
    width: 100%;
}

/* 字段宽度占满，margin 交给父容器 gap 控制 */
.field {
    width: 100%;
    margin-bottom: 0 !important;
}

/* cascader 撑满整行 */
.settings-card :deep(.el-cascader) {
    width: 100%;
}

/* 输入框深色磨砂 */
.settings-card :deep(.el-input__wrapper),
.settings-card :deep(.el-select__wrapper) {
    background: rgba(255, 255, 255, .06) !important;
    box-shadow: 0 0 0 1px rgba(94, 200, 255, .35) inset !important;
    border-radius: 10px;
    padding: 8px 12px;
}

/* 输入文字颜色 */
.settings-card :deep(.el-input__inner) {
    color: #eaeaf2 !important;
    background: transparent !important;
}

/* 占位符颜色 */
.settings-card :deep(.el-input__inner::placeholder) {
    color: rgba(234, 234, 242, .42) !important;
}

/* 保存按钮：粉珊瑚 */
.save-btn {
    width: 100%;
    height: 44px;
    margin-top: 28px !important;
    border-radius: 10px;
    background: rgba(255, 122, 138, .16) !important;
    border: 1px solid #ff7a8a !important;
    color: #ff9a9a !important;
    letter-spacing: 4px;
}

/* 按钮 hover */
.save-btn:hover {
    background: rgba(255, 122, 138, .3) !important;
}
</style>
