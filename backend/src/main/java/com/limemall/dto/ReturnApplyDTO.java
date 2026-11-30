package com.limemall.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.hibernate.validator.constraints.CodePointLength;

/**
 * 商城前台退款申请请求参数。
 * 订单ID由接口路径回填（不从前端请求体接收，避免两处来源不一致）。
 */
@Data
public class ReturnApplyDTO {

    /** 订单ID（由接口路径回填） */
    private Long orderId;

    @NotBlank(message = "请填写退款原因")
    @CodePointLength(max = 255, message = "退款原因不能超过 255 个字符")
    private String reason;

    @CodePointLength(max = 500, message = "问题描述不能超过 500 个字符")
    private String description;
}
