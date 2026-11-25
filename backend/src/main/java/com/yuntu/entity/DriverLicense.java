package com.yuntu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 驾照表（0 待审核 1 已通过 2 已驳回）
 * 表：driver_license
 */
@Data
@TableName("driver_license")
public class DriverLicense {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 租客 */
    private Long userId;

    /** 驾照号 */
    private String licenseNo;

    /** 准驾车型 */
    private String licenseClass;

    /** 驾照照片 */
    private String image;

    /** 有效期至 */
    private LocalDate expireDate;

    /** 0 待审核 1 已通过 2 已驳回 */
    private Integer auditStatus;

    /** 审核意见 */
    private String auditRemark;

    /** 审核人 */
    private Long auditBy;

    /** 审核时间 */
    private LocalDateTime auditTime;

    /** 提交时间 */
    private LocalDateTime createTime;
}
