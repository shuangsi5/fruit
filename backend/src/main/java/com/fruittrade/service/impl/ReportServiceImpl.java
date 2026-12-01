package com.fruittrade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fruittrade.common.BusinessException;
import com.fruittrade.common.ErrorCode;
import com.fruittrade.domain.entity.*;
import com.fruittrade.domain.vo.*;
import com.fruittrade.mapper.*;
import com.fruittrade.service.ReportService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 报表服务实现（商家销售报表、平台数据总览）。
 */
@Service
public class ReportServiceImpl implements ReportService {

    private final OrdersMapper ordersMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final SysUserMapper sysUserMapper;
    private final MerchantMapper merchantMapper;
    private final ComplaintMapper complaintMapper;
    private final InventoryMapper inventoryMapper;

    /** 售后单聚合数据源：平台待介入量统计 ~~~ */
    private final AfterSaleMapper afterSaleMapper;

    public ReportServiceImpl(OrdersMapper ordersMapper, OrderItemMapper orderItemMapper,
                             ProductMapper productMapper, SysUserMapper sysUserMapper,
                             MerchantMapper merchantMapper, ComplaintMapper complaintMapper,
                             InventoryMapper inventoryMapper,
                             AfterSaleMapper afterSaleMapper) { // ~~~
        this.ordersMapper = ordersMapper;
        this.orderItemMapper = orderItemMapper;
        this.productMapper = productMapper;
        this.sysUserMapper = sysUserMapper;
        this.merchantMapper = merchantMapper;
        this.complaintMapper = complaintMapper;
        this.inventoryMapper = inventoryMapper;
        this.afterSaleMapper = afterSaleMapper; // ~~~
    }

    @Override
    public SalesReportVO sales(Long merchantId) {
        // 有效销售订单：状态 1/2/3/5（已支付）
        List<Orders> paid = ordersMapper.selectList(
                new LambdaQueryWrapper<Orders>()
                        .eq(Orders::getMerchantId, merchantId)
                        .in(Orders::getStatus, 1, 2, 3, 5)
                        .eq(Orders::getDeleted, 0));
        BigDecimal totalSales = paid.stream()
                .map(o -> o.getPayAmount() == null ? BigDecimal.ZERO : o.getPayAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 按日聚合
        Map<String, DailyAgg> dailyMap = new LinkedHashMap<>();
        for (Orders o : paid) {
            if (o.getCreateTime() == null) continue;
            String date = o.getCreateTime().toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
            DailyAgg agg = dailyMap.computeIfAbsent(date, k -> new DailyAgg());
            agg.amount = agg.amount.add(o.getPayAmount() == null ? BigDecimal.ZERO : o.getPayAmount());
            agg.orders++;
        }
        List<DailySalesVO> daily = dailyMap.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> {
                    DailySalesVO vo = new DailySalesVO();
                    vo.setDate(e.getKey());
                    vo.setAmount(e.getValue().amount);
                    vo.setOrders(e.getValue().orders);
                    return vo;
                }).collect(Collectors.toList());

        // 热销商品 Top5
        List<Long> orderIds = paid.stream().map(Orders::getId).collect(Collectors.toList());
        Map<Long, TopProductVO> topMap = new HashMap<>();
        if (!orderIds.isEmpty()) {
            List<OrderItem> items = orderItemMapper.selectList(
                    new LambdaQueryWrapper<OrderItem>().in(OrderItem::getOrderId, orderIds));
            for (OrderItem oi : items) {
                TopProductVO vo = topMap.computeIfAbsent(oi.getProductId(), k -> {
                    TopProductVO t = new TopProductVO();
                    t.setProductId(oi.getProductId());
                    Product p = productMapper.selectById(oi.getProductId());
                    t.setProductName(p == null ? oi.getProductName() : p.getName());
                    t.setQuantity(0L);
                    t.setAmount(BigDecimal.ZERO);
                    return t;
                });
                vo.setQuantity(vo.getQuantity() + (oi.getQuantity() == null ? 0 : oi.getQuantity()));
                vo.setAmount(vo.getAmount().add(oi.getSubtotal() == null ? BigDecimal.ZERO : oi.getSubtotal()));
            }
        }
        List<TopProductVO> top = topMap.values().stream()
                .sorted((a, b) -> Long.compare(b.getQuantity(), a.getQuantity()))
                .limit(5).collect(Collectors.toList());

        SalesReportVO report = new SalesReportVO();
        report.setTotalSales(totalSales);
        report.setTotalOrders((long) paid.size());
        report.setTotalItems(top.stream().mapToLong(TopProductVO::getQuantity).sum());
        report.setDailySales(daily);
        report.setTopProducts(top);
        return report;
    }

