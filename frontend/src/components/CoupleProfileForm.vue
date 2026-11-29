<script setup lang="ts">
// 响应式 API
import { ref, computed, watch } from 'vue'
// Element Plus 轻提示
import { ElMessage } from 'element-plus'
// 关系 store 与用户 store
import { useCoupleStore } from '@/stores/couple'
import { useUserStore } from '@/stores/user'
// 表单更新参数类型
import type { CoupleProfileUpdateParams } from '@/api/couple'

// 父组件传来的显隐控制
const props = defineProps<{ visible: boolean }>()
// 通知父组件关闭
const emit = defineEmits<{ (e: 'close'): void }>()

// 关系 store 实例
const couple = useCoupleStore()
// 用户 store 实例
const user = useUserStore()
// 当前用户 ID
const myId = computed(() => user.userInfo?.userId ?? -1)
// 当前关系
const rel = computed(() => couple.state?.couple ?? null)
// 当前用户是否为邀方 A
const isA = computed(() => rel.value?.userAId === myId.value)

// 表单字段
const form = ref({
    // 共享：标题
    title: '',
    // 共享：宣言
    motto: '',
    // 共享：纪念日
    anniversary: '',
    // 共享：主题色
    themeColor: '',
    // 共享：封面
    coverUrl: '',
    // 我的签名
    mySignature: '',
    // 我的头像
    myAvatar: '',
    // 我的生日
    myBirthday: ''
})
// 保存中标记，防重复提交
const saving = ref(false)

// 弹窗打开时回填资料，先等父组件加载完 profile 再打开
watch(() => props.visible, (open) => {
    // 未打开不改
    if (!open) return
    // 取资料
    const p = couple.profile
    // 没资料则不填
    if (!p) return
    // 标题
    form.value.title = p.title ?? ''
    // 宣言
    form.value.motto = p.motto ?? ''
    // 纪念日
    form.value.anniversary = p.anniversary ?? ''
    // 主题色
    form.value.themeColor = p.themeColor ?? ''
    // 封面
    form.value.coverUrl = p.coverUrl ?? ''
    // 我的签名按身份取
    form.value.mySignature = isA.value ? (p.signatureA ?? '') : (p.signatureB ?? '')
    // 我的头像按身份取
    form.value.myAvatar = isA.value ? (p.avatarAUrl ?? '') : (p.avatarBUrl ?? '')
    // 我的生日按身份取
    form.value.myBirthday = isA.value ? (p.birthdayA ?? '') : (p.birthdayB ?? '')
}, { immediate: true })

// 提交资料
async function submit() {
    // 防重复
    if (saving.value) return
    // 打开提交标记
    saving.value = true
    // 组装请求体：共享字段双方都能传
    const data: CoupleProfileUpdateParams = {
        // 标题
        title: form.value.title,
        // 宣言
        motto: form.value.motto,
        // 纪念日
        anniversary: form.value.anniversary,
        // 主题色
        themeColor: form.value.themeColor,
        // 封面
        coverUrl: form.value.coverUrl
    }
    // 按身份写我那一半私有字段
    if (isA.value) {
        // A 的签名
        data.signatureA = form.value.mySignature
        // A 的头像
        data.avatarAUrl = form.value.myAvatar
        // A 的生日
        data.birthdayA = form.value.myBirthday
    } else {
        // B 的签名
        data.signatureB = form.value.mySignature
        // B 的头像
        data.avatarBUrl = form.value.myAvatar
        // B 的生日
        data.birthdayB = form.value.myBirthday
    }
    try {
        // 保存，内部会重拉资料和点位
        await couple.saveProfile(data)
        // 成功提示
        ElMessage.success('资料已保存，地球上的我们同步更新了')
        // 关闭弹窗
        emit('close')
    } finally {
        // 关闭提交标记
        saving.value = false
    }
}
</script>

<template>
    <!-- 遮罩层，点空白关闭 -->
    <div v-if="visible" class="form-mask" @click.self="emit('close')">
        <!-- 表单卡片 -->
        <div class="form-card">
            <h2 class="form-title">写下我们的故事</h2>
            <p class="form-sub">以下内容双方共同可见、可修改</p>

            <!-- 每个字段用普通 div 包裹，间距由 .field 控制 -->
            <div class="field">
                <el-input v-model="form.title" placeholder="我们的空间标题" />
            </div>
            <div class="field">
                <el-input v-model="form.motto" placeholder="一句恋爱宣言" />
            </div>
            <div class="field">
                <el-date-picker v-model="form.anniversary" type="date" value-format="YYYY-MM-DD" placeholder="恋爱纪念日"
                    class="w-full" />
            </div>
            <div class="field">
                <el-input v-model="form.themeColor" placeholder="主题色，如 #5ec8ff" />
            </div>
            <div class="field">
                <el-input v-model="form.coverUrl" placeholder="封面图 URL（选填）" />
            </div>

            <p class="form-sub divider">以下只有你能修改，TA 看不到输入框</p>

            <div class="field">
                <el-input v-model="form.mySignature" placeholder="你在地球上想说的话" />
            </div>
            <div class="field">
                <el-input v-model="form.myAvatar" placeholder="你的头像 URL（选填）" />
            </div>
            <div class="field">
                <el-date-picker v-model="form.myBirthday" type="date" value-format="YYYY-MM-DD" placeholder="你的生日（选填）"
                    class="w-full" />
            </div>

            <div class="form-actions">
                <button class="btn-ghost" @click="emit('close')">取 消</button>
                <button class="btn-coral" :disabled="saving" @click="submit">
                    {{ saving ? '保存中…' : '保 存' }}
                </button>
            </div>
        </div>
    </div>
