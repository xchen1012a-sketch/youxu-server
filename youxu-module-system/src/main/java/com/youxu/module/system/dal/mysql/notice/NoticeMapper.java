package com.youxu.module.system.dal.mysql.notice;

import com.youxu.framework.common.pojo.PageResult;
import com.youxu.framework.mybatis.core.mapper.BaseMapperX;
import com.youxu.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.youxu.module.system.controller.admin.notice.vo.NoticePageReqVO;
import com.youxu.module.system.dal.dataobject.notice.NoticeDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NoticeMapper extends BaseMapperX<NoticeDO> {

    default PageResult<NoticeDO> selectPage(NoticePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<NoticeDO>()
                .likeIfPresent(NoticeDO::getTitle, reqVO.getTitle())
                .eqIfPresent(NoticeDO::getStatus, reqVO.getStatus())
                .orderByDesc(NoticeDO::getId));
    }

}
