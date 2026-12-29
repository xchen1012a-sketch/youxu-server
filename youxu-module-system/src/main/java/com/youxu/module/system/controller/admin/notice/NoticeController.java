package com.youxu.module.system.controller.admin.notice;

import com.youxu.framework.common.enums.UserTypeEnum;
import com.youxu.framework.common.pojo.CommonResult;
import com.youxu.framework.common.pojo.PageResult;
import com.youxu.framework.common.util.object.BeanUtils;
import com.youxu.module.infra.api.sse.SseSenderApi;
import com.youxu.module.infra.api.websocket.WebSocketSenderApi;
import com.youxu.module.system.controller.admin.notice.vo.NoticePageReqVO;
import com.youxu.module.system.controller.admin.notice.vo.NoticeRespVO;
import com.youxu.module.system.controller.admin.notice.vo.NoticeSaveReqVO;
import com.youxu.module.system.dal.dataobject.notice.NoticeDO;
import com.youxu.module.system.service.notice.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.youxu.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static com.youxu.framework.common.exception.util.ServiceExceptionUtil.exception0;
import static com.youxu.framework.common.pojo.CommonResult.success;

@Tag(name = "管理后台 - 通知公告")
@Slf4j
@RestController
@RequestMapping("/system/notice")
@Validated
public class NoticeController {

    private static final String TRANSPORT_WEBSOCKET = "WEBSOCKET";
    private static final String TRANSPORT_SSE = "SSE";

    @Resource
    private NoticeService noticeService;

    @Resource
    private WebSocketSenderApi webSocketSenderApi;
    @Resource
    private SseSenderApi sseSenderApi;

    // 事务已提交；信号不携带正文，移动端重新查询自己的收件箱。断线时由轮询补偿。
    private void inboxChanged() {
        try {
            webSocketSenderApi.send(UserTypeEnum.ADMIN.getValue(), "inbox-changed", "{}");
        } catch (RuntimeException ex) {
            log.warn("公告已保存，实时通知暂不可用", ex);
        }
    }

    @PostMapping("/create")
    @Operation(summary = "创建通知公告")
    @PreAuthorize("@ss.hasPermission('system:notice:create')")
    public CommonResult<Long> createNotice(@Valid @RequestBody NoticeSaveReqVO createReqVO) {
        Long noticeId = noticeService.createNotice(createReqVO);
        inboxChanged();
        return success(noticeId);
    }

    @PutMapping("/update")
    @Operation(summary = "修改通知公告")
    @PreAuthorize("@ss.hasPermission('system:notice:update')")
    public CommonResult<Boolean> updateNotice(@Valid @RequestBody NoticeSaveReqVO updateReqVO) {
        noticeService.updateNotice(updateReqVO);
        inboxChanged();
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除通知公告")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('system:notice:delete')")
    public CommonResult<Boolean> deleteNotice(@RequestParam("id") Long id) {
        noticeService.deleteNotice(id);
        inboxChanged();
        return success(true);
    }

    @DeleteMapping("/delete-list")
    @Operation(summary = "批量删除通知公告")
    @Parameter(name = "ids", description = "编号列表", required = true)
    @PreAuthorize("@ss.hasPermission('system:notice:delete')")
    public CommonResult<Boolean> deleteNoticeList(@RequestParam("ids") List<Long> ids) {
        noticeService.deleteNoticeList(ids);
        inboxChanged();
        return success(true);
    }

    @GetMapping("/page")
    @Operation(summary = "获取通知公告列表")
    @PreAuthorize("@ss.hasPermission('system:notice:query')")
    public CommonResult<PageResult<NoticeRespVO>> getNoticePage(@Validated NoticePageReqVO pageReqVO) {
        PageResult<NoticeDO> pageResult = noticeService.getNoticePage(pageReqVO);
        return success(BeanUtils.toBean(pageResult, NoticeRespVO.class));
    }

    @GetMapping("/get")
    @Operation(summary = "获得通知公告")
    @Parameter(name = "id", description = "编号", required = true, example = "1024")
    @PreAuthorize("@ss.hasPermission('system:notice:query')")
    public CommonResult<NoticeRespVO> getNotice(@RequestParam("id") Long id) {
        NoticeDO notice = noticeService.getNotice(id);
        return success(BeanUtils.toBean(notice, NoticeRespVO.class));
    }

    @PostMapping("/push")
    @Operation(summary = "推送通知公告", description = "按指定的 WebSocket 或 SSE 连接方式，发送给在线的用户")
    @Parameters({
            @Parameter(name = "id", description = "编号", required = true, example = "1024"),
            @Parameter(name = "transport", description = "推送方式，可选 WEBSOCKET、SSE；为空时使用 WEBSOCKET（兼容旧版本）", example = "SSE")
    })
    @PreAuthorize("@ss.hasPermission('system:notice:update')")
    public CommonResult<Boolean> push(@RequestParam("id") Long id,
                                      @RequestParam(value = "transport", defaultValue = TRANSPORT_WEBSOCKET) String transport) {
        if (!TRANSPORT_SSE.equals(transport) && !TRANSPORT_WEBSOCKET.equals(transport)) {
            throw exception0(BAD_REQUEST.getCode(), "推送方式必须是 WEBSOCKET 或 SSE");
        }
        boolean useSse = TRANSPORT_SSE.equals(transport);
        if (!(useSse ? sseSenderApi.isAvailable() : webSocketSenderApi.isAvailable())) {
            throw exception0(BAD_REQUEST.getCode(), "所选推送通道未启用，请重新选择");
        }
        NoticeDO notice = noticeService.publish(id);
        // 通过 SSE 或 WebSocket 推送给在线的用户
        if (useSse) {
            sseSenderApi.sendObject(UserTypeEnum.ADMIN.getValue(), "notice-push", notice);
            inboxChanged();
        } else {
            webSocketSenderApi.sendObject(UserTypeEnum.ADMIN.getValue(), "notice-push", notice);
        }
        return success(true);
    }

}
