package com.youxu.module.system.service.user;

import com.youxu.framework.tenant.core.context.TenantContextHolder;
import com.youxu.module.system.controller.admin.user.vo.profile.WorkspacePreferenceVO;
import com.youxu.module.system.dal.mysql.user.WorkspacePreferenceMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkspacePreferenceServiceTest {
    private final WorkspacePreferenceMapper mapper = mock(WorkspacePreferenceMapper.class);
    private final WorkspacePreferenceService service = new WorkspacePreferenceService();

    @AfterEach
    void clear() {
        TenantContextHolder.clear();
    }

    @Test
    void keepsExplicitClearDistinctFromOmittedKeysAndScopesReads() {
        ReflectionTestUtils.setField(service, "mapper", mapper);
        TenantContextHolder.setTenantId(12L);
        var change = new WorkspacePreferenceVO();
        change.setStars(List.of(9L));
        change.setFavorites(List.of());
        service.save(7L, change);
        var saved = ArgumentCaptor.forClass(WorkspacePreferenceMapper.Row.class);
        verify(mapper).save(eq(12L), eq(7L), saved.capture());
        assertThat(saved.getValue().getRecent()).isNull();
        when(mapper.find(12L, 7L)).thenReturn(saved.getValue());
        assertThat(service.get(7L)).isEqualTo(change);
        assertThat(service.get(8L)).isNull();
        TenantContextHolder.setTenantId(13L);
        assertThat(service.get(7L)).isNull();
    }
}
