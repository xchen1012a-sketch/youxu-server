package com.youxu.module.system.controller.admin.notice;

import com.youxu.framework.common.exception.ServiceException;
import com.youxu.module.infra.api.sse.SseSenderApi;
import com.youxu.module.infra.api.websocket.WebSocketSenderApi;
import com.youxu.module.system.dal.dataobject.notice.NoticeDO;
import com.youxu.module.system.service.notice.NoticeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoticeControllerTest {

    @Mock
    private NoticeService notices;
    @Mock
    private WebSocketSenderApi websocket;
    @Mock
    private SseSenderApi sse;
    @InjectMocks
    private NoticeController controller;

    @Test
    void availableWebSocketStillPublishesAndSendsTheNotice() {
        NoticeDO notice = new NoticeDO();
        when(websocket.isAvailable()).thenReturn(true);
        when(notices.publish(7L)).thenReturn(notice);
        controller.push(7L, "WEBSOCKET");
        verify(websocket).sendObject(2, "notice-push", notice);
        verifyNoInteractions(sse);
    }

    @Test
    void disabledChannelsFailBeforeInsertingAnyInboxMessages() {
        for (String channel : new String[]{"SSE", "WEBSOCKET"}) {
            assertThatThrownBy(() -> controller.push(7L, channel))
                    .isInstanceOf(ServiceException.class).hasMessageContaining("未启用");
        }
        verifyNoInteractions(notices);
    }
}
