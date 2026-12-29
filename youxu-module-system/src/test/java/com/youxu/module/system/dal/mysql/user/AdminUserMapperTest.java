package com.youxu.module.system.dal.mysql.user;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.youxu.module.system.controller.admin.user.vo.user.UserPageReqVO;
import com.youxu.module.system.dal.dataobject.user.AdminUserDO;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.validation.DataBinder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AdminUserMapperTest {

    @Test
    void keywordMatchesEitherNameWithinDepartmentAndStatus() throws Exception {
        var db = new UnpooledDataSource("org.h2.Driver", "jdbc:h2:mem:;MODE=MySQL", "sa", "");
        var config = new MybatisConfiguration(new Environment("test", new JdbcTransactionFactory(), db));
        config.addMapper(AdminUserMapper.class);
        try (var session = new MybatisSqlSessionFactoryBuilder().build(config).openSession();
             var sql = session.getConnection().createStatement()) {
            sql.execute("""
                    CREATE TABLE system_users (id BIGINT PRIMARY KEY, username VARCHAR, password VARCHAR,
                      nickname VARCHAR, remark VARCHAR, dept_id BIGINT, post_ids VARCHAR, email VARCHAR,
                      mobile VARCHAR, sex INT, avatar VARCHAR, status INT, login_ip VARCHAR, login_date TIMESTAMP,
                      create_time TIMESTAMP, update_time TIMESTAMP, creator VARCHAR, updater VARCHAR,
                      deleted INT DEFAULT 0, tenant_id BIGINT)
                    """);
            sql.execute("""
                    INSERT INTO system_users (id,username,nickname,dept_id,status)
                    VALUES (1,'a','Lin',1,0), (2,'Lin2','b',1,0), (3,'Lin3','Lin',2,0),
                           (4,'Lin4','c',1,1), (5,'other','d',1,0)
                    """);
            var mapper = session.getMapper(AdminUserMapper.class);
            var request = new UserPageReqVO();
            request.setStatus(0);
            new DataBinder(request).bind(new MutablePropertyValues().add("keyword", "Lin"));
            assertThat(mapper.selectPage(request, List.of(1L), null).getList())
                    .extracting(AdminUserDO::getId).containsExactly(2L, 1L);
            request.setUsername("Lin2");
            assertThat(mapper.selectPage(request, List.of(1L), null).getList())
                    .extracting(AdminUserDO::getId).containsExactly(2L);
        }
    }
}
