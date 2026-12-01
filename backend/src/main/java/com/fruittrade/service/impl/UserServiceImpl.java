package com.fruittrade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fruittrade.common.PageResult;
import com.fruittrade.common.BusinessException;
import com.fruittrade.common.ErrorCode;
import com.fruittrade.domain.entity.SysUser;
import com.fruittrade.domain.vo.UserVO;
import com.fruittrade.mapper.SysUserMapper;
import com.fruittrade.service.UserService;
import org.springframework.stereotype.Service;

/**
 * 用户管理服务实现。
 */
@Service
public class UserServiceImpl implements UserService {

    private final SysUserMapper sysUserMapper;

    public UserServiceImpl(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    /**
     * 账号列表：角色 + 状态 + 账号/手机号关键字组合筛选（平台治理的账号管理入口）。 ~~~
     */
    @Override
    public PageResult<UserVO> list(String role, Integer status, String keyword, Long pageNum, Long pageSize) {
        LambdaQueryWrapper<SysUser> q = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getDeleted, 0)
                .orderByDesc(SysUser::getId);
        if (role != null && !role.isBlank()) {
            q.eq(SysUser::getRole, role);
        }
        if (status != null) {
            q.eq(SysUser::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            q.and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getPhone, kw)); // ~~~
        }
        IPage<SysUser> page = sysUserMapper.selectPage(new Page<>(pageNum, pageSize), q);
        return PageResult.of(page.convert(this::toVO));
    }

    /**
     * 启用/禁用账号：状态值非法或试图禁用自己时直接拒绝。 ~~~
     */
    @Override
    public UserVO updateStatus(Long id, Integer status, Long operatorId) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "状态值须为 1 启用或 0 禁用"); // ~~~
        }
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        // 契约 6.4：不可禁用自身 ADMIN 账号，避免平台失去管理入口 ~~~
        if (status == 0 && operatorId != null && operatorId.equals(id)) {
            throw new BusinessException(ErrorCode.BIZ_FAILED, "不能禁用当前登录的管理员账号"); // ~~~
        }
        user.setStatus(status);
        sysUserMapper.updateById(user);
        return toVO(user); // ~~~
    }

    private UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setUserId(user.getId());
        vo.setId(user.getId()); // ~~~
        vo.setUsername(user.getUsername());
        vo.setRole(user.getRole());
        vo.setMerchantId(user.getMerchantId());
        vo.setRealName(user.getRealName());
        vo.setPhone(user.getPhone()); // ~~~
        vo.setAvatar(user.getAvatar());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime()); // ~~~
        return vo;
    }
}