</template>

<style scoped>
/* 遮罩层 */
.form-mask {
    position: fixed;
    inset: 0;
    z-index: 1000;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 20px;
    background: rgba(5, 8, 20, .78);
    backdrop-filter: blur(6px);
}

/* 表单卡片：深色磨砂 + 金边，内边距加大 */
.form-card {
    width: min(92vw, 500px);
    max-height: 88vh;
    overflow-y: auto;
    padding: 36px 32px 30px;
    border-radius: 20px;
    background: linear-gradient(160deg, rgba(26, 35, 80, .92), rgba(11, 16, 38, .96));
    border: 1px solid rgba(255, 213, 150, .45);
    box-shadow: 0 20px 60px rgba(0, 0, 0, .5), 0 0 40px rgba(94, 200, 255, .12);
    color: #eaeaf2;
}

/* 标题：金色渐变字 */
.form-title {
    margin: 0 0 6px;
    text-align: center;
    font-size: 24px;
    font-weight: 700;
    letter-spacing: 4px;
    background: linear-gradient(90deg, #ffd596, #ff7a8a);
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
}

/* 副文：青蓝色，居中 */
.form-sub {
    margin: 0 0 22px;
    text-align: center;
    color: #5ec8ff;
    font-size: 13px;
    letter-spacing: .5px;
}

/* 字段间距：普通 div 包裹，不受 Element Plus 根节点 display 影响 */
.field {
    margin-bottom: 18px;
}

/* 第二组副文的上方分隔 */
.form-sub.divider {
    margin-top: 28px;
    padding-top: 22px;
    border-top: 1px dashed rgba(255, 213, 150, .25);
}


/* 日期控件撑满整行 */
.w-full {
    width: 100% !important;
}

/* 深度覆盖 Element Plus 输入框为深色磨砂 */
.form-card :deep(.el-input__wrapper),
.form-card :deep(.el-select__wrapper) {
    background: rgba(255, 255, 255, .06) !important;
    box-shadow: 0 0 0 1px rgba(94, 200, 255, .35) inset !important;
    border-radius: 10px;
    padding: 8px 12px;
    transition: box-shadow .2s ease;
}

/* 聚焦时青蓝高亮 */
.form-card :deep(.el-input__wrapper.is-focus),
.form-card :deep(.el-select__wrapper.is-focused) {
    box-shadow: 0 0 0 1px #5ec8ff inset, 0 0 12px rgba(94, 200, 255, .35) !important;
}

/* 输入文字颜色 */
.form-card :deep(.el-input__inner) {
    color: #eaeaf2 !important;
    background: transparent !important;
    font-size: 14px;
}

/* 占位符颜色 */
.form-card :deep(.el-input__inner::placeholder) {
    color: rgba(234, 234, 242, .42) !important;
}

/* 日期控件强制块级，否则行内元素吃不到 margin-top */
.form-card :deep(.el-date-editor) {
    display: flex;
    width: 100% !important;
}

/* 日期图标配色 */
.form-card :deep(.el-input__prefix),
.form-card :deep(.el-input__icon) {
    color: #ffd596 !important;
}

/* 操作区 */
.form-actions {
    display: flex;
    gap: 18px;
    justify-content: center;
    margin-top: 32px;
}

/* 幽灵按钮 */
.btn-ghost {
    min-width: 110px;
    padding: 9px 22px;
    border-radius: 10px;
    cursor: pointer;
    background: transparent;
    border: 1px solid rgba(94, 200, 255, .5);
    color: #5ec8ff;
    letter-spacing: 2px;
    transition: all .2s ease;
}

/* 幽灵按钮 hover */
.btn-ghost:hover {
    background: rgba(94, 200, 255, .12);
}

/* 珊瑚按钮 */
.btn-coral {
    min-width: 110px;
    padding: 9px 22px;
    border-radius: 10px;
    cursor: pointer;
    background: rgba(255, 122, 138, .16);
    border: 1px solid #ff7a8a;
    color: #ff9a9a;
    letter-spacing: 2px;
    transition: all .2s ease;
}

/* 珊瑚按钮 hover */
.btn-coral:hover:not(:disabled) {
    background: rgba(255, 122, 138, .3);
    box-shadow: 0 0 16px rgba(255, 122, 138, .3);
}

/* 珊瑚按钮禁用态 */
.btn-coral:disabled {
    opacity: .5;
    cursor: not-allowed;
}
</style>
