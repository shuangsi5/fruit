package com.fruittrade.job;

import com.fruittrade.service.AdminAfterSaleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 售后超时扫描任务：商家超过处理时限未响应的售后单，自动转入平台介入（DFD-4 异常分支）。 ~~~
 */
@Slf4j
@Component
public class AfterSaleTimeoutJob {

    private final AdminAfterSaleService adminAfterSaleService;

    @Value("${after-sale.timeout-scan-enabled:true}")
    private boolean enabled;

    public AfterSaleTimeoutJob(AdminAfterSaleService adminAfterSaleService) {
        this.adminAfterSaleService = adminAfterSaleService;
    }

    /** 每小时整点扫描一次，可用 after-sale.timeout-cron 覆盖 ~~~ */
    @Scheduled(cron = "${after-sale.timeout-cron:0 0 * * * ?}")
    public void scan() {
        if (!enabled) {
            return;
        }
        try {
            int count = adminAfterSaleService.markTimeoutCases();
            if (count > 0) {
                log.info("售后超时扫描完成，{} 条售后单转平台介入", count);
            }
        } catch (Exception e) {
            log.error("售后超时扫描任务执行失败", e);
        }
    }
}
