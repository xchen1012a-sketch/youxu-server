package com.youxu.module.system.dal.mysql.notify;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.youxu.module.system.controller.admin.notify.vo.message.NotifyMessageMyPageReqVO;
import com.youxu.module.system.dal.dataobject.notify.NotifyMessageDO;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.validation.DataBinder;

import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;

class NotifyMessageMapperTest {

    private SqlSession session;
    private NotifyMessageMapper mapper;

    @BeforeEach
    void setUp() throws Exception {
        var db = new UnpooledDataSource("org.h2.Driver", "jdbc:h2:mem:;MODE=MySQL", "sa", "");
        var config = new MybatisConfiguration(new Environment("test", new JdbcTransactionFactory(), db));
        config.addMapper(NotifyMessageMapper.class);
        session = new MybatisSqlSessionFactoryBuilder().build(config).openSession();
        mapper = session.getMapper(NotifyMessageMapper.class);
        try (Statement sql = session.getConnection().createStatement()) {
            sql.execute("""
                    CREATE TABLE system_notify_message (
                      id BIGINT PRIMARY KEY, user_id BIGINT, user_type INT, template_id BIGINT,
                      template_code VARCHAR, template_type INT, template_nickname VARCHAR,
                      template_content VARCHAR, template_params VARCHAR, read_status BOOLEAN,
                      read_time TIMESTAMP, create_time TIMESTAMP, update_time TIMESTAMP,
                      creator VARCHAR, updater VARCHAR, deleted INT DEFAULT 0)
                    """);
            sql.execute("""
                    INSERT INTO system_notify_message (id,user_id,user_type,template_type,read_status,read_time)
                    VALUES (1,7,2,1,true,CURRENT_TIMESTAMP), (2,7,2,2,false,NULL),
                           (3,8,2,1,true,CURRENT_TIMESTAMP), (4,7,1,1,true,CURRENT_TIMESTAMP)
                    """);
        }
    }

    @AfterEach
    void close() {
        session.close();
    }

    @Test
    void myPageFiltersByTypeWithoutChangingDefaultScope() {
        var request = new NotifyMessageMyPageReqVO();
        assertThat(mapper.selectPage(request, 7L, 2).getList()).extracting(NotifyMessageDO::getId)
                .containsExactly(2L, 1L);
        new DataBinder(request).bind(new MutablePropertyValues().add("templateType", "1"));
        assertThat(mapper.selectPage(request, 7L, 2).getList()).extracting(NotifyMessageDO::getId)
                .containsExactly(1L);
        request.setReadStatus(false);
        assertThat(mapper.selectPage(request, 7L, 2).getList()).isEmpty();
    }
    @Test
    void detailOnlyReturnsTheCurrentRecipientsMessage() {
        assertThat(mapper.selectMine(1L, 7L, 2).getId()).isEqualTo(1L);
        assertThat(mapper.selectMine(3L, 7L, 2)).isNull();
        assertThat(mapper.selectMine(4L, 7L, 2)).isNull();
        assertThat(mapper.selectMine(99L, 7L, 2)).isNull();
    }

    @Test
    void markUnreadClearsTimeAndNeverModifiesOtherRecipients() {
        assertThat(mapper.updateUnread(3L, 7L, 2)).isZero();
        assertThat(mapper.updateUnread(4L, 7L, 2)).isZero();
        assertThat(mapper.updateUnread(1L, 7L, 2)).isOne();
        assertThat(mapper.updateUnread(1L, 7L, 2)).isZero();
        assertThat(mapper.selectById(1L).getReadStatus()).isFalse();
        assertThat(mapper.selectById(1L).getReadTime()).isNull();
        assertThat(mapper.selectById(3L).getReadStatus()).isTrue();
        assertThat(mapper.selectById(4L).getReadStatus()).isTrue();
        assertThat(mapper.selectUnreadCountByUserIdAndUserType(7L, 2)).isEqualTo(2L);
        session.rollback();
    }
}
