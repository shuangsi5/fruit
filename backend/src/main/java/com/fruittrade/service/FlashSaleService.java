package com.fruittrade.service;

import com.fruittrade.domain.vo.FlashSaleVO;

import java.math.BigDecimal;
import java.util.List;

public interface FlashSaleService {

    /** 用户端：进行中的特卖列表。 */
    List<FlashSaleVO> activeList(int limit);

    /** 商家端：本商家特卖列表。 */
    List<FlashSaleVO> merchantList(Long merchantId);

    /** 根据临期商品自动生成特卖活动，返回新建数量。 */
    int generateFromExpiring();

    /** 结算取价：若商品有进行中的特卖则返回折后价，否则返回原价。 */
    BigDecimal effectivePrice(Long productId, BigDecimal originalPrice);

    /** 商家手动开启特卖。 */
    Long manualCreate(Long merchantId, Long productId, Integer discountPercent, Integer durationHours);

    /** 商家结束特卖。 */
    void end(Long merchantId, Long flashSaleId);
}
