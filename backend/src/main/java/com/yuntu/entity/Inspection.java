package com.yuntu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 验车记录表（1 取车 2 还车，定责依据）
 * 表：inspection
 */
@Data
@TableName("inspection")
public class Inspection {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 订单 */
    private Long orderId;

    /** 1 取车 2 还车 */
    private Integer type;

    /** 车身照片 JSON 数组 */
    private String images;

    /** 里程 */
    private Integer mileage;

    /** 油量百分比 */
    private BigDecimal fuel;

    /** 发现的损伤 */
    private String damages;

    /** 定损金额 */
    private BigDecimal damageFee;

    /** 验车人 */
    private Long inspectorId;

    /** 验车时间 */
    private LocalDateTime inspectTime;

    /** 备注 */
    private String remark;
}
