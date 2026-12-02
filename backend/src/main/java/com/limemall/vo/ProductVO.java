package com.limemall.vo;

import com.limemall.common.BusinessTime;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品列表项视图（含品牌名、分类名）。
 */
@Data
public class ProductVO {

    private Long id;

    private String name;

    private String subTitle;

    private Long categoryId;

    private String categoryName;

    private Long brandId;

    private String brandName;

    private String mainPic;

    private BigDecimal price;

    private BigDecimal originalPrice;

    private Integer stock;

    private Integer sales;

    private String unit;

    private Integer sort;

    /** 上架状态：1上架 0下架 */
    private Integer publishStatus;

    /** 平均评分（一位小数，无评价时为空） */
    private java.math.BigDecimal avgRating;

    /** 评价数量 */
    private Long commentCount;

    /** 最低的有货规格当前价。 */
    private BigDecimal displayPrice;

    /** 当最低价规格参与秒杀时，附带该规格的秒杀价和常规价。 */
    private BigDecimal flashPrice;
    private BigDecimal flashOriginalPrice;
    private LocalDateTime flashEndTime;

    public Long getFlashEndEpochMs() {
        return BusinessTime.toEpochMillis(flashEndTime);
    }

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
