package com.newzkl.platform.plugin.openapi.application.mq;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.HttpException;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.newzkl.platform.base.biz.order.domain.service.ThirdPartyOrderDomain;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.plugin.openapi.domain.repository.IDeveloperRepository;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.util.SignatureUtil;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperRes;
import lombok.extern.slf4j.Slf4j;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;


/** MQ 消费与平台刷新共用签名、路由及失败补偿记录。 */
@Component
@Slf4j
@RequiredArgsConstructor
public class DeveloperNotifySender {
    private final IDeveloperRepository developerRepository;
    private final ThirdPartyOrderDomain thirdPartyOrderDomain;

    public void send(Long accountId, String requestBody) {
        DeveloperRes developer = developerRepository.developerVOByAccountId(accountId);
        String url = developer == null ? null : DeveloperNotification.address(developer, requestBody);
        if (StrUtil.isBlank(url)) {
            log.warn("开发者通知跳过 无回调地址 accountId={}", accountId);
            return;
        }
        pushOne(developer, url, requestBody);
    }

    /**
     * 向单个开发者推送通知 失败落 record
     *
     * @param developer   开发者(含回调地址+appId)
     * @param requestBody 事件体 JSON
     */
    private void pushOne(DeveloperRes developer, String url, String requestBody) {
        String appId = developer.getAppId();
        String timeStamp = String.valueOf(System.currentTimeMillis());
        String randomNumber = UUID.randomUUID().toString();
        String sign = SignatureUtil.notifySign(requestBody, appId, developer.getSecret(), timeStamp, randomNumber);
        HttpRequest httpRequest = HttpRequest.post(url)
                .header(Constants.APP_ID, appId)
                .header(Constants.SIGN, sign)
                .header(Constants.TIME_STAMP, timeStamp)
                .header(Constants.RANDOM_NUMBER, randomNumber)
                .contentType(ContentType.JSON.getValue())
                .body(requestBody);
        try (HttpResponse httpResponse = httpRequest.execute()) {
            String responseBody = httpResponse.body();
            int httpStatus = httpResponse.getStatus();
            if (DeveloperNotification.success(responseBody, httpStatus)) {
                log.info("开发者通知成功 url={} appId={} status={}", url, appId, httpStatus);
            } else {
                thirdPartyOrderDomain.recordAction(ThirdPartyOrderEnum.PlatformTypeEnum.LE_TAI, appId, ThirdPartyOrderEnum.Action.NOTIFY, null,
                        requestBody, responseBody, CommonEnum.RequestStatusEnum.FAILED, "通知失败");
                log.error("开发者通知失败 url={} appId={} status={} resp={}", url, appId, httpStatus, responseBody);
            }
        } catch (HttpException e) {
            thirdPartyOrderDomain.recordAction(ThirdPartyOrderEnum.PlatformTypeEnum.LE_TAI, appId, ThirdPartyOrderEnum.Action.NOTIFY, null,
                    requestBody, "接口响应异常--调用失败", CommonEnum.RequestStatusEnum.FAILED, "通知失败");
            log.error("开发者通知异常 url={} appId={}", url, appId, e);
        }
    }
}