    /**
     * 平台数据总览：按契约 6.7 输出分组统计 + 按日趋势（DF-4 多源数据聚合）。 ~~~
     */
    @Override
    public OverviewVO overview(int days) {
        int span = days <= 0 ? 30 : days;
        LocalDate today = LocalDate.now();
        LocalDate startDay = today.minusDays(span - 1L);
        LocalDateTime startTime = startDay.atStartOfDay();

        OverviewVO vo = new OverviewVO();

        // 用户：总数 + 区间新增（按契约只统计普通用户） ~~~
        UserStatVO users = new UserStatVO();
        users.setTotal(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, "USER")
                .eq(SysUser::getDeleted, 0)));
        users.setNewUsers(sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getRole, "USER")
                .eq(SysUser::getDeleted, 0)
                .ge(SysUser::getCreateTime, startTime)));
        vo.setUsers(users);

        // 商家：总数 / 待审核 / 营业中（营业中 = 审核通过且未停业） ~~~
        MerchantStatVO merchants = new MerchantStatVO();
        merchants.setTotal(merchantMapper.selectCount(new LambdaQueryWrapper<Merchant>()
                .eq(Merchant::getDeleted, 0)));
        merchants.setPendingAudit(merchantMapper.selectCount(new LambdaQueryWrapper<Merchant>()
                .eq(Merchant::getAuditStatus, 0)
                .eq(Merchant::getDeleted, 0)));
        merchants.setActive(merchantMapper.selectCount(new LambdaQueryWrapper<Merchant>()
                .eq(Merchant::getAuditStatus, 1)
                .eq(Merchant::getStatus, 1)
                .eq(Merchant::getDeleted, 0)));
        vo.setMerchants(merchants);

        // 订单：只聚合已支付有效订单（1/2/3/5），与商家报表口径一致 ~~~
        List<Orders> paid = ordersMapper.selectList(new LambdaQueryWrapper<Orders>()
                .in(Orders::getStatus, 1, 2, 3, 5)
                .eq(Orders::getDeleted, 0));
        OrderStatVO orders = new OrderStatVO();
        orders.setTotal((long) paid.size());
        orders.setTotalSales(paid.stream()
                .map(o -> o.getPayAmount() == null ? BigDecimal.ZERO : o.getPayAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        orders.setToday(paid.stream()
                .filter(o -> o.getCreateTime() != null && !o.getCreateTime().isBefore(today.atStartOfDay()))
                .count());
        vo.setOrders(orders);

        // 售后：总数 / 待处理（待审核 0 + 平台介入中 5） / 平台待介入（平台介入为本流新增状态） ~~~
        AfterSaleStatVO afterSales = new AfterSaleStatVO();
        afterSales.setTotal(afterSaleMapper.selectCount(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getDeleted, 0)));
        afterSales.setPending(afterSaleMapper.selectCount(new LambdaQueryWrapper<AfterSale>()
                .in(AfterSale::getStatus, 0, 5)
                .eq(AfterSale::getDeleted, 0)));
        afterSales.setPlatformPending(afterSaleMapper.selectCount(new LambdaQueryWrapper<AfterSale>()
                .eq(AfterSale::getStatus, 5)
                .eq(AfterSale::getDeleted, 0)));
        vo.setAfterSales(afterSales);

        // 投诉：总数 / 待处理（待处理 = status 0） ~~~
        ComplaintStatVO complaints = new ComplaintStatVO();
        complaints.setTotal(complaintMapper.selectCount(new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getDeleted, 0)));
        complaints.setPending(complaintMapper.selectCount(new LambdaQueryWrapper<Complaint>()
                .eq(Complaint::getStatus, 0)
                .eq(Complaint::getDeleted, 0)));
        vo.setComplaints(complaints);

        // 按日趋势：先铺满区间内每一天，缺失日期补 0，保证折线图横轴连续 ~~~
        Map<String, DailyAgg> dailyMap = new LinkedHashMap<>();
        for (int i = 0; i < span; i++) {
            dailyMap.put(startDay.plusDays(i).toString(), new DailyAgg());
        }
        for (Orders o : paid) {
            if (o.getCreateTime() == null) continue;
            DailyAgg agg = dailyMap.get(o.getCreateTime().toLocalDate().toString());
            if (agg == null) continue;
            agg.amount = agg.amount.add(o.getPayAmount() == null ? BigDecimal.ZERO : o.getPayAmount());
            agg.orders++;
        }
        vo.setTrend(dailyMap.entrySet().stream().map(e -> {
            TrendPointVO point = new TrendPointVO();
            point.setDate(e.getKey());
            point.setOrders(e.getValue().orders);
            point.setSales(e.getValue().amount);
            return point;
        }).collect(Collectors.toList()));

        return vo;
    }

    /**
     * 平台销售报表：跨商家、跨订单、跨商品明细的聚合（DF-4「4 数据聚合 → 5 报表生成」）。 ~~~
     */
    @Override
    public PlatformReportVO platformSales(LocalDate startDate, LocalDate endDate, String granularity) {
        LocalDate start = startDate == null ? LocalDate.now().minusDays(29) : startDate;
        LocalDate end = endDate == null ? LocalDate.now() : endDate;
        if (start.isAfter(end)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "开始日期不能晚于结束日期");
        }
        String grain = normalizeGranularity(granularity);

        List<Orders> paid = ordersMapper.selectList(new LambdaQueryWrapper<Orders>()
                .in(Orders::getStatus, 1, 2, 3, 5)
                .eq(Orders::getDeleted, 0)
                .ge(Orders::getCreateTime, start.atStartOfDay())
                .lt(Orders::getCreateTime, end.plusDays(1).atStartOfDay()));

        BigDecimal totalSales = BigDecimal.ZERO;
        Map<String, TrendPointVO> trendMap = seedTrend(start, end, grain);
        Map<Long, MerchantRankVO> rankMap = new HashMap<>();
        Map<Long, TopProductVO> productMap = new HashMap<>();
        long totalUnits = 0L;

        List<Long> orderIds = new ArrayList<>();
        for (Orders o : paid) {
            if (o.getId() != null) orderIds.add(o.getId());
            BigDecimal amount = o.getPayAmount() == null ? BigDecimal.ZERO : o.getPayAmount();
            totalSales = totalSales.add(amount);

            // 订单维度：趋势 + 商家排行 ~~~
            if (o.getCreateTime() != null) {
                TrendPointVO point = trendMap.get(bucketKey(o.getCreateTime().toLocalDate(), grain));
                if (point != null) {
                    point.setOrders(point.getOrders() + 1);
                    point.setSales(point.getSales().add(amount));
                }
            }
            MerchantRankVO rank = rankMap.computeIfAbsent(o.getMerchantId(), k -> {
                MerchantRankVO r = new MerchantRankVO();
                r.setMerchantId(k);
                r.setSales(BigDecimal.ZERO);
                r.setOrders(0L);
                r.setUnits(0L);
                return r;
            });
            rank.setSales(rank.getSales().add(amount));
            rank.setOrders(rank.getOrders() + 1);
        }

        // 明细维度：销售件数 + 热销商品 + 商家件数 ~~~
        if (!orderIds.isEmpty()) {
            Map<Long, Orders> orderIndex = paid.stream()
                    .filter(o -> o.getId() != null)
                    .collect(Collectors.toMap(Orders::getId, o -> o, (a, b) -> a));
            List<OrderItem> items = orderItemMapper.selectList(
                    new LambdaQueryWrapper<OrderItem>().in(OrderItem::getOrderId, orderIds));
            for (OrderItem oi : items) {
                long qty = oi.getQuantity() == null ? 0 : oi.getQuantity();
                BigDecimal subtotal = oi.getSubtotal() == null ? BigDecimal.ZERO : oi.getSubtotal();
                totalUnits += qty;

                TopProductVO item = productMap.computeIfAbsent(oi.getProductId(), k -> {
                    TopProductVO t = new TopProductVO();
                    t.setProductId(k);
                    t.setProductName(oi.getProductName());
                    t.setQuantity(0L);
                    t.setAmount(BigDecimal.ZERO);
                    return t;
                });
                item.setQuantity(item.getQuantity() + qty);
                item.setAmount(item.getAmount().add(subtotal));

                Orders order = orderIndex.get(oi.getOrderId());
                if (order != null && order.getMerchantId() != null) {
                    MerchantRankVO rank = rankMap.get(order.getMerchantId());
                    if (rank != null) {
                        rank.setUnits(rank.getUnits() + qty);
                    }
                }
            }
        }

        PlatformReportSummaryVO summary = new PlatformReportSummaryVO();
        summary.setTotalSales(totalSales);
        summary.setTotalOrders((long) paid.size());
        summary.setTotalUnits(totalUnits);
        summary.setAvgOrderAmount(paid.isEmpty() ? BigDecimal.ZERO
                : totalSales.divide(BigDecimal.valueOf(paid.size()), 2, RoundingMode.HALF_UP));

        fillMerchantNames(rankMap);

        PlatformReportVO report = new PlatformReportVO();
        report.setSummary(summary);
        report.setTrend(new ArrayList<>(trendMap.values()));
        report.setMerchantRank(rankMap.values().stream()
                .sorted((a, b) -> b.getSales().compareTo(a.getSales()))
                .limit(10).collect(Collectors.toList()));
        report.setTopProducts(productMap.values().stream()
                .sorted((a, b) -> Long.compare(b.getQuantity(), a.getQuantity()))
                .limit(10).collect(Collectors.toList()));
        return report;
    }

    /** 粒度归一化：非 DAY/WEEK/MONTH 时按 DAY 处理 ~~~ */
    private String normalizeGranularity(String granularity) {
        if (granularity == null) {
            return "DAY";
        }
        String g = granularity.trim().toUpperCase(Locale.ROOT);
        return switch (g) {
            case "WEEK", "MONTH" -> g;
            default -> "DAY";
        };
    }

    /** 把日期折算到所在粒度的桶：按周取周一、按月取 1 号 ~~~ */
    private LocalDate bucketOf(LocalDate date, String grain) {
        return switch (grain) {
            case "WEEK" -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "MONTH" -> date.withDayOfMonth(1);
            default -> date;
        };
    }

    /** 桶的展示键：按日/按周为 yyyy-MM-dd，按月为 yyyy-MM ~~~ */
    private String bucketKey(LocalDate date, String grain) {
        LocalDate bucket = bucketOf(date, grain);
        return "MONTH".equals(grain)
                ? bucket.format(DateTimeFormatter.ofPattern("yyyy-MM"))
                : bucket.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    /** 预置趋势桶并补 0，保证空档期也出现在横轴上 ~~~ */
    private Map<String, TrendPointVO> seedTrend(LocalDate start, LocalDate end, String grain) {
        Map<String, TrendPointVO> map = new LinkedHashMap<>();
        LocalDate cursor = bucketOf(start, grain);
        while (!cursor.isAfter(end)) {
            TrendPointVO point = new TrendPointVO();
            point.setDate(bucketKey(cursor, grain));
            point.setOrders(0L);
            point.setSales(BigDecimal.ZERO);
            point.setUnits(0L);
            map.put(point.getDate(), point);
            cursor = switch (grain) {
                case "WEEK" -> cursor.plusWeeks(1);
                case "MONTH" -> cursor.plusMonths(1);
                default -> cursor.plusDays(1);
            };
        }
        return map;
    }

    /** 批量补商家名称，避免排行里只有 ID ~~~ */
    private void fillMerchantNames(Map<Long, MerchantRankVO> rankMap) {
        List<Long> ids = rankMap.keySet().stream().filter(Objects::nonNull).collect(Collectors.toList());
        if (ids.isEmpty()) {
            return;
        }
        for (Merchant merchant : merchantMapper.selectBatchIds(ids)) {
            MerchantRankVO rank = rankMap.get(merchant.getId());
            if (rank != null) {
                rank.setMerchantName(merchant.getMerchantName());
            }
        }
    }

    private static class DailyAgg {
        BigDecimal amount = BigDecimal.ZERO;
        long orders = 0;
    }
}
