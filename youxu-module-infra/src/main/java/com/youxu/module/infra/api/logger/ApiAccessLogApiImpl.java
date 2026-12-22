package com.youxu.module.infra.api.logger;

import com.youxu.framework.common.biz.infra.logger.ApiAccessLogCommonApi;
import com.youxu.framework.common.biz.infra.logger.dto.ApiAccessLogCreateReqDTO;
import com.youxu.module.infra.service.logger.ApiAccessLogService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

/**
 * API 访问日志的 API 实现类
 */
@Service
@Validated
public class ApiAccessLogApiImpl implements ApiAccessLogCommonApi {

    @Resource
    private ApiAccessLogService apiAccessLogService;

    @Override
    public void createApiAccessLog(ApiAccessLogCreateReqDTO createDTO) {
        apiAccessLogService.createApiAccessLog(createDTO);
    }

}
