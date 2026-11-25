package com.yuntu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 菜单表（两级树，parent_id=0 为根）
 * 表：sys_menu
 */
@Data
@TableName("sys_menu")
public class SysMenu {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 父菜单，0 为根 */
    private Long parentId;

    /** 菜单名 */
    private String name;

    /** 前端路由 */
    private String path;

    /** 图标标识 */
    private String icon;

    /** 排序 */
    private Integer sort;

    /** 1 显示 0 隐藏 */
    private Integer visible;

    /** 创建时间 */
    private LocalDateTime createTime;
}
