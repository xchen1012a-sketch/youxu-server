package com.youxu.framework.common.pojo;

import com.youxu.framework.common.exception.ErrorCode;
import com.youxu.framework.common.exception.ServiceException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommonResultTest {

    private static final ErrorCode USER_NOT_EXISTS = new ErrorCode(1_002_000_000, "用户 {} 不存在");

    @Test
    void successCarriesDataAndIsSuccess() {
        CommonResult<String> result = CommonResult.success("ok");

        assertThat(result.getCode()).isZero();
        assertThat(result.getMsg()).isEmpty();
        assertThat(result.getData()).isEqualTo("ok");
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.isError()).isFalse();
        assertThat(result.getCheckedData()).isEqualTo("ok");
    }

    @Test
    void errorFormatsMessageWithErrorCodeParams() {
        CommonResult<Object> result = CommonResult.error(USER_NOT_EXISTS, 42);

        assertThat(result.isError()).isTrue();
        assertThat(result.getCode()).isEqualTo(1_002_000_000);
        assertThat(result.getMsg()).isEqualTo("用户 42 不存在");
    }

    @Test
    void errorFromServiceExceptionKeepsCodeAndMessage() {
        ServiceException exception = new ServiceException(1_002_000_001, "登录失败");

        CommonResult<Object> result = CommonResult.error(exception);

        assertThat(result.getCode()).isEqualTo(1_002_000_001);
        assertThat(result.getMsg()).isEqualTo("登录失败");
    }

    @Test
    void getCheckedDataThrowsServiceExceptionForError() {
        CommonResult<Object> result = CommonResult.error(USER_NOT_EXISTS, 42);

        assertThatThrownBy(result::getCheckedData)
                .isInstanceOf(ServiceException.class)
                .hasMessage("用户 42 不存在")
                .extracting("code")
                .isEqualTo(1_002_000_000);
    }

    @Test
    void successCodeHelper() {
        assertThat(CommonResult.isSuccess(0)).isTrue();
        assertThat(CommonResult.isSuccess(1)).isFalse();
        assertThat(CommonResult.isSuccess(null)).isFalse();
    }

}
