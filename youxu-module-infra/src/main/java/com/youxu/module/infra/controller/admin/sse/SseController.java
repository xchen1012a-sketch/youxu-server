package com.youxu.module.infra.controller.admin.sse;

import com.youxu.framework.common.pojo.CommonResult;
import com.youxu.framework.sse.config.SseProperties;
import com.youxu.framework.sse.core.sender.SseMessageSender;
import com.youxu.framework.websocket.config.WebSocketProperties;
import com.youxu.module.infra.controller.admin.sse.vo.SseConfigRespVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.youxu.framework.common.pojo.CommonResult.success;
@Tag(name = "管理后台 - SSE")
@RestController("infraSseController")
@RequestMapping("/infra/sse")
@Validated
public class SseController {

    @SuppressWarnings("SpringJavaAutowiredFieldsWarningInspection")
    @Autowired(required = false) // 由于 youxu.websocket.enable 配置项，可以关闭 WebSocket 的功能，所以这里只能不强制注入
    private WebSocketProperties webSocketProperties;

    @SuppressWarnings("SpringJavaAutowiredFieldsWarningInspection")
    @Autowired(required = false) // 由于 youxu.sse.enable 配置项默认关闭 SSE 的功能，所以这里只能不强制注入
    private SseProperties sseProperties;

    @SuppressWarnings("SpringJavaAutowiredFieldsWarningInspection")
    @Autowired(required = false)
    private SseMessageSender sseMessageSender;

    @GetMapping("/get-config")
    @Operation(summary = "获得 SSE 配置", description = "通知推送弹窗也通过 websocketEnabled、sseEnabled 判断可选的推送方式")
    public CommonResult<SseConfigRespVO> getSseConfig() {
        SseConfigRespVO respVO = new SseConfigRespVO();
        respVO.setWebsocketEnabled(webSocketProperties != null);
        respVO.setSseEnabled(sseMessageSender != null);
        if (sseProperties != null) {
            respVO.setSsePath(sseProperties.getPath());
            respVO.setSseHeartbeatInterval(sseProperties.getHeartbeatInterval().toMillis());
            respVO.setSseRetryInterval(sseProperties.getRetryInterval().toMillis());
        }
        return success(respVO);
    }
}
