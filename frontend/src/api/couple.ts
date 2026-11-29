// 引入已剥包的请求函数
import { request } from '@/utils/request'

// 邀请码返回体，对应后端 InviteVO
export interface InviteVO {
    // 生成的邀请码
    code: string
}
// 绑定请求体，对应后端 BindDTO
export interface BindParams {
    // 对方发来的邀请码
    code: string
}
// 关系实体，字段与后端 CoupleVO 一一对应
export interface CoupleVO {
    // 关系 ID
    id: number
    // 邀请方 ID
    userAId: number
    // 申请方 ID
    userBId: number
    // 状态 0待确认 1已绑定 2已解除
    status: number
    // 绑定时间
    bindTime: string
    // 纪念日，yyyy-MM-dd
    anniversary: string
    // A 昵称快照
    nicknameA: string
    // B 昵称快照
    nicknameB: string
}
// 四态返回，对应后端 CoupleStateVO
export interface CoupleStateVO {
    // 是否曾绑定（一生一次锁）
    everBound: boolean
    // 当前关系，未绑定时为 null
    couple: CoupleVO | null
}
// 情侣资料读模型，对应后端 CoupleProfileDTO
export interface CoupleProfileVO {
    // 纪念日，后端 LocalDate 序列化为 yyyy-MM-dd
    anniversary: string
    // A 昵称
    nicknameA: string
    // B 昵称
    nicknameB: string
    // 情侣空间标题
    title: string
    // 恋爱宣言
    motto: string
    // 封面图 URL
    coverUrl: string
    // 主题色
    themeColor: string
    // A 的签名
    signatureA: string
    // B 的签名
    signatureB: string
    // A 的头像
    avatarAUrl: string
    // B 的头像
    avatarBUrl: string
    // A 的生日，可能为 null
    birthdayA: string | null
    // B 的生日，可能为 null
    birthdayB: string | null
}
// 情侣资料更新请求体；字段全可选，后端只覆盖非 null 的项
export interface CoupleProfileUpdateParams {
    // 纪念日
    anniversary?: string
    // 标题
    title?: string
    // 宣言
    motto?: string
    // 封面图
    coverUrl?: string
    // 主题色
    themeColor?: string
    // A 签名，仅 A 可改
    signatureA?: string
    // B 签名，仅 B 可改
    signatureB?: string
    // A 头像，仅 A 可改
    avatarAUrl?: string
    // B 头像，仅 B 可改
    avatarBUrl?: string
    // A 生日，仅 A 可改
    birthdayA?: string
    // B 生日，仅 B 可改
    birthdayB?: string
}
// 地图点位读模型，对应后端 MapPointVO
export interface MapPointVO {
    // 用户 ID
    userId: number
    // 昵称
    name: string
    // 是否当前登录用户
    isMe: boolean
    // 头像地址
    avatar: string
    // 城市
    city: string
    // 完整位置名
    locationName: string
    // 纬度
    lat: number
    // 经度
    lng: number
    // 卡片一句话
    snippet: string
    // 点位颜色
    color: string
    // 在一起天数
    daysTogether: number
    // 是否已设置位置
    hasLocation: boolean
}

// 邀请方生成邀请码
export function inviteApi() {
    return request<InviteVO>({ url: '/couple/invite', method: 'post' })
}
// 申请方提交邀请码
export function bindApi(data: BindParams) {
    return request<void>({ url: '/couple/bind', method: 'post', data })
}
// 邀请方确认（coupleId 走 query）
export function confirmApi(coupleId: number) {
    return request<void>({ url: '/couple/confirm', method: 'post', params: { coupleId } })
}
// 查询四态，前端据此切视图
export function getStateApi() {
    return request<CoupleStateVO>({ url: '/couple/state', method: 'get' })
}
// 解绑
export function unbindApi() {
    return request<void>({ url: '/couple/unbind', method: 'post' })
}
// 读取情侣资料：GET /couple/profile
export function getProfileApi() {
    return request<CoupleProfileVO>({ url: '/couple/profile', method: 'get' })
}
// 更新情侣资料：PUT /couple/profile
export function updateProfileApi(data: CoupleProfileUpdateParams) {
    return request<void>({ url: '/couple/profile', method: 'put', data })
}
// 读取 GIS 地图点位：GET /couple/map-points
export function getMapPointsApi() {
    return request<MapPointVO[]>({ url: '/couple/map-points', method: 'get' })
}
