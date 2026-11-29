import { request } from "@/utils/request";

export interface UserLocationParams {
    // 完整位置名称
    locationName: string,
    // 省份
    province: string,
    // 城市
    city: string,
    // 区县
    district: string,
    // 纬度
    lat: number,
    // 经度
    lng: number
}
// 保存、更新用户位置：PUT /user/location
// 关键：request 的 baseURL 已是 /api，这里绝不能再写 /api，否则变成 /api/api
export function updateLocationApi(data: UserLocationParams) {
    // 发起 PUT 请求，后端返回 void
    return request<void>({
        // 路径只写 /user/location
        url: '/user/location',
        // 使用 PUT 方法
        method: 'put',
        // 请求体为位置参数
        data
    })
}