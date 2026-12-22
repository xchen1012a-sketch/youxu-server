package com.youxu.module.system.service.auth;

import com.anji.captcha.model.common.ResponseModel;
import com.anji.captcha.service.CaptchaService;
import com.youxu.framework.common.enums.CommonStatusEnum;
import com.youxu.framework.common.enums.UserTypeEnum;
import com.youxu.framework.common.exception.ServiceException;
import com.youxu.module.system.api.logger.dto.LoginLogCreateReqDTO;
import com.youxu.module.system.controller.admin.auth.vo.AuthLoginReqVO;
import com.youxu.module.system.controller.admin.auth.vo.AuthLoginRespVO;
import com.youxu.module.system.dal.dataobject.oauth2.OAuth2AccessTokenDO;
import com.youxu.module.system.dal.dataobject.user.AdminUserDO;
import com.youxu.module.system.enums.logger.LoginLogTypeEnum;
import com.youxu.module.system.enums.logger.LoginResultEnum;
import com.youxu.module.system.enums.oauth2.OAuth2ClientConstants;
import com.youxu.module.system.service.logger.LoginLogService;
import com.youxu.module.system.service.oauth2.OAuth2TokenService;
import com.youxu.module.system.service.user.AdminUserService;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static com.youxu.module.system.enums.ErrorCodeConstants.AUTH_LOGIN_BAD_CREDENTIALS;
import static com.youxu.module.system.enums.ErrorCodeConstants.AUTH_LOGIN_CAPTCHA_CODE_ERROR;
import static com.youxu.module.system.enums.ErrorCodeConstants.AUTH_LOGIN_USER_DISABLED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAuthServiceImplTest {

    @Mock
    private AdminUserService userService;
    @Mock
    private LoginLogService loginLogService;
    @Mock
    private OAuth2TokenService oauth2TokenService;
    @Mock
    private CaptchaService captchaService;
    @Mock
    private Validator validator;

    @InjectMocks
    private AdminAuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService.setCaptchaEnable(false);
    }

    @Test
    void authenticateRejectsUnknownUsername() {
        when(userService.getUserByUsername("admin")).thenReturn(null);

        assertThatThrownBy(() -> authService.authenticate("admin", "admin123"))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(AUTH_LOGIN_BAD_CREDENTIALS.getCode());

        ArgumentCaptor<LoginLogCreateReqDTO> captor = ArgumentCaptor.forClass(LoginLogCreateReqDTO.class);
        verify(loginLogService).createLoginLog(captor.capture());
        assertThat(captor.getValue().getUsername()).isEqualTo("admin");
        assertThat(captor.getValue().getUserId()).isNull();
        assertThat(captor.getValue().getResult()).isEqualTo(LoginResultEnum.BAD_CREDENTIALS.getResult());
    }

    @Test
    void authenticateRejectsWrongPassword() {
        AdminUserDO user = enabledUser();
        when(userService.getUserByUsername("admin")).thenReturn(user);
        when(userService.isPasswordMatch("wrong", "encoded")).thenReturn(false);

        assertThatThrownBy(() -> authService.authenticate("admin", "wrong"))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(AUTH_LOGIN_BAD_CREDENTIALS.getCode());

        ArgumentCaptor<LoginLogCreateReqDTO> captor = ArgumentCaptor.forClass(LoginLogCreateReqDTO.class);
        verify(loginLogService).createLoginLog(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getResult()).isEqualTo(LoginResultEnum.BAD_CREDENTIALS.getResult());
    }

    @Test
    void authenticateRejectsDisabledUser() {
        AdminUserDO user = enabledUser();
        user.setStatus(CommonStatusEnum.DISABLE.getStatus());
        when(userService.getUserByUsername("admin")).thenReturn(user);
        when(userService.isPasswordMatch("admin123", "encoded")).thenReturn(true);

        assertThatThrownBy(() -> authService.authenticate("admin", "admin123"))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(AUTH_LOGIN_USER_DISABLED.getCode());

        ArgumentCaptor<LoginLogCreateReqDTO> captor = ArgumentCaptor.forClass(LoginLogCreateReqDTO.class);
        verify(loginLogService).createLoginLog(captor.capture());
        assertThat(captor.getValue().getResult()).isEqualTo(LoginResultEnum.USER_DISABLED.getResult());
    }

    @Test
    void authenticateReturnsUserWhenPasswordMatches() {
        AdminUserDO user = enabledUser();
        when(userService.getUserByUsername("admin")).thenReturn(user);
        when(userService.isPasswordMatch("admin123", "encoded")).thenReturn(true);

        assertThat(authService.authenticate("admin", "admin123")).isSameAs(user);
        verify(loginLogService, never()).createLoginLog(any());
    }

    @Test
    void loginCreatesTokenAndRecordsSuccessLog() {
        AdminUserDO user = enabledUser();
        when(userService.getUserByUsername("admin")).thenReturn(user);
        when(userService.isPasswordMatch("admin123", "encoded")).thenReturn(true);
        LocalDateTime expiresTime = LocalDateTime.of(2026, 12, 31, 0, 0);
        OAuth2AccessTokenDO accessToken = new OAuth2AccessTokenDO();
        accessToken.setUserId(1L);
        accessToken.setAccessToken("access-token");
        accessToken.setRefreshToken("refresh-token");
        accessToken.setExpiresTime(expiresTime);
        when(oauth2TokenService.createAccessToken(anyLong(), anyInt(), anyString(), any()))
                .thenReturn(accessToken);

        AuthLoginRespVO result = authService.login(AuthLoginReqVO.builder()
                .username("admin").password("admin123").build());

        assertThat(result.getUserId()).isEqualTo(1L);
        assertThat(result.getAccessToken()).isEqualTo("access-token");
        assertThat(result.getRefreshToken()).isEqualTo("refresh-token");
        assertThat(result.getExpiresTime()).isEqualTo(expiresTime);
        verify(oauth2TokenService).createAccessToken(1L, UserTypeEnum.ADMIN.getValue(),
                OAuth2ClientConstants.CLIENT_ID_DEFAULT, null);
        verify(userService).updateUserLogin(eq(1L), isNull());
        ArgumentCaptor<LoginLogCreateReqDTO> captor = ArgumentCaptor.forClass(LoginLogCreateReqDTO.class);
        verify(loginLogService).createLoginLog(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getUsername()).isEqualTo("admin");
        assertThat(captor.getValue().getLogType()).isEqualTo(LoginLogTypeEnum.LOGIN_USERNAME.getType());
        assertThat(captor.getValue().getResult()).isEqualTo(LoginResultEnum.SUCCESS.getResult());
    }

    @Test
    void loginRejectsFailedCaptchaWhenEnabled() {
        authService.setCaptchaEnable(true);
        when(captchaService.verification(any())).thenReturn(ResponseModel.errorMsg("验证码错误"));

        assertThatThrownBy(() -> authService.login(AuthLoginReqVO.builder()
                .username("admin").password("admin123").build()))
                .isInstanceOf(ServiceException.class)
                .extracting("code")
                .isEqualTo(AUTH_LOGIN_CAPTCHA_CODE_ERROR.getCode());

        verify(userService, never()).getUserByUsername(anyString());
        verify(oauth2TokenService, never()).createAccessToken(anyLong(), anyInt(), anyString(), any());
    }

    @Test
    void refreshTokenDelegatesAndMapsResponse() {
        LocalDateTime expiresTime = LocalDateTime.of(2026, 12, 31, 0, 0);
        OAuth2AccessTokenDO token = new OAuth2AccessTokenDO();
        token.setUserId(1L);
        token.setAccessToken("new-access");
        token.setRefreshToken("new-refresh");
        token.setExpiresTime(expiresTime);
        when(oauth2TokenService.refreshAccessToken("old-refresh", OAuth2ClientConstants.CLIENT_ID_DEFAULT))
                .thenReturn(token);

        AuthLoginRespVO result = authService.refreshToken("old-refresh");

        assertThat(result.getAccessToken()).isEqualTo("new-access");
        assertThat(result.getRefreshToken()).isEqualTo("new-refresh");
        assertThat(result.getExpiresTime()).isEqualTo(expiresTime);
    }

    @Test
    void logoutDoesNothingWhenTokenAlreadyRemoved() {
        when(oauth2TokenService.removeAccessToken("missing")).thenReturn(null);

        authService.logout("missing", LoginLogTypeEnum.LOGOUT_SELF.getType());

        verify(loginLogService, never()).createLoginLog(any());
    }

    @Test
    void logoutRecordsLogWhenTokenRemoved() {
        OAuth2AccessTokenDO token = new OAuth2AccessTokenDO();
        token.setUserId(1L);
        token.setUserType(UserTypeEnum.ADMIN.getValue());
        when(oauth2TokenService.removeAccessToken("access-token")).thenReturn(token);
        when(userService.getUser(1L)).thenReturn(enabledUser());

        authService.logout("access-token", LoginLogTypeEnum.LOGOUT_SELF.getType());

        ArgumentCaptor<LoginLogCreateReqDTO> captor = ArgumentCaptor.forClass(LoginLogCreateReqDTO.class);
        verify(loginLogService).createLoginLog(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getUsername()).isEqualTo("admin");
        assertThat(captor.getValue().getLogType()).isEqualTo(LoginLogTypeEnum.LOGOUT_SELF.getType());
        verify(oauth2TokenService, never()).createAccessToken(anyLong(), anyInt(), anyString(), any());
        List<LoginLogCreateReqDTO> logs = List.of(captor.getValue());
        assertThat(logs).hasSize(1);
    }

    private AdminUserDO enabledUser() {
        return AdminUserDO.builder()
                .id(1L)
                .username("admin")
                .password("encoded")
                .status(CommonStatusEnum.ENABLE.getStatus())
                .build();
    }

}
