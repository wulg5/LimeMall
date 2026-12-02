package com.limemall.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.limemall.common.BusinessException;
import com.limemall.common.PageResult;
import com.limemall.dto.FlashSaleSaveDTO;
import com.limemall.entity.PmsProduct;
import com.limemall.entity.PmsSku;
import com.limemall.entity.SmsFlashSale;
import com.limemall.mapper.PmsProductMapper;
import com.limemall.mapper.PmsSkuMapper;
import com.limemall.mapper.SmsFlashSaleMapper;
import com.limemall.vo.FlashSaleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 秒杀活动服务：后台管理 + 前台生效价格解析。
 * 秒杀价为服务端权威价：下单时由本服务解析，前端展示价仅作参考。
 */
@Service
@RequiredArgsConstructor
public class FlashSaleService {

    private final SmsFlashSaleMapper flashSaleMapper;
    private final PmsSkuMapper skuMapper;
    private final PmsProductMapper productMapper;

    /** 后台分页 */
    public PageResult<SmsFlashSale> page(long pageNum, long pageSize) {
        return PageResult.of(flashSaleMapper.selectAdminPage(new Page<>(pageNum, pageSize)));
    }

    public PageResult<ProductOption> productOptions(long pageNum, long pageSize, String name) {
        Page<PmsProduct> page = productMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<PmsProduct>()
                        .select(PmsProduct::getId, PmsProduct::getName)
                        .like(StringUtils.hasText(name), PmsProduct::getName, name)
                        .orderByDesc(PmsProduct::getId));
        return PageResult.of(page, page.getRecords().stream()
                .map(product -> new ProductOption(product.getId(), product.getName())).toList());
    }

    public List<PmsSku> skuOptions(Long productId) {
        if (!productMapper.exists(new LambdaQueryWrapper<PmsProduct>().eq(PmsProduct::getId, productId))) {
            throw new BusinessException("商品不存在或已删除");
        }
        return skuMapper.selectList(new LambdaQueryWrapper<PmsSku>()
                .select(PmsSku::getId, PmsSku::getSpecs, PmsSku::getPrice, PmsSku::getStock)
                .eq(PmsSku::getProductId, productId)
                .orderByAsc(PmsSku::getId));
    }

    /** 新增/编辑 */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void save(FlashSaleSaveDTO dto) {
        PmsSku reference = skuMapper.selectOne(new LambdaQueryWrapper<PmsSku>()
                .select(PmsSku::getProductId)
                .eq(PmsSku::getId, dto.getSkuId()));
        if (reference == null) {
            throw new BusinessException("SKU 不存在");
        }
        // 与商品编辑和删除串行，持锁后重新读取规格和价格。
        Long productId = reference.getProductId();
        productMapper.lockById(productId);
        PmsSku sku = skuMapper.selectById(dto.getSkuId());
        if (sku == null || !productMapper.exists(new LambdaQueryWrapper<PmsProduct>().eq(PmsProduct::getId, productId))) {
            throw new BusinessException("SKU 不存在或已删除");
        }
        if (dto.getProductId() != null && !productId.equals(dto.getProductId())) {
            throw new BusinessException("所选 SKU 不属于该商品");
        }
        if (!Integer.valueOf(0).equals(dto.getStatus()) && dto.getFlashPrice().compareTo(sku.getPrice()) >= 0) {
            throw new BusinessException("秒杀价必须低于该 SKU 的当前售价");
        }
        if (!dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new BusinessException("结束时间必须晚于开始时间");
        }
        Long conflict = flashSaleMapper.selectCount(new LambdaQueryWrapper<SmsFlashSale>()
                .eq(SmsFlashSale::getSkuId, dto.getSkuId())
                .ne(dto.getId() != null, SmsFlashSale::getId, dto.getId()));
        if (conflict > 0) {
            throw new BusinessException("该 SKU 已存在秒杀活动");
        }
        SmsFlashSale flash = new SmsFlashSale();
        flash.setId(dto.getId());
        flash.setName(dto.getName());
        flash.setSkuId(dto.getSkuId());
        flash.setFlashPrice(dto.getFlashPrice());
        flash.setPerUserLimit(dto.getPerUserLimit() == null ? 1 : dto.getPerUserLimit());
        flash.setStartTime(dto.getStartTime());
        flash.setEndTime(dto.getEndTime());
        flash.setStatus(dto.getStatus());
        if (dto.getId() == null) {
            flashSaleMapper.insert(flash);
        } else if (flashSaleMapper.updateById(flash) == 0 && flashSaleMapper.selectById(dto.getId()) == null) {
            throw new BusinessException("秒杀活动不存在或已删除");
        }
    }

    /** 调用方持有商品行锁，并在删除 SKU 的同一事务内执行。 */
    void disableForSkus(Collection<Long> skuIds) {
        if (!skuIds.isEmpty()) {
            flashSaleMapper.update(null, new LambdaUpdateWrapper<SmsFlashSale>()
                    .in(SmsFlashSale::getSkuId, skuIds)
                    .eq(SmsFlashSale::getStatus, 1)
                    .set(SmsFlashSale::getStatus, 0));
        }
    }

    public void delete(Long id) {
        flashSaleMapper.deleteById(id);
    }

    /** 当前生效的秒杀活动列表（含商品信息，供前台展示） */
    public List<FlashSaleVO> activeList() {
        List<SmsFlashSale> flashes = activeFlashes();
        if (flashes.isEmpty()) {
            return List.of();
        }
        Map<Long, PmsSku> skuMap = skuMapper.selectBatchIds(
                        flashes.stream().map(SmsFlashSale::getSkuId).toList())
                .stream().collect(Collectors.toMap(PmsSku::getId, Function.identity()));
        Map<Long, PmsProduct> productMap = productMapper.selectBatchIds(
                        skuMap.values().stream().map(PmsSku::getProductId).distinct().toList())
                .stream().collect(Collectors.toMap(PmsProduct::getId, Function.identity()));
        return flashes.stream().map(flash -> {
            PmsSku sku = skuMap.get(flash.getSkuId());
            if (sku == null) {
                return null;
            }
            PmsProduct product = productMap.get(sku.getProductId());
            if (product == null || product.getPublishStatus() == null || product.getPublishStatus() != 1) {
                return null;
            }
            FlashSaleVO vo = new FlashSaleVO();
            vo.setId(flash.getId());
            vo.setName(flash.getName());
            vo.setSkuId(sku.getId());
            vo.setSkuSpecs(sku.getSpecs());
            vo.setProductId(product.getId());
            vo.setProductName(product.getName());
            vo.setMainPic(product.getMainPic());
            vo.setOriginalPrice(sku.getPrice());
            vo.setFlashPrice(flash.getFlashPrice());
            vo.setEndTime(flash.getEndTime());
            return vo;
        }).filter(Objects::nonNull).toList();
    }

    /** SKU → 生效秒杀（下单价格与详情展示共用） */
    public Map<Long, SmsFlashSale> activeSkuMap(Collection<Long> skuIds) {
        if (skuIds == null || skuIds.isEmpty()) {
            return Map.of();
        }
        return flashSaleMapper.selectActiveDiscounts(LocalDateTime.now(), skuIds)
                .stream().collect(Collectors.toMap(SmsFlashSale::getSkuId, Function.identity()));
    }

    private List<SmsFlashSale> activeFlashes() {
        return flashSaleMapper.selectActiveDiscounts(LocalDateTime.now(), null);
    }

    public record ProductOption(Long id, String name) {}
}
