package com.yuntu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yuntu.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * SysMenu 数据访问（MyBatis-Plus 单表 CRUD，复杂查询写在注解 SQL 里）
 * 按角色取菜单走 sys_role_menu 关联，避免前端硬编码菜单（需求 8：菜单按角色权限动态获取）。
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /** 某角色已分配的菜单，按父级与排序返回 */
    @Select("SELECT m.* FROM sys_menu m "
            + "JOIN sys_role_menu rm ON rm.menu_id = m.id "
            + "JOIN sys_role r ON r.id = rm.role_id "
            + "WHERE r.code = #{roleCode} AND m.visible = 1 "
            + "ORDER BY m.parent_id ASC, m.sort ASC, m.id ASC")
    List<SysMenu> selectByRoleCode(@Param("roleCode") String roleCode);
}
