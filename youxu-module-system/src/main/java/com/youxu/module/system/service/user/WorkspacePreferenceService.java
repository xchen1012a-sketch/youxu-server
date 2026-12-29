package com.youxu.module.system.service.user;

import com.youxu.framework.common.util.json.JsonUtils;
import com.youxu.framework.tenant.core.context.TenantContextHolder;
import com.youxu.module.system.controller.admin.user.vo.profile.WorkspacePreferenceVO;
import com.youxu.module.system.dal.mysql.user.WorkspacePreferenceMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class WorkspacePreferenceService {
    @Resource
    private WorkspacePreferenceMapper mapper;

    public WorkspacePreferenceVO get(long userId) {
        var row = mapper.find(TenantContextHolder.getRequiredTenantId(), userId);
        if (row == null) {
            return null;
        }
        var result = new WorkspacePreferenceVO();
        if (row.getFavorites() != null) result.setFavorites(JsonUtils.parseArray(row.getFavorites(), String.class));
        if (row.getRecent() != null) result.setRecent(JsonUtils.parseArray(row.getRecent(), String.class));
        if (row.getStars() != null) result.setStars(JsonUtils.parseArray(row.getStars(), Long.class));
        return result;
    }

    public void save(long userId, WorkspacePreferenceVO input) {
        var row = new WorkspacePreferenceMapper.Row();
        if (input.getFavorites() != null) row.setFavorites(JsonUtils.toJsonString(input.getFavorites()));
        if (input.getRecent() != null) row.setRecent(JsonUtils.toJsonString(input.getRecent()));
        if (input.getStars() != null) row.setStars(JsonUtils.toJsonString(input.getStars()));
        mapper.save(TenantContextHolder.getRequiredTenantId(), userId, row);
    }
}
