package com.yuntu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 统一账号表
 * 表：sys_user
 */
@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 登录账号 */
    private String username;

    /** BCrypt 密文，绝不返回前端 */
    private String password;

    /** 真实姓名 */
    private String realName;

    /** 手机号 */
    private String phone;

    /** 头像地址 /uploads/seed/avatar/xx.jpg */
    private String avatar;

    /** 角色标识：PLATFORM / STORE / CAMP / RENTER */
    private String roleCode;

    /** 所属门店（STORE 角色） */
    private Long storeId;

    /** 所属营地（CAMP 角色） */
    private Long campId;

    /** 岗位 */
    private String position;

    /** 1 正常 0 禁用 */
    private Integer status;

    /** 最后登录时间 */
    private LocalDateTime lastLoginAt;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    @TableLogic
    /** 逻辑删除 0 正常 1 删除 */
    private Integer deleted;
}
