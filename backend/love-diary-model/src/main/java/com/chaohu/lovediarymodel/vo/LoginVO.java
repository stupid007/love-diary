package com.chaohu.lovediarymodel.vo;

import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
public class LoginVO {
    private String token;
    private Long userId;
    private String nickName;
}
