package com.yuntu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 营地水电桩表（1 电 2 水 3 水电一体；0 空闲 1 使用中 2 故障）
 * 表：camp_pile
 */
@Data
@TableName("camp_pile")
public class CampPile {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 营地 */
    private Long campId;

    /** 桩号 */
    private String pileNo;

    /** 1 电 2 水 3 水电一体 */
    private Integer type;

    /** 电价（元/kWh） */
    private BigDecimal pricePerKwh;

    /** 水价（元/吨） */
    private BigDecimal pricePerTon;

    /** 接口规格 */
    private String connector;

    /** 累计电量 */
    private BigDecimal totalKwh;

    /** 0 空闲 1 使用中 2 故障 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
