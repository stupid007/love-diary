// 定义包路径：Web 层控制器包
package com.chaohu.lovediaryweb.controller;
// 导入统一响应结果
import com.chaohu.lovediarycommon.result.Result;
// 导入位置更新请求体
import com.chaohu.lovediarymodel.dto.UserLocationDTO;
// 导入位置服务接口
import com.chaohu.lovediaryservice.UserLocationService;
// 导入参数校验注解
import jakarta.validation.Valid;
// 导入 Lombok 构造器注入
import lombok.RequiredArgsConstructor;
// 导入 Spring 校验注解
import org.springframework.validation.annotation.Validated;
// 导入 Spring Web 注解
import org.springframework.web.bind.annotation.*;

// 用户位置控制器，供 SettingsView 保存坐标后地球点位读取
@RestController
// 路由前缀 /user，配合前端 baseURL=/api 即 /api/user/...
@RequestMapping("/user")
// final 字段构造注入
@RequiredArgsConstructor
// 开启方法级参数校验
@Validated
public class UserLocationController {
    // 注入位置服务
    private final UserLocationService userLocationService;

    // 保存或更新当前用户位置：PUT /user/location
    @PutMapping("/location")
    public Result<Void> update(@Valid @RequestBody UserLocationDTO dto) {
        // 身份从 ThreadLocal 取，调用业务层落库
        userLocationService.update(dto);
        // 返回成功
        return Result.success();
    }
}
