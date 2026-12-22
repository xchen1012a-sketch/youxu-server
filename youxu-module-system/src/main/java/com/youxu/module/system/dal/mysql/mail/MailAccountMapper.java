package com.youxu.module.system.dal.mysql.mail;

import com.youxu.framework.common.pojo.PageResult;
import com.youxu.framework.mybatis.core.mapper.BaseMapperX;
import com.youxu.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.youxu.module.system.controller.admin.mail.vo.account.MailAccountPageReqVO;
import com.youxu.module.system.dal.dataobject.mail.MailAccountDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MailAccountMapper extends BaseMapperX<MailAccountDO> {

    default PageResult<MailAccountDO> selectPage(MailAccountPageReqVO pageReqVO) {
        return selectPage(pageReqVO, new LambdaQueryWrapperX<MailAccountDO>()
                .likeIfPresent(MailAccountDO::getMail, pageReqVO.getMail())
                .likeIfPresent(MailAccountDO::getUsername , pageReqVO.getUsername())
                .orderByDesc(MailAccountDO::getId));
    }

}
