package com.fruittrade.service;

import com.fruittrade.domain.vo.RepurchaseVO;

import java.util.List;

public interface RepurchaseService {

    /** 用户的复购提醒列表：已到期的排在前面。 */
    List<RepurchaseVO> reminders(Long userId, int limit);
}
