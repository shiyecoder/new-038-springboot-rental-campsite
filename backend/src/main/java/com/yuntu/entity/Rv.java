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
 * 房车表（状态 1 可租 2 租出 3 维修；audit_status 为平台审核状态）
 * 表：rv
 */
@Data
@TableName("rv")
public class Rv {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 车牌 */
    private String plateNo;

    /** 车型 */
    private String model;

    /** 车型分类：自行式 / 拖挂式 / 越野房车 / 轻卡 */
    private String category;

    /** 核载人数 */
    private Integer seats;

    /** 床位 */
    private Integer beds;

    /** 日租金 */
    private BigDecimal dailyPrice;

    /** 押金 */
    private BigDecimal deposit;

    /** 列表封面图 */
    private String coverImage;

    /** 图集 JSON 数组 */
    private String images;

    /** 保险到期日 */
    private LocalDate insuranceExpire;

    /** 当前里程 km */
    private Integer mileage;

    /** 当前油量百分比 */
    private BigDecimal fuel;

    /** 所属门店 */
    private Long storeId;

    /** 常驻营地 */
    private Long campId;

    /** 0 待审核 1 已通过 2 已驳回 */
    private Integer auditStatus;

    /** 1 可租 2 租出 3 维修 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    @TableLogic
    /** 逻辑删除 0 正常 1 删除 */
    private Integer deleted;
}
