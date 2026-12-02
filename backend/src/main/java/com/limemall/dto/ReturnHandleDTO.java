package com.limemall.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.CodePointLength;

/**
 * 退款审核请求参数。
 */
@Data
public class ReturnHandleDTO {

    /** true=通过退款申请（已收货订单待退货入库）；false=拒绝 */
    @NotNull(message = "请选择审核结果")
    private Boolean approve;

    @CodePointLength(max = 255, message = "审核备注不能超过 255 个字符")
    private String handleNote;
}
