package com.yuntu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 桩位使用记录表（1 进行中 2 已结算）
 * 表：pile_usage
 */
@Data
@TableName("pile_usage")
public class PileUsage {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 使用单号 */
    private String usageNo;

    /** 桩位 */
    private Long pileId;

    /** 关联租车订单 */
    private Long orderId;

    /** 使用者 */
    private Long userId;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 用电量 */
    private BigDecimal kwh;

    /** 费用 */
    private BigDecimal amount;

    /** 1 进行中 2 已结算 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;
}
