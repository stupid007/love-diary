package com.chaohu.lovediaryservice.impl;

import cn.hutool.core.util.ObjectUtil;
import com.chaohu.lovediarycommon.context.UserContext;
import com.chaohu.lovediarycommon.exception.BizException;
import com.chaohu.lovediarycommon.result.ResultCode;
import com.chaohu.lovediarymodel.dto.UserLocationDTO;
import com.chaohu.lovediarymodel.entity.User;
import com.chaohu.lovediaryrepository.mapper.UserMapper;
import com.chaohu.lovediaryservice.UserLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserLocationServiceImpl implements UserLocationService {
    // 用户mapper
    private final UserMapper userMapper;
    @Override
    public void update(UserLocationDTO dto) {
        // 从Thread中获取id用户
        User me = userMapper.selectById(UserContext.getUserId());
        // 空抛异常
        if (ObjectUtil.isNull(me)) {
            // 用户不存在
            throw new BizException(ResultCode.USER_NOT_FOUND);
        }
         me.setLatitude(dto.getLat())
                 .setLongitude(dto.getLng())
                 .setLocationName(dto.getLocationName())
                 .setProvince(dto.getProvince())
                 .setCity(dto.getCity())
                 .setDistrict(dto.getDistrict());
        //落库
        userMapper.updateById(me);
    }
}
