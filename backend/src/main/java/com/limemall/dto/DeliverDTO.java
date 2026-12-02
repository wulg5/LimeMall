package com.limemall.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.hibernate.validator.constraints.CodePointLength;

/**
 * 订单发货请求参数。
 */
@Data
public class DeliverDTO {

    @NotBlank(message = "请输入物流公司")
    private String logisticsCompany;

    @NotBlank(message = "请输入物流单号")
    @CodePointLength(max = 64, message = "物流单号不能超过 64 个字符")
    private String logisticsSn;
}
