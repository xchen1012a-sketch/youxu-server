package com.youxu.module.system.dal.mysql.user;

import lombok.Data;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/** 不接受来自客户端的用户或租户标识。字段级原子更新避免访问记录覆盖其他设备的收藏。 */
@Mapper
public interface WorkspacePreferenceMapper {
    @Data
    class Row {
        private String favorites;
        private String recent;
        private String stars;
    }

    @Select("SELECT favorites, recent, stars FROM system_workspace_preference WHERE tenant_id = #{tenantId} AND user_id = #{userId}")
    Row find(long tenantId, long userId);

    @Insert("""
            INSERT INTO system_workspace_preference (tenant_id, user_id, favorites, recent, stars)
            VALUES (#{tenantId}, #{userId}, #{row.favorites}, #{row.recent}, #{row.stars})
            ON DUPLICATE KEY UPDATE favorites = COALESCE(#{row.favorites}, favorites),
                recent = COALESCE(#{row.recent}, recent), stars = COALESCE(#{row.stars}, stars)
            """)
    void save(long tenantId, long userId, Row row);
}
