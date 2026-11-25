package com.yuntu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 违章表（0 待处理 1 已扣款 2 申诉中）
 * 表：violation
 */
@Data
@TableName("violation")
public class Violation {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 违章编号 */
    private String violationNo;

    /** 车辆 */
    private Long rvId;

    /** 关联订单 */
    private Long orderId;

    /** 车牌 */
    private String plateNo;

    /** 违章时间 */
    private LocalDateTime happenTime;

    /** 地点 */
    private String place;

    /** 事由 */
    private String reason;

    /** 罚款 */
    private BigDecimal fine;

    /** 扣分 */
    private Integer points;

    /** 0 待处理 1 已扣款 2 申诉中 */
    private Integer status;

    /** 已扣金额 */
    private BigDecimal deductAmount;

    /** 处理时间 */
    private LocalDateTime handleTime;

    /** 创建时间 */
    private LocalDateTime createTime;
}
