package com.fruittrade.service;

import com.fruittrade.common.PageResult;
import com.fruittrade.domain.vo.UserVO;

public interface UserService {

    /**
     * 用户列表（平台账号管理）。 ~~~
     *
     * @param role    角色筛选：USER / MERCHANT / ADMIN，为空查全部
     * @param status  状态筛选：1 启用 / 0 禁用，为空查全部
     * @param keyword 用户名或手机号模糊搜索，可为空
     */
    PageResult<UserVO> list(String role, Integer status, String keyword, Long pageNum, Long pageSize);

    /**
     * 启用/禁用账号：不允许管理员禁用自身。 ~~~
     *
     * @param operatorId 当前操作的管理员ID
     */
    UserVO updateStatus(Long id, Integer status, Long operatorId);
}
