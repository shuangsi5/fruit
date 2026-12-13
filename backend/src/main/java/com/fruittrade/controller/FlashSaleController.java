package com.fruittrade.controller;

import com.fruittrade.common.Result;
import com.fruittrade.domain.vo.FlashSaleVO;
import com.fruittrade.security.SecurityUtils;
import com.fruittrade.service.FlashSaleService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 临期特卖：用户端专区 + 商家端管理。 */
@RestController
@RequestMapping("/api/flash-sales")
public class FlashSaleController {

    private final FlashSaleService flashSaleService;

    public FlashSaleController(FlashSaleService flashSaleService) {
        this.flashSaleService = flashSaleService;
    }

    /** 用户端：进行中的临期特卖（公开接口，未登录也可浏览）。 */
    @GetMapping
    public Result<List<FlashSaleVO>> active(
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        return Result.ok(flashSaleService.activeList(limit));
    }

    @GetMapping("/mine")
    public Result<List<FlashSaleVO>> mine() {
        return Result.ok(flashSaleService.merchantList(SecurityUtils.getMerchantId()));
    }

    @PostMapping
    public Result<Long> create(@RequestBody CreateRequest body) {
        return Result.ok(flashSaleService.manualCreate(SecurityUtils.getMerchantId(),
                body.productId(), body.discountPercent(), body.durationHours()));
    }

    @PostMapping("/{id}/end")
    public Result<Map<String, Object>> end(@PathVariable Long id) {
        flashSaleService.end(SecurityUtils.getMerchantId(), id);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        return Result.ok(data);
    }

    public record CreateRequest(Long productId, Integer discountPercent, Integer durationHours) {
    }
}
