package com.youxu.framework.common.exception.util;

import com.youxu.framework.common.exception.ErrorCode;
import com.youxu.framework.common.exception.ServiceException;
import com.youxu.framework.common.exception.enums.GlobalErrorCodeConstants;
import org.junit.jupiter.api.Test;

import static com.youxu.framework.common.exception.util.ServiceExceptionUtil.doFormat;
import static org.assertj.core.api.Assertions.assertThat;

class ServiceExceptionUtilTest {

    private static final ErrorCode USER_NOT_EXISTS = new ErrorCode(1_002_000_000, "用户 {} 不存在");

    @Test
    void exceptionWithoutParamsKeepsMessage() {
        ServiceException exception = ServiceExceptionUtil.exception(USER_NOT_EXISTS);

        assertThat(exception.getCode()).isEqualTo(1_002_000_000);
        assertThat(exception.getMessage()).isEqualTo("用户 {} 不存在");
    }

    @Test
    void exceptionWithParamsFormatsMessage() {
        ServiceException exception = ServiceExceptionUtil.exception(USER_NOT_EXISTS, 42);

        assertThat(exception.getMessage()).isEqualTo("用户 42 不存在");
    }

    @Test
    void invalidParamExceptionUsesBadRequestCode() {
        ServiceException exception = ServiceExceptionUtil.invalidParamException("参数 {} 错误", "id");

        assertThat(exception.getCode()).isEqualTo(GlobalErrorCodeConstants.BAD_REQUEST.getCode());
        assertThat(exception.getMessage()).isEqualTo("参数 id 错误");
    }

    @Test
    void doFormatHandlesFewerAndMoreParams() {
        assertThat(doFormat(1, "{} 和 {}", 1)).isEqualTo("1 和 {}");
        assertThat(doFormat(1, "没有占位符", 1)).isEqualTo("没有占位符");
        assertThat(doFormat(1, "{} 和 {}", 1, 2)).isEqualTo("1 和 2");
    }

}
