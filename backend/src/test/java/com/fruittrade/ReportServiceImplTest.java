package com.fruittrade;

import com.fruittrade.common.BusinessException;
import com.fruittrade.common.ErrorCode;
import com.fruittrade.domain.entity.Merchant;
import com.fruittrade.domain.entity.OrderItem;
import com.fruittrade.domain.entity.Orders;
import com.fruittrade.domain.entity.Product;
import com.fruittrade.domain.vo.MerchantRankVO;
import com.fruittrade.domain.vo.OverviewVO;
import com.fruittrade.domain.vo.PlatformReportVO;
import com.fruittrade.domain.vo.SalesReportVO;
import com.fruittrade.domain.vo.TopProductVO;
import com.fruittrade.domain.vo.TrendPointVO;
import com.fruittrade.mapper.AfterSaleMapper;
import com.fruittrade.mapper.ComplaintMapper;
import com.fruittrade.mapper.InventoryMapper;
import com.fruittrade.mapper.MerchantMapper;
import com.fruittrade.mapper.OrderItemMapper;
import com.fruittrade.mapper.OrdersMapper;
import com.fruittrade.mapper.ProductMapper;
import com.fruittrade.mapper.SysUserMapper;
import com.fruittrade.service.impl.ReportServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 报表聚合服务单测（DF-4）：平台数据总览、平台销售报表、商家销售报表的口径与补零。
 * 使用 Mockito 模拟 Mapper，不依赖 MySQL。
 */
class ReportServiceImplTest {

    private OrdersMapper ordersMapper;
    private OrderItemMapper orderItemMapper;
    private ProductMapper productMapper;
    private SysUserMapper sysUserMapper;
    private MerchantMapper merchantMapper;
    private ComplaintMapper complaintMapper;
    private InventoryMapper inventoryMapper;
    private AfterSaleMapper afterSaleMapper;
    private ReportServiceImpl service;

    @BeforeEach
    void setUp() {
        ordersMapper = mock(OrdersMapper.class);
        orderItemMapper = mock(OrderItemMapper.class);
        productMapper = mock(ProductMapper.class);
        sysUserMapper = mock(SysUserMapper.class);
        merchantMapper = mock(MerchantMapper.class);
        complaintMapper = mock(ComplaintMapper.class);
        inventoryMapper = mock(InventoryMapper.class);
        afterSaleMapper = mock(AfterSaleMapper.class);
        service = new ReportServiceImpl(ordersMapper, orderItemMapper, productMapper, sysUserMapper,
                merchantMapper, complaintMapper, inventoryMapper, afterSaleMapper);
    }

    private Orders order(long id, long merchantId, String payAmount, LocalDateTime createTime, int status) {
        Orders o = new Orders();
        o.setId(id);
        o.setMerchantId(merchantId);
        o.setPayAmount(new BigDecimal(payAmount));
        o.setCreateTime(createTime);
        o.setStatus(status);
        return o;
    }

    private OrderItem item(long orderId, long productId, String productName, int quantity, String subtotal) {
        OrderItem oi = new OrderItem();
        oi.setOrderId(orderId);
        oi.setProductId(productId);
        oi.setProductName(productName);
        oi.setQuantity(quantity);
        oi.setSubtotal(new BigDecimal(subtotal));
        return oi;
    }

    private Merchant merchant(long id, String name) {
        Merchant m = new Merchant();
        m.setId(id);
        m.setMerchantName(name);
        return m;
    }

