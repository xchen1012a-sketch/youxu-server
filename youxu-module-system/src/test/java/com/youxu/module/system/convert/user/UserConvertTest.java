package com.youxu.module.system.convert.user;

import com.youxu.module.system.dal.dataobject.user.AdminUserDO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class UserConvertTest {

    @Test
    void simpleDirectoryOnlyReturnsResolvedPostNamesForEachMember() {
        var first = AdminUserDO.builder().id(1L).nickname("成员甲").avatar("/avatar.png")
                .postIds(Set.of(1L, 2L, 3L, 4L)).build();
        var second = AdminUserDO.builder().id(2L).nickname("成员乙").build();
        var available = Map.of(1L, "开发", 2L, "产品", 3L, "开发", 5L, "测试");

        var result = UserConvert.INSTANCE.convertSimpleList(List.of(first, second), Map.of(), available);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getPostNames()).containsExactly("产品", "开发");
        assertThat(result.get(0).getAvatar()).isEqualTo("/avatar.png");
        assertThat(result.get(1).getPostNames()).isEmpty();
    }
}
