package com.yuntu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 营地表
 * 表：camp
 */
@Data
@TableName("camp")
public class Camp {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 营地名称 */
    private String name;

    /** 地址 */
    private String address;

    /** 联系人 */
    private String contact;

    /** 联系电话 */
    private String phone;

    /** 封面图 */
    private String cover;

    /** 营地介绍 */
    private String intro;

    /** 开放时间 */
    private String openTime;

    /** 1 营业中 0 停业 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createTime;
}
