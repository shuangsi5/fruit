package com.fruittrade;

import com.fruittrade.common.BusinessException;
import com.fruittrade.common.ErrorCode;
import com.fruittrade.domain.dto.AuditDTO;
import com.fruittrade.domain.entity.AfterSale;
import com.fruittrade.domain.entity.AuditRecord;
import com.fruittrade.mapper.AfterSaleMapper;
import com.fruittrade.mapper.AuditRecordMapper;
import com.fruittrade.mapper.MerchantMapper;
import com.fruittrade.mapper.OrdersMapper;
import com.fruittrade.mapper.SysUserMapper;
import com.fruittrade.service.impl.AdminAfterSaleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 平台售后介入服务单测（DF-4）：状态流转约束、平台裁决、超时批量转入与 audit_record 留痕。
 * 使用 Mockito 模拟 Mapper，不依赖 MySQL。
 */
class AdminAfterSaleServiceTest {

    private AfterSaleMapper afterSaleMapper;
    private OrdersMapper ordersMapper;
    private SysUserMapper sysUserMapper;
    private MerchantMapper merchantMapper;
    private AuditRecordMapper auditRecordMapper;
    private AdminAfterSaleServiceImpl service;

    @BeforeEach
    void setUp() {
        afterSaleMapper = mock(AfterSaleMapper.class);
        ordersMapper = mock(OrdersMapper.class);
        sysUserMapper = mock(SysUserMapper.class);
        merchantMapper = mock(MerchantMapper.class);
        auditRecordMapper = mock(AuditRecordMapper.class);
        service = new AdminAfterSaleServiceImpl(afterSaleMapper, ordersMapper,
                sysUserMapper, merchantMapper, auditRecordMapper);
    }

    private AfterSale newAfterSale(long id, int status) {
        AfterSale as = new AfterSale();
        as.setId(id);
        as.setStatus(status);
        as.setDeleted(0);
        as.setCreateTime(LocalDateTime.now().minusHours(50));
        return as;
    }

    private AuditRecord captureSingleAudit() {
        ArgumentCaptor<AuditRecord> captor = ArgumentCaptor.forClass(AuditRecord.class);
        verify(auditRecordMapper, times(1)).insert(captor.capture());
        return captor.getValue();
    }

    // ---------- intervene：平台主动介入 ----------

    @Test
    void intervene_pending_movesToPlatformAndWritesRecord() {
        AfterSale as = newAfterSale(1L, 0);
        when(afterSaleMapper.selectById(1L)).thenReturn(as);

        Map<String, Object> result = service.intervene(1L, null, 9L);

        assertEquals(1L, result.get("afterSaleId"));
        assertEquals(5, result.get("status"));
        assertEquals("平台介入中", result.get("statusText"));
        assertEquals(5, as.getStatus().intValue());
        assertEquals(9L, as.getHandlerId());
        assertEquals("商家超时未处理，平台介入", as.getHandleRemark());
        assertNotNull(as.getHandleTime());
        verify(afterSaleMapper).updateById(as);

        AuditRecord record = captureSingleAudit();
        assertEquals("AFTER_SALE", record.getBizType());
        assertEquals(1L, record.getBizId());
        assertEquals(9L, record.getAuditorId());
        assertEquals("INTERVENE", record.getAction());
        assertEquals(0, record.getBeforeStatus().intValue());
        assertEquals(5, record.getAfterStatus().intValue());
        assertEquals("商家超时未处理，平台介入", record.getRemark());
    }

    @Test
    void intervene_rejectedStatusAllowedAndKeepsCustomRemark() {
        AfterSale as = newAfterSale(2L, 4);
        when(afterSaleMapper.selectById(2L)).thenReturn(as);

        Map<String, Object> result = service.intervene(2L, "  用户申诉  ", 9L);

        assertEquals(5, result.get("status"));
        assertEquals("用户申诉", as.getHandleRemark());
        AuditRecord record = captureSingleAudit();
        assertEquals(4, record.getBeforeStatus().intValue());
        assertEquals(5, record.getAfterStatus().intValue());
    }

    @Test
    void intervene_invalidStatusRejected() {
        AfterSale as = newAfterSale(3L, 1);
        when(afterSaleMapper.selectById(3L)).thenReturn(as);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.intervene(3L, "介入", 9L));

