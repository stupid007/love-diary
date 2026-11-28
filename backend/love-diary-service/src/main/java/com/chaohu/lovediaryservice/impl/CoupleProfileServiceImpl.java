package com.chaohu.lovediaryservice.impl;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chaohu.lovediarycommon.context.UserContext;
import com.chaohu.lovediarycommon.exception.BizException;
import com.chaohu.lovediarycommon.result.ResultCode;
import com.chaohu.lovediarymodel.dto.CoupleProfileDTO;
import com.chaohu.lovediarymodel.dto.CoupleProfileUpdateDTO;
import com.chaohu.lovediarymodel.entity.Couple;
import com.chaohu.lovediarymodel.entity.CoupleProfile;
import com.chaohu.lovediarymodel.entity.User;
import com.chaohu.lovediarymodel.vo.MapPointVO;
import com.chaohu.lovediaryrepository.mapper.CoupleMapper;
import com.chaohu.lovediaryrepository.mapper.CoupleProfileMapper;
import com.chaohu.lovediaryrepository.mapper.UserMapper;
import com.chaohu.lovediaryservice.CoupleProfileService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CoupleProfileServiceImpl implements CoupleProfileService {
    //关系状态 已绑定（1）
    private static final int STATUS_ACTIVE = 1;
    // A 点位颜色：青蓝
    private static final String COLOR_A = "#38f0ff";
    // B 点位颜色：粉珊瑚
    private static final String COLOR_B = "#ff5fa2";
    // 关系 Mapper
    private final CoupleMapper coupleMapper;
    // 用户mapper
    private final UserMapper userMapper;
    // 资料mapper
    private final CoupleProfileMapper coupleProfileMapper;

    @Override
    public CoupleProfileDTO profile() {
        // 获取当前用户信息
        User me = me();
        // 查询当前用户是否已经绑定
        Couple c = activeCouple(me);
        // 获取资料行
        CoupleProfile p = getOrCreate(c.getId());
        // 组装读模型
        CoupleProfileDTO dto = new CoupleProfileDTO();
        dto.setAnniversary(c.getAnniversary())
                .setNicknameA(c.getNicknameA())
                .setNicknameB(c.getNicknameB())
                .setTitle(p.getTitle())
                .setMotto(p.getMotto())
                .setCoverUrl(p.getCoverUrl())
                .setThemeColor(p.getThemeColor())
                .setSignatureA(p.getSignatureA())
                .setSignatureB(p.getSignatureB())
                .setAvatarAUrl(p.getAvatarAUrl())
                .setAvatarBUrl(p.getAvatarBUrl())
                .setBirthdayA(p.getBirthdayA())
                .setBirthdayB(p.getBirthdayB());
        return dto;
    }

    // 2. 更新情侣资料
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(CoupleProfileUpdateDTO dto) {
        // 当前用户
        User me = me();
        // 校验已绑定关系
        Couple c = activeCouple(me);
        // 判定身份
        String myRole = role(c, me.getId());
        // 取或创建资料行
        CoupleProfile p = getOrCreate(c.getId());

        // 共享字段非空才覆盖
        if (ObjectUtil.isNotNull(dto.getTitle())) {
            // 写标题
            p.setTitle(dto.getTitle());
        }
        if (ObjectUtil.isNotNull(dto.getMotto())) {
            // 写宣言
            p.setMotto(dto.getMotto());
        }
        if (ObjectUtil.isNotNull(dto.getCoverUrl())) {
            // 写封面
            p.setCoverUrl(dto.getCoverUrl());
        }
        if (ObjectUtil.isNotNull(dto.getThemeColor())) {
            // 写主题色
            p.setThemeColor(dto.getThemeColor());
        }
        if (ObjectUtil.isNotNull(dto.getAnniversary())) {
            // 纪念日写回关系表
            c.setAnniversary(dto.getAnniversary());
        }
        // 私有字段按身份写，对方传来的直接忽略
        if (StrUtil.equals("A", myRole)) {
            // A 签名
            if (ObjectUtil.isNotNull(dto.getSignatureA())) p.setSignatureA(dto.getSignatureA());
            // A 头像
            if (ObjectUtil.isNotNull(dto.getAvatarAUrl())) p.setAvatarAUrl(dto.getAvatarAUrl());
            // A 生日
            if (ObjectUtil.isNotNull(dto.getBirthdayA())) p.setBirthdayA(dto.getBirthdayA());
        } else {
            // B 签名
            if (ObjectUtil.isNotNull(dto.getSignatureB())) p.setSignatureB(dto.getSignatureB());
            // B 头像
            if (ObjectUtil.isNotNull(dto.getAvatarBUrl())) p.setAvatarBUrl(dto.getAvatarBUrl());
            // B 生日
            if (ObjectUtil.isNotNull(dto.getBirthdayB())) p.setBirthdayB(dto.getBirthdayB());
        }
        // 落资料表
        coupleProfileMapper.updateById(p);
        // 落关系表
        coupleMapper.updateById(c);
    }

    // 3. 聚合 GIS 点位
    @Override
    public List<MapPointVO> mapPoints() {
        // 当前用户
        User me = me();
        // 结果列表，points[0] 恒为我
        List<MapPointVO> result = new ArrayList<>();
        // 未绑定只画我的点
        if (ObjectUtil.isNull(me.getCoupleId())) {
            // 单点
            result.add(point(me, null, true, "A", 0, null));
            // 返回
            return result;
        } // 查关系
        Couple c = coupleMapper.selectById(me.getCoupleId());
        // 关系不存在或已解除，同样单点
        if (ObjectUtil.isNull(c) || !ObjectUtil.equal(c.getStatus(), STATUS_ACTIVE)) {
            // 单点
            result.add(point(me, null, true, "A", 0, null));
            // 返回
            return result;
        }
        // 取资料
        CoupleProfile p = getOrCreate(c.getId());
        // 我的身份
        String myRole = role(c, me.getId());
        // 对方身份
        String otherRole = StrUtil.equals("A", myRole) ? "B" : "A";
        // 对方 ID
        Long otherId = StrUtil.equals("A", myRole) ? c.getUserBId() : c.getUserAId();
        // 查对方
        User other = userMapper.selectById(otherId);
        // 在一起天数，用 Hutool 计算
        int together = days(c.getAnniversary());
        // 宣言兜底
        String motto = p.getMotto();
        // 先加我
        result.add(point(me, p, true, myRole, together, motto));
        // 对方存在才加第二个点
        if (ObjectUtil.isNotNull(other)) {
            // 加 TA
            result.add(point(other, p, false, otherRole, together, motto));
        }
        // 返回
        return result;
    }

    // 私有化方法，获取当前用户信息
    private User me() {
        User u = userMapper.selectById(UserContext.getUserId());
        if (ObjectUtil.isNull(u)) {
            // 用户不存在
            throw new BizException(ResultCode.USER_NOT_FOUND);
        }
        // 返回用户
        return u;
    }

    //获取当前用户已绑定的关系
    private Couple activeCouple(User me) {
        if (ObjectUtil.isNull(me)) {
            throw new BizException(ResultCode.COUPLE_NOT_FOUND);
        }
        // 查关系
        Couple c = coupleMapper.selectById(me.getCoupleId());
        // 空或未绑定
        if (ObjectUtil.isNull(c) || !ObjectUtil.equal(c.getStatus(), STATUS_ACTIVE)) {
            throw new BizException(ResultCode.COUPLE_NOT_FOUND);
        }
        // 返回
        return c;
    }

    // 判定A/B身份
    private String role(Couple c, Long myId) {
        // 我是A
        if (ObjectUtil.equal(c.getUserAId(), myId)) {
            return "A";
        }
        // 我是B
        if (ObjectUtil.equal(c.getUserBId(), myId)) {
            return "B";
        }
        // 越权
        throw new BizException(ResultCode.UNAUTHORIZED);
    }

    // 创建或取资料行
    private CoupleProfile getOrCreate(Long coupleId) {
        // 根据关系ID查询
        CoupleProfile p = coupleProfileMapper.selectOne(new LambdaQueryWrapper<CoupleProfile>()
                .eq(CoupleProfile::getCoupleId, coupleId));
        // 有就直接创建
        if (ObjectUtil.isNotNull(p)) {
            return p;
        }
        // 新建
        CoupleProfile fresh = new CoupleProfile();
        // 输入属性
        fresh.setCoupleId(coupleId).setTitle("我们的星球").setMotto("两颗星，彼此照亮").setThemeColor(COLOR_A);
        coupleProfileMapper.insert(fresh);
        return fresh;
    }

    // 计算在一起天数
    private int days(LocalDate anniversary) {
        // 空纪念日
        if (ObjectUtil.isNull(anniversary)) {
            return 0;
        }
        // 计算天数
        Date start = Date.from(anniversary.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date today = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        return (int) Math.max(0, DateUtil.between(start, today, DateUnit.DAY));
    }

    // 组装单个点位
    private MapPointVO point(User u, CoupleProfile p, boolean isMe, String role, int together, String motto) {
        // 新点位
        MapPointVO v = new MapPointVO();
        // 取本人头像字段
        String ownAvatar = StrUtil.equals("A", role)
                // A 头像
                ? (ObjectUtil.isNull(p) ? null : p.getAvatarAUrl())
                // B 头像
                : (ObjectUtil.isNull(p) ? null : p.getAvatarBUrl());
        // 取本人签名字段
        String ownSign = StrUtil.equals("A", role)
                // A 签名
                ? (ObjectUtil.isNull(p) ? null : p.getSignatureA())
                // B 签名
                : (ObjectUtil.isNull(p) ? null : p.getSignatureB());
        // 用户 ID
        v.setUserId(u.getId())
                .setName(u.getNickName())
                .setIsMe(isMe)
                .setAvatar(StrUtil.blankToDefault(ownAvatar, u.getAvatarUrl()))
                .setCity(u.getCity())
                .setLocationName(u.getLocationName())
                .setLat(u.getLatitude())
                .setLng(u.getLongitude())
                .setSnippet(StringUtils.defaultIfBlank(ownSign, StringUtils.defaultIfBlank(motto, "今天也很想你")))
                .setColor(StrUtil.equals("A", role) ? COLOR_A : COLOR_B)
                .setDaysTogether(together)
                .setHasLocation(ObjectUtil.isNotNull(u.getLatitude()) && ObjectUtil.isNotNull(u.getLongitude()));
        // 返回
        return v;
    }
}
