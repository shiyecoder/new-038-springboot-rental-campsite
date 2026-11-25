package com.yuntu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yuntu.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * SysOperationLog 数据访问（MyBatis-Plus 单表 CRUD，复杂查询写在 Service 或注解 SQL 里）
 */
@Mapper
public interface SysOperationLogMapper extends BaseMapper<SysOperationLog> {
}
