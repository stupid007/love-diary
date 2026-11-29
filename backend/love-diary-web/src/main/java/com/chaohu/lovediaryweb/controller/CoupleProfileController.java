// 定义包路径：Web 层控制器包
package com.chaohu.lovediaryweb.controller;
// 导入统一响应结果
import com.chaohu.lovediarycommon.result.Result;
// 导入资料更新请求体
import com.chaohu.lovediarymodel.dto.CoupleProfileUpdateDTO;
// 导入地图点位 VO
import com.chaohu.lovediarymodel.vo.MapPointVO;
// 导入资料服务接口
import com.chaohu.lovediaryservice.CoupleProfileService;
// 导入参数校验注解
import jakarta.validation.Valid;
// 导入 Lombok 构造器注入
import lombok.RequiredArgsConstructor;
// 导入 Spring 校验注解
import org.springframework.validation.annotation.Validated;
// 导入 Spring Web 注解
import org.springframework.web.bind.annotation.*;
// 导入 List 集合
import java.util.List;

// 情侣资料控制器；与 CoupleController 共用 /couple 前缀，但方法路径不重复
@RestController
// 路由前缀，和 CoupleController 相同不会冲突，只要具体路径唯一
@RequestMapping("/couple")
// final 字段构造注入
@RequiredArgsConstructor
// 开启方法级参数校验
@Validated
public class CoupleProfileController {
    // 注入情侣资料服务
    private final CoupleProfileService coupleProfileService;

    // 更新情侣资料：PUT /couple/profile
    @PutMapping("/profile")
    public Result<Void> save(@Valid @RequestBody CoupleProfileUpdateDTO dto) {
        // 调用业务层保存，A/B 权限由 Service 校验
        coupleProfileService.save(dto);
        // 无数据返回，仅表示成功
        return Result.success();
    }

    // 聚合 GIS 点位：GET /couple/map-points
    @GetMapping("/map-points")
    public Result<List<MapPointVO>> mapPoints() {
        // 已绑定返回两点，未绑定只返回我的点
        return Result.success(coupleProfileService.mapPoints());
    }
}
