package com.youxu.framework.security.core.filter;

import com.youxu.framework.common.biz.system.oauth2.OAuth2TokenCommonApi;
import com.youxu.framework.common.biz.system.oauth2.dto.OAuth2AccessTokenCheckRespDTO;
import com.youxu.framework.common.enums.UserTypeEnum;
import com.youxu.framework.common.exception.ServiceException;
import com.youxu.framework.common.pojo.CommonResult;
import com.youxu.framework.security.config.SecurityProperties;
import com.youxu.framework.security.core.LoginUser;
import com.youxu.framework.security.core.util.SecurityFrameworkUtils;
import com.youxu.framework.web.config.WebProperties;
import com.youxu.framework.web.core.handler.GlobalExceptionHandler;
import com.youxu.framework.web.core.util.WebFrameworkUtils;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TokenAuthenticationFilterTest {

    private SecurityProperties securityProperties;
    private GlobalExceptionHandler globalExceptionHandler;
    private OAuth2TokenCommonApi oauth2TokenApi;
    private TokenAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        new WebFrameworkUtils(new WebProperties());
        securityProperties = new SecurityProperties();
        globalExceptionHandler = mock(GlobalExceptionHandler.class);
        oauth2TokenApi = mock(OAuth2TokenCommonApi.class);
        filter = new TokenAuthenticationFilter(securityProperties, globalExceptionHandler, oauth2TokenApi);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void mockLoginBuildsLoginUserFromTokenAndTenantHeader() throws Exception {
        securityProperties.setMockEnable(true);
        securityProperties.setMockSecret("test");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer test42");
        request.addHeader(WebFrameworkUtils.HEADER_TENANT_ID, "7");
        WebFrameworkUtils.setLoginUserType(request, UserTypeEnum.ADMIN.getValue());
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        LoginUser loginUser = SecurityFrameworkUtils.getLoginUser();
        assertThat(loginUser).isNotNull();
        assertThat(loginUser.getId()).isEqualTo(42L);
        assertThat(loginUser.getUserType()).isEqualTo(UserTypeEnum.ADMIN.getValue());
        assertThat(loginUser.getTenantId()).isEqualTo(7L);
        verify(chain).doFilter(any(), any());
    }

    @Test
    void mockLoginIsIgnoredWhenDisabled() throws Exception {
        securityProperties.setMockEnable(false);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer test42");
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertThat(SecurityFrameworkUtils.getLoginUser()).isNull();
        verify(chain).doFilter(any(), any());
    }

    @Test
    void realTokenBuildsLoginUserFromOAuth2Api() throws Exception {
        OAuth2AccessTokenCheckRespDTO token = new OAuth2AccessTokenCheckRespDTO();
        token.setUserId(9L);
        token.setUserType(UserTypeEnum.ADMIN.getValue());
        token.setTenantId(1L);
        token.setUserInfo(Map.of("nickname", "管理员"));
        token.setScopes(List.of("user:query"));
        when(oauth2TokenApi.checkAccessToken("real-token")).thenReturn(token);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer real-token");
        WebFrameworkUtils.setLoginUserType(request, UserTypeEnum.ADMIN.getValue());
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        LoginUser loginUser = SecurityFrameworkUtils.getLoginUser();
        assertThat(loginUser).isNotNull();
        assertThat(loginUser.getId()).isEqualTo(9L);
        assertThat(loginUser.getTenantId()).isEqualTo(1L);
        assertThat(loginUser.getInfo()).containsEntry("nickname", "管理员");
        assertThat(loginUser.getScopes()).containsExactly("user:query");
        verify(chain).doFilter(any(), any());
    }

    @Test
    void invalidTokenIsIgnoredAndChainContinues() throws Exception {
        when(oauth2TokenApi.checkAccessToken("bad-token")).thenThrow(new ServiceException(401, "令牌无效"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer bad-token");
        WebFrameworkUtils.setLoginUserType(request, UserTypeEnum.ADMIN.getValue());
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertThat(SecurityFrameworkUtils.getLoginUser()).isNull();
        verify(chain).doFilter(any(), any());
    }

    @Test
    void userTypeMismatchReturnsErrorJsonWithoutContinuingChain() throws Exception {
        OAuth2AccessTokenCheckRespDTO token = new OAuth2AccessTokenCheckRespDTO();
        token.setUserId(9L);
        token.setUserType(UserTypeEnum.MEMBER.getValue());
        when(oauth2TokenApi.checkAccessToken("member-token")).thenReturn(token);
        when(globalExceptionHandler.allExceptionHandler(any(), any()))
                .thenReturn(CommonResult.error(403, "错误的用户类型"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer member-token");
        WebFrameworkUtils.setLoginUserType(request, UserTypeEnum.ADMIN.getValue());
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getContentAsString()).contains("403", "错误的用户类型");
        verify(chain, never()).doFilter(any(), any());
    }

}