    private Product product(long id, String name) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        return p;
    }

    private TrendPointVO pointOf(PlatformReportVO report, String date) {
        return report.getTrend().stream()
                .filter(p -> date.equals(p.getDate()))
                .findFirst().orElse(null);
    }

    // ---------- platformSales：平台销售报表 ----------

    @Test
    void platformSales_aggregatesSummaryTrendRankAndTopProducts() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 3);
        Orders o1 = order(1001L, 10L, "100.00", LocalDateTime.of(2026, 12, 1, 10, 0), 2);
        Orders o2 = order(1002L, 10L, "50.00", LocalDateTime.of(2026, 12, 3, 9, 0), 3);
        Orders o3 = order(1003L, 20L, "30.00", LocalDateTime.of(2026, 12, 2, 8, 0), 5);
        when(ordersMapper.selectList(any())).thenReturn(List.of(o1, o2, o3));
        when(orderItemMapper.selectList(any())).thenReturn(List.of(
                item(1001L, 101L, "红富士", 2, "80.00"),
                item(1001L, 102L, "香蕉", 1, "20.00"),
                item(1002L, 101L, "红富士", 1, "50.00"),
                item(1003L, 103L, "橙子", 2, "30.00")));
        when(merchantMapper.selectBatchIds(any())).thenReturn(List.of(
                merchant(10L, "鲜果铺"), merchant(20L, "甜果园")));

        PlatformReportVO report = service.platformSales(start, end, "DAY");

        // 汇总口径
        assertEquals(0, report.getSummary().getTotalSales().compareTo(new BigDecimal("180.00")));
        assertEquals(3L, report.getSummary().getTotalOrders());
        assertEquals(6L, report.getSummary().getTotalUnits());
        assertEquals(0, report.getSummary().getAvgOrderAmount().compareTo(new BigDecimal("60.00")));

        // 按日趋势：空档日期也铺满
        assertEquals(3, report.getTrend().size());
        assertEquals(List.of("2026-12-01", "2026-12-02", "2026-12-03"),
                report.getTrend().stream().map(TrendPointVO::getDate).collect(Collectors.toList()));
        TrendPointVO d1 = pointOf(report, "2026-12-01");
        assertEquals(1L, d1.getOrders());
        assertEquals(0, d1.getSales().compareTo(new BigDecimal("100.00")));
        TrendPointVO d2 = pointOf(report, "2026-12-02");
        assertEquals(1L, d2.getOrders());
        assertEquals(0, d2.getSales().compareTo(new BigDecimal("30.00")));
        TrendPointVO d3 = pointOf(report, "2026-12-03");
        assertEquals(1L, d3.getOrders());
        assertEquals(0, d3.getSales().compareTo(new BigDecimal("50.00")));

        // 商家排行按销售额降序，且回填名称与件数
        assertEquals(2, report.getMerchantRank().size());
        MerchantRankVO first = report.getMerchantRank().get(0);
        assertEquals(10L, first.getMerchantId());
        assertEquals("鲜果铺", first.getMerchantName());
        assertEquals(0, first.getSales().compareTo(new BigDecimal("150.00")));
        assertEquals(2L, first.getOrders());
        assertEquals(4L, first.getUnits());
        MerchantRankVO second = report.getMerchantRank().get(1);
        assertEquals(20L, second.getMerchantId());
        assertEquals("甜果园", second.getMerchantName());
        assertEquals(0, second.getSales().compareTo(new BigDecimal("30.00")));
        assertEquals(1L, second.getOrders());
        assertEquals(2L, second.getUnits());

        // 热销商品按件数降序
        assertEquals(3, report.getTopProducts().size());
        TopProductVO top1 = report.getTopProducts().get(0);
        assertEquals(101L, top1.getProductId());
        assertEquals("红富士", top1.getProductName());
        assertEquals(3L, top1.getQuantity());
        assertEquals(0, top1.getAmount().compareTo(new BigDecimal("130.00")));
        TopProductVO top2 = report.getTopProducts().get(1);
        assertEquals(103L, top2.getProductId());
        assertEquals(2L, top2.getQuantity());
        TopProductVO top3 = report.getTopProducts().get(2);
        assertEquals(102L, top3.getProductId());
        assertEquals(1L, top3.getQuantity());
    }

    @Test
    void platformSales_weekAndMonthBuckets() {
        when(ordersMapper.selectList(any())).thenReturn(List.of());

        // 2026-12-01 为周二，所在周桶取周一 2026-11-30
        PlatformReportVO week = service.platformSales(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), "WEEK");
        assertEquals(List.of("2026-11-30", "2026-12-07", "2026-12-14"),
                week.getTrend().stream().map(TrendPointVO::getDate).collect(Collectors.toList()));
        week.getTrend().forEach(p -> {
            assertEquals(0L, p.getOrders());
            assertEquals(0, p.getSales().compareTo(BigDecimal.ZERO));
        });

        // 粒度大小写不敏感，月桶取 yyyy-MM
        PlatformReportVO month = service.platformSales(
                LocalDate.of(2026, 11, 15), LocalDate.of(2027, 1, 10), "month");
        assertEquals(List.of("2026-11", "2026-12", "2027-01"),
                month.getTrend().stream().map(TrendPointVO::getDate).collect(Collectors.toList()));
    }

    @Test
    void platformSales_unknownGranularityFallsBackToDayAndAutoFillsGaps() {
        Orders o = order(2001L, 10L, "12.50", LocalDateTime.of(2026, 12, 31, 12, 0), 1);
        when(ordersMapper.selectList(any())).thenReturn(List.of(o));
        when(orderItemMapper.selectList(any())).thenReturn(List.of());

        PlatformReportVO report = service.platformSales(
                LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 1), "YEAR");

        assertEquals(List.of("2026-12-30", "2026-12-31", "2027-01-01"),
                report.getTrend().stream().map(TrendPointVO::getDate).collect(Collectors.toList()));
        TrendPointVO filled = pointOf(report, "2026-12-30");
        assertEquals(0L, filled.getOrders());
        assertEquals(0, filled.getSales().compareTo(BigDecimal.ZERO));
        TrendPointVO hit = pointOf(report, "2026-12-31");
        assertEquals(1L, hit.getOrders());
        assertEquals(0, hit.getSales().compareTo(new BigDecimal("12.50")));
    }

    @Test
    void platformSales_defaultRangeIsLast30Days() {
        when(ordersMapper.selectList(any())).thenReturn(List.of());
        LocalDate today = LocalDate.now();

        PlatformReportVO report = service.platformSales(null, null, null);

        assertEquals(30, report.getTrend().size());
        assertEquals(today.minusDays(29).toString(), report.getTrend().get(0).getDate());
        assertEquals(today.toString(), report.getTrend().get(29).getDate());
        assertEquals(0L, report.getSummary().getTotalOrders());
        assertEquals(0, report.getSummary().getTotalSales().compareTo(BigDecimal.ZERO));
        assertEquals(0, report.getSummary().getAvgOrderAmount().compareTo(BigDecimal.ZERO));
        assertTrue(report.getMerchantRank().isEmpty());
        assertTrue(report.getTopProducts().isEmpty());
    }

    @Test
    void platformSales_invalidRangeThrows() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.platformSales(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 1), "DAY"));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("开始日期不能晚于结束日期"));
        verify(ordersMapper, never()).selectList(any());
    }

    // ---------- overview：平台数据总览 ----------

    @Test
    void overview_aggregatesSixGroupsAndZeroFillsTrend() {
        when(sysUserMapper.selectCount(any())).thenReturn(8L, 2L);
        when(merchantMapper.selectCount(any())).thenReturn(5L, 1L, 3L);
        when(afterSaleMapper.selectCount(any())).thenReturn(6L, 4L, 2L);
        when(complaintMapper.selectCount(any())).thenReturn(4L, 2L);

        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        Orders oToday = order(3001L, 10L, "80.00", todayStart.plusHours(1), 2);
        Orders oYesterday = order(3002L, 10L, "20.00", todayStart.minusHours(3), 1);
        when(ordersMapper.selectList(any())).thenReturn(List.of(oToday, oYesterday));

        OverviewVO vo = service.overview(0);

        assertEquals(8L, vo.getUsers().getTotal());
        assertEquals(2L, vo.getUsers().getNewUsers());

        assertEquals(5L, vo.getMerchants().getTotal());
        assertEquals(1L, vo.getMerchants().getPendingAudit());
        assertEquals(3L, vo.getMerchants().getActive());

        assertEquals(2L, vo.getOrders().getTotal());
        assertEquals(1L, vo.getOrders().getToday());
        assertEquals(0, vo.getOrders().getTotalSales().compareTo(new BigDecimal("100.00")));

        assertEquals(6L, vo.getAfterSales().getTotal());
        assertEquals(4L, vo.getAfterSales().getPending());
        assertEquals(2L, vo.getAfterSales().getPlatformPending());

        assertEquals(4L, vo.getComplaints().getTotal());
        assertEquals(2L, vo.getComplaints().getPending());

        // days<=0 缺省 30 天：区间每天铺满，无单日补 0
        assertEquals(30, vo.getTrend().size());
        assertEquals(today.minusDays(29).toString(), vo.getTrend().get(0).getDate());
        assertEquals(today.toString(), vo.getTrend().get(29).getDate());
        TrendPointVO first = vo.getTrend().get(0);
        assertEquals(0L, first.getOrders());
        assertEquals(0, first.getSales().compareTo(BigDecimal.ZERO));
        TrendPointVO yesterday = vo.getTrend().get(28);
        assertEquals(today.minusDays(1).toString(), yesterday.getDate());
        assertEquals(1L, yesterday.getOrders());
        assertEquals(0, yesterday.getSales().compareTo(new BigDecimal("20.00")));
        TrendPointVO last = vo.getTrend().get(29);
        assertEquals(1L, last.getOrders());
        assertEquals(0, last.getSales().compareTo(new BigDecimal("80.00")));

        // 各统计组查询次数与实现一致：用户 2、商家 3、售后 3、投诉 2
        verify(sysUserMapper, times(2)).selectCount(any());
        verify(merchantMapper, times(3)).selectCount(any());
        verify(afterSaleMapper, times(3)).selectCount(any());
        verify(complaintMapper, times(2)).selectCount(any());
    }

    @Test
    void overview_customDaysRange() {
        when(sysUserMapper.selectCount(any())).thenReturn(0L, 0L);
        when(merchantMapper.selectCount(any())).thenReturn(0L, 0L, 0L);
        when(afterSaleMapper.selectCount(any())).thenReturn(0L, 0L, 0L);
        when(complaintMapper.selectCount(any())).thenReturn(0L, 0L);
        when(ordersMapper.selectList(any())).thenReturn(new ArrayList<>());
        LocalDate today = LocalDate.now();

        OverviewVO vo = service.overview(7);

        assertEquals(7, vo.getTrend().size());
        assertEquals(today.minusDays(6).toString(), vo.getTrend().get(0).getDate());
        assertEquals(today.toString(), vo.getTrend().get(6).getDate());
    }

    // ---------- sales：商家销售报表（原有能力回归） ----------

    @Test
    void sales_merchantReportAggregatesDailyAndTopProducts() {
        Orders o1 = order(4001L, 10L, "60.00", LocalDateTime.of(2026, 12, 1, 9, 0), 2);
        Orders o2 = order(4002L, 10L, "40.00", LocalDateTime.of(2026, 12, 1, 10, 0), 3);
        when(ordersMapper.selectList(any())).thenReturn(List.of(o1, o2));
        when(orderItemMapper.selectList(any())).thenReturn(List.of(
                item(4001L, 101L, "红富士", 2, "60.00"),
                item(4002L, 102L, "香蕉", 5, "40.00")));
        when(productMapper.selectById(101L)).thenReturn(product(101L, "红富士"));
        when(productMapper.selectById(102L)).thenReturn(product(102L, "香蕉"));

        SalesReportVO report = service.sales(10L);

        assertEquals(0, report.getTotalSales().compareTo(new BigDecimal("100.00")));
        assertEquals(2L, report.getTotalOrders());
        assertEquals(7L, report.getTotalItems());
        assertEquals(1, report.getDailySales().size());
        assertEquals("2026-12-01", report.getDailySales().get(0).getDate());
        assertEquals(0, report.getDailySales().get(0).getAmount().compareTo(new BigDecimal("100.00")));
        assertEquals(2L, report.getDailySales().get(0).getOrders());

        assertEquals(2, report.getTopProducts().size());
        assertEquals(102L, report.getTopProducts().get(0).getProductId());
        assertEquals("香蕉", report.getTopProducts().get(0).getProductName());
        assertEquals(5L, report.getTopProducts().get(0).getQuantity());
        assertEquals(101L, report.getTopProducts().get(1).getProductId());
        assertEquals(2L, report.getTopProducts().get(1).getQuantity());
    }
}
