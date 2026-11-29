package com.fruittrade.domain.vo;

import lombok.Data;

/**
 * 平台数据总览-投诉统计。 ~~~
 */
@Data
public class ComplaintStatVO {

    /** 投诉单总数 ~~~ */
    private Long total;

    /** 待处理投诉单数（status=0） ~~~ */
    private Long pending;
}
