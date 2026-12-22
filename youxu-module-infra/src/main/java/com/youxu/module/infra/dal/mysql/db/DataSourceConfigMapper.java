package com.youxu.module.infra.dal.mysql.db;

import com.youxu.framework.mybatis.core.mapper.BaseMapperX;
import com.youxu.module.infra.dal.dataobject.db.DataSourceConfigDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据源配置 Mapper
 */
@Mapper
public interface DataSourceConfigMapper extends BaseMapperX<DataSourceConfigDO> {
}
