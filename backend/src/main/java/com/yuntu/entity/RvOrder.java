package com.yuntu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 租车订单表（状态 0 待支付 1 待取车 2 租用中 3 已还车 4 已结算 5 已取消）
 * 表：rv_order
 */
@Data
@TableName("rv_order")
public class RvOrder {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 订单号 */
    private String orderNo;

    /** 车辆 */
    private Long rvId;

    /** 租客 */
    private Long customerId;

    /** 取还车门店 */
    private Long storeId;

    /** 取车日期 */
    private LocalDate startDate;

    /** 还车日期 */
    private LocalDate endDate;

    /** 租期天数 */
    private Integer days;

    /** 租金 */
    private BigDecimal amount;

    /** 押金 */
    private BigDecimal deposit;

    /** 其中违章押金（30 天后释放） */
    private BigDecimal depositViolation;

    /** 营地水电费 */
    private BigDecimal pileFee;

    /** 损伤扣款 */
    private BigDecimal damageFee;

    /** 油量差额 */
    private BigDecimal fuelFee;

    /** 超时费 */
    private BigDecimal overtimeFee;

    /** 结算退还押金 */
    private BigDecimal settlementAmount;

    /** 0 待支付 1 待取车 2 租用中 3 已还车 4 已结算 5 已取消 */
    private Integer status;

    /** 实际取车时间 */
    private LocalDateTime pickupTime;

    /** 实际还车时间 */
    private LocalDateTime returnTime;

    /** 违章押金释放日 */
    private LocalDate depositReleaseDate;

    /** 取消原因 */
    private String cancelReason;

    /** 备注 */
    private String remark;

    /** 下单时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    @TableLogic
    /** 逻辑删除 0 正常 1 删除 */
    private Integer deleted;
}
