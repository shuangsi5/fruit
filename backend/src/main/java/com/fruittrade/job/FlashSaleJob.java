package com.fruittrade.job;

import com.fruittrade.service.FlashSaleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** 临期特卖自动生成任务：每日 02:30 扫描临期商品并建立限时折扣。 */
@Slf4j
@Component
public class FlashSaleJob {

    private final FlashSaleService flashSaleService;

    @Value("${flash-sale.auto-generate:true}")
    private boolean enabled;

    public FlashSaleJob(FlashSaleService flashSaleService) {
        this.flashSaleService = flashSaleService;
    }

    @Scheduled(cron = "${flash-sale.generate-cron:0 30 2 * * ?}")
    public void generate() {
        if (!enabled) {
            return;
        }
        try {
            int created = flashSaleService.generateFromExpiring();
            log.info("临期特卖生成任务完成，新建 {} 个活动", created);
        } catch (Exception e) {
            log.error("临期特卖生成任务失败", e);
        }
    }
}
