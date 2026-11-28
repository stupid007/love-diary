package com.chaohu.lovediarymodel.vo;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 生成邀请码的返回：只回一个码。
 */
@Data
@Accessors(chain = true)
public class InviteVO {

    private String code;                                     // 6 位邀请码
}