        assertEquals(ErrorCode.BIZ_FAILED.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("仅待审核或已驳回"));
        assertEquals(1, as.getStatus().intValue());
        verify(afterSaleMapper, never()).updateById(any(AfterSale.class));
        verify(auditRecordMapper, never()).insert(any(AuditRecord.class));
    }

    @Test
    void intervene_notFoundThrows() {
        when(afterSaleMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.intervene(99L, "介入", 9L));

        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("售后单不存在"));
    }

    // ---------- arbitrate：平台裁决 ----------

    @Test
    void arbitrate_approve_movesToApproved() {
        AfterSale as = newAfterSale(10L, 5);
        when(afterSaleMapper.selectById(10L)).thenReturn(as);
        AuditDTO dto = new AuditDTO();
        dto.setAction("APPROVE");
        dto.setRemark("核实属实，同意退款");

        Map<String, Object> result = service.arbitrate(10L, dto, 9L);

        assertEquals(1, result.get("status"));
        assertEquals("审核通过", result.get("statusText"));
        assertEquals(1, as.getStatus().intValue());
        assertEquals("【平台裁决】核实属实，同意退款", as.getHandleRemark());
        assertEquals(9L, as.getHandlerId());
        verify(afterSaleMapper).updateById(as);

        AuditRecord record = captureSingleAudit();
        assertEquals("APPROVE", record.getAction());
        assertEquals(5, record.getBeforeStatus().intValue());
        assertEquals(1, record.getAfterStatus().intValue());
        assertEquals("【平台裁决】核实属实，同意退款", record.getRemark());
    }

    @Test
    void arbitrate_rejectByAction_movesToRejected() {
        AfterSale as = newAfterSale(11L, 5);
        when(afterSaleMapper.selectById(11L)).thenReturn(as);
        AuditDTO dto = new AuditDTO();
        dto.setAction("REJECT");
        dto.setHandleRemark("凭证不足，驳回");

        Map<String, Object> result = service.arbitrate(11L, dto, 9L);

        assertEquals(4, result.get("status"));
        assertEquals("已驳回", result.get("statusText"));
        assertEquals(4, as.getStatus().intValue());
        assertEquals("【平台裁决】凭证不足，驳回", as.getHandleRemark());
        AuditRecord record = captureSingleAudit();
        assertEquals("REJECT", record.getAction());
        assertEquals(4, record.getAfterStatus().intValue());
    }

    @Test
    void arbitrate_numericStatusWinsAndPendingStatusAllowed() {
        AfterSale as = newAfterSale(12L, 0);
        when(afterSaleMapper.selectById(12L)).thenReturn(as);
        AuditDTO dto = new AuditDTO();
        dto.setStatus(1);
        dto.setAction("REJECT");
        dto.setRemark("平台直接裁决通过");

        Map<String, Object> result = service.arbitrate(12L, dto, 9L);

        assertEquals(1, result.get("status"));
        assertEquals(1, as.getStatus().intValue());
        AuditRecord record = captureSingleAudit();
        assertEquals("APPROVE", record.getAction());
        assertEquals(0, record.getBeforeStatus().intValue());
        assertEquals(1, record.getAfterStatus().intValue());
    }

    @Test
    void arbitrate_blankRemarkRejected() {
        AfterSale as = newAfterSale(13L, 5);
        when(afterSaleMapper.selectById(13L)).thenReturn(as);
        AuditDTO dto = new AuditDTO();
        dto.setAction("APPROVE");
        dto.setRemark("   ");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.arbitrate(13L, dto, 9L));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("裁决意见不能为空"));
        assertEquals(5, as.getStatus().intValue());
        verify(afterSaleMapper, never()).updateById(any(AfterSale.class));
    }

    @Test
    void arbitrate_illegalResultRejected() {
        AfterSale as = newAfterSale(14L, 5);
        when(afterSaleMapper.selectById(14L)).thenReturn(as);
        AuditDTO dto = new AuditDTO();
        dto.setStatus(2);
        dto.setRemark("结果非法");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.arbitrate(14L, dto, 9L));

        assertEquals(ErrorCode.PARAM_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("裁决结果须为 1 通过或 4 驳回"));
        verify(afterSaleMapper, never()).updateById(any(AfterSale.class));
    }

    @Test
    void arbitrate_illegalBeforeStatusRejected() {
        AfterSale as = newAfterSale(15L, 3);
        when(afterSaleMapper.selectById(15L)).thenReturn(as);
        AuditDTO dto = new AuditDTO();
        dto.setAction("APPROVE");
        dto.setRemark("已完成单不可裁决");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.arbitrate(15L, dto, 9L));

        assertEquals(ErrorCode.BIZ_FAILED.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("当前状态不可由平台裁决"));
        verify(afterSaleMapper, never()).updateById(any(AfterSale.class));
    }

    // ---------- markTimeoutCases / getHandleTimeoutHours：超时扫描 ----------

    @Test
    void markTimeoutCases_movesPendingListAndWritesRecords() {
        AfterSale a1 = newAfterSale(21L, 0);
        AfterSale a2 = newAfterSale(22L, 0);
        when(afterSaleMapper.selectList(any())).thenReturn(List.of(a1, a2));

        int count = service.markTimeoutCases();

        assertEquals(2, count);
        assertEquals(5, a1.getStatus().intValue());
        assertEquals(5, a2.getStatus().intValue());
        assertTrue(a1.getHandleRemark().contains("48 小时"));
        assertNotNull(a1.getHandleTime());
        verify(afterSaleMapper, times(2)).updateById(any(AfterSale.class));

        ArgumentCaptor<AuditRecord> captor = ArgumentCaptor.forClass(AuditRecord.class);
        verify(auditRecordMapper, times(2)).insert(captor.capture());
        List<AuditRecord> records = captor.getAllValues();
        for (AuditRecord r : records) {
            assertEquals("AFTER_SALE", r.getBizType());
            assertEquals(0L, r.getAuditorId());
            assertEquals("INTERVENE", r.getAction());
            assertEquals(0, r.getBeforeStatus().intValue());
            assertEquals(5, r.getAfterStatus().intValue());
            assertTrue(r.getRemark().contains("系统自动转平台介入"));
        }
        assertEquals(21L, records.get(0).getBizId());
        assertEquals(22L, records.get(1).getBizId());
    }

    @Test
    void markTimeoutCases_usesConfiguredHours() {
        ReflectionTestUtils.setField(service, "handleTimeoutHours", 24);
        AfterSale as = newAfterSale(23L, 0);
        when(afterSaleMapper.selectList(any())).thenReturn(List.of(as));

        assertEquals(24, service.getHandleTimeoutHours());
        int count = service.markTimeoutCases();

        assertEquals(1, count);
        assertTrue(as.getHandleRemark().contains("24 小时"));
    }

    @Test
    void getHandleTimeoutHours_defaultsWhenUnsetOrNonPositive() {
        // 未注入 @Value 时字段为 0，应回落默认 48 小时
        assertEquals(48, service.getHandleTimeoutHours());
        ReflectionTestUtils.setField(service, "handleTimeoutHours", -1);
        assertEquals(48, service.getHandleTimeoutHours());
    }
}
