package com.fruittrade.engine;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** 新鲜度计算（纯计算，便于单测）：剩余天数与剩余保质期百分比。 */
@Component
public class FreshnessCalculator {

    public int remainingDays(LocalDate productionDate, int shelfLifeDays, LocalDate today) {
        if (productionDate == null || shelfLifeDays <= 0) {
            return -1;
        }
        return shelfLifeDays - (int) ChronoUnit.DAYS.between(productionDate, today);
    }

    /** 剩余保质期百分比，0-100，向下取整。 */
    public int freshnessPercent(LocalDate productionDate, int shelfLifeDays, LocalDate today) {
        int remaining = remainingDays(productionDate, shelfLifeDays, today);
        if (remaining < 0) {
            return 0;
        }
        if (shelfLifeDays <= 0) {
            return 0;
        }
        return Math.min(100, (int) Math.floor(remaining * 100.0 / shelfLifeDays));
    }

    /** 四级状态：0正常 1注意 2警告 3严重（与预警引擎口径一致）。 */
    public int level(int remainingDays) {
        if (remainingDays > 30) {
            return 0;
        }
        if (remainingDays > 7) {
            return 1;
        }
        if (remainingDays > 3) {
            return 2;
        }
        return 3;
    }
}
