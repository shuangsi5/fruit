package com.fruittrade.domain.vo;

import lombok.Data;

/**
 * 平台数据总览-用户统计（DF-4 聚合项）。 ~~~
 */
@Data
public class UserStatVO {

    /** 用户总数 ~~~ */
    private Long total;

    /** 统计区间内新增用户数 ~~~ */
    private Long newUsers;
}
