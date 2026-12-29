package com.youxu.module.system.service.notice;

import com.youxu.framework.common.pojo.PageResult;
import com.youxu.framework.common.util.object.BeanUtils;
import com.youxu.module.system.controller.admin.notice.vo.NoticePageReqVO;
import com.youxu.module.system.controller.admin.notice.vo.NoticeSaveReqVO;
import com.youxu.module.system.dal.dataobject.notice.NoticeDO;
import com.youxu.module.system.dal.mysql.notice.NoticeMapper;
import com.google.common.annotations.VisibleForTesting;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.youxu.framework.common.enums.CommonStatusEnum;
import com.youxu.framework.common.enums.UserTypeEnum;
import com.youxu.framework.datapermission.core.annotation.DataPermission;
import com.youxu.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.youxu.module.system.dal.dataobject.notify.NotifyMessageDO;
import com.youxu.module.system.dal.dataobject.user.AdminUserDO;
import com.youxu.module.system.dal.mysql.notify.NotifyMessageMapper;
import com.youxu.module.system.dal.mysql.user.AdminUserMapper;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.youxu.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static com.youxu.framework.common.exception.util.ServiceExceptionUtil.exception0;

import static com.youxu.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.youxu.module.system.enums.ErrorCodeConstants.NOTICE_NOT_FOUND;

/**
 * 通知公告 Service 实现类
 */
@Service
public class NoticeServiceImpl implements NoticeService {

    @Resource
    private NoticeMapper noticeMapper;

    @Resource
    private AdminUserMapper users;
    @Resource
    private NotifyMessageMapper messages;

    // 保留专用编码和 0 号模板，不与可配置的站内信模板混用。
    private String code(Long id) {
        return "notice:" + id;
    }

    private void retract(Long id) {
        messages.delete(new LambdaQueryWrapperX<NotifyMessageDO>()
                .eq(NotifyMessageDO::getTemplateId, 0L).eq(NotifyMessageDO::getTemplateCode, code(id)));
    }

    /** 上层事务锁定公告行；重复推送仅补齐新成员，不覆盖已有阅读状态。 */
    private void deliver(NoticeDO notice) {
        String code = code(notice.getId());
        var delivered = messages.selectList(new LambdaQueryWrapperX<NotifyMessageDO>()
                .select(NotifyMessageDO::getUserId)
                .eq(NotifyMessageDO::getTemplateId, 0L).eq(NotifyMessageDO::getTemplateCode, code))
                .stream().map(NotifyMessageDO::getUserId).collect(Collectors.toSet());
        var pending = users.selectList(new LambdaQueryWrapperX<AdminUserDO>()
                .select(AdminUserDO::getId).eq(AdminUserDO::getStatus, CommonStatusEnum.ENABLE.getStatus()))
                .stream().filter(user -> !delivered.contains(user.getId()))
                .map(user -> new NotifyMessageDO().setUserId(user.getId()).setUserType(UserTypeEnum.ADMIN.getValue())
                        .setTemplateId(0L).setTemplateCode(code).setTemplateType(1)
                        .setTemplateNickname(notice.getTitle()).setTemplateContent(notice.getContent())
                        .setTemplateParams(Map.of("noticeId", notice.getId())).setReadStatus(false))
                .toList();
        if (!pending.isEmpty()) {
            messages.insertBatch(pending, 500);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataPermission(enable = false)
    public NoticeDO publish(Long id) {
        NoticeDO notice = noticeMapper.selectOne(new LambdaQueryWrapperX<NoticeDO>()
                .eq(NoticeDO::getId, id).last("FOR UPDATE"));
        if (notice == null) {
            throw exception(NOTICE_NOT_FOUND);
        }
        if (!CommonStatusEnum.isEnable(notice.getStatus())) {
            throw exception0(BAD_REQUEST.getCode(), "请先启用公告");
        }
        deliver(notice);
        return notice;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataPermission(enable = false)
    public Long createNotice(NoticeSaveReqVO createReqVO) {
        NoticeDO notice = BeanUtils.toBean(createReqVO, NoticeDO.class);
        notice.setId(null);
        if (notice.getStatus() == null) {
            notice.setStatus(CommonStatusEnum.ENABLE.getStatus());
        }
        noticeMapper.insert(notice);
        if (CommonStatusEnum.isEnable(notice.getStatus())) {
            deliver(notice);
        }
        return notice.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DataPermission(enable = false)
    public void updateNotice(NoticeSaveReqVO updateReqVO) {
        // 校验是否存在
        if (updateReqVO.getId() == null) {
            throw exception(NOTICE_NOT_FOUND);
        }
        // 更新通知公告
        NoticeDO updateObj = BeanUtils.toBean(updateReqVO, NoticeDO.class);
        if (noticeMapper.updateById(updateObj) == 0) {
            throw exception(NOTICE_NOT_FOUND);
        }
        NoticeDO notice = noticeMapper.selectById(updateObj.getId());
        if (!CommonStatusEnum.isEnable(notice.getStatus())) {
            retract(notice.getId());
            return;
        }
        messages.update(null, new LambdaUpdateWrapper<NotifyMessageDO>()
                .eq(NotifyMessageDO::getTemplateId, 0L).eq(NotifyMessageDO::getTemplateCode, code(notice.getId()))
                .set(NotifyMessageDO::getTemplateNickname, notice.getTitle())
                .set(NotifyMessageDO::getTemplateContent, notice.getContent()));
        deliver(notice);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteNotice(Long id) {
        // 校验是否存在
        validateNoticeExists(id);
        // 删除通知公告
        noticeMapper.deleteById(id);
        retract(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteNoticeList(List<Long> ids) {
        noticeMapper.deleteByIds(ids);
        ids.forEach(this::retract);
    }

    @Override
    public PageResult<NoticeDO> getNoticePage(NoticePageReqVO reqVO) {
        return noticeMapper.selectPage(reqVO);
    }

    @Override
    public NoticeDO getNotice(Long id) {
        return noticeMapper.selectById(id);
    }

    @VisibleForTesting
    public void validateNoticeExists(Long id) {
        if (id == null) {
            return;
        }
        NoticeDO notice = noticeMapper.selectById(id);
        if (notice == null) {
            throw exception(NOTICE_NOT_FOUND);
        }
    }

}
