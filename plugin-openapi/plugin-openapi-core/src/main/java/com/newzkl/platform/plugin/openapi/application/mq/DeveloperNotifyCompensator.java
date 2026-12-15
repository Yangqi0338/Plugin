package com.newzkl.platform.plugin.openapi.application.mq;


import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.newzkl.platform.base.biz.order.domain.spi.ThirdPartyCompensator;
import com.newzkl.platform.base.biz.order.facade.model.order.ThirdPartyOrderRecordDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.plugin.openapi.domain.repository.IDeveloperRepository;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.util.SignatureUtil;
import com.newzkl.platform.plugin.openapi.model.vo.DeveloperRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * 开发者通知补偿器(乐态)
 *
 * <p>重推 {@link AbstractDeveloperNotifyConsumer} 推送失败落库的记录 只负责发一次 HTTP
 * 状态与动作日志由派发器 {@code ThirdPartyOrderProcessor.compensation} 统一回写</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeveloperNotifyCompensator implements ThirdPartyCompensator {

	private final IDeveloperRepository developerRepository;

	@Override
	public void compensation(ThirdPartyOrderRecordDTO request) {
		log.info("开始补偿开发者通知: {}", request.getBizOrderNo());
		String appId = request.getBizOrderNo();
		DeveloperRes developer = developerRepository.developerVOByAppId(appId);
		if (developer == null) {
			request.setRequestStatus(CommonEnum.RequestStatusEnum.FAILED);
			request.setErrorMessage("开发者不存在 appId=" + appId);
			log.warn("开发者通知补偿终止 开发者不存在 appId={}", appId);
			return;
		}
		try {
			String notifyAddress = DeveloperNotification.address(developer, request.getRequestJson());
			if (StrUtil.isBlank(notifyAddress)) {
				request.setRequestStatus(CommonEnum.RequestStatusEnum.FAILED);
				request.setErrorMessage("开发者未配置回调地址 appId=" + appId);
				log.warn("开发者通知补偿终止 未配置回调地址 appId={}", appId);
				return;
			}
			String requestBody = request.getRequestJson();
			String timeStamp = String.valueOf(System.currentTimeMillis());
			String randomNumber = UUID.randomUUID().toString();
			String sign = SignatureUtil.notifySign(requestBody, appId, developer.getSecret(), timeStamp, randomNumber);
			HttpRequest httpRequest = HttpRequest.post(notifyAddress)
					.header(Constants.APP_ID, appId)
					.header(Constants.SIGN, sign)
					.header(Constants.TIME_STAMP, timeStamp)
					.header(Constants.RANDOM_NUMBER, randomNumber)
					.contentType(ContentType.JSON.getValue())
					.body(requestBody);
			String responseBody;
			int httpStatus;
			try (HttpResponse httpResponse = httpRequest.execute()) {
				responseBody = httpResponse.body();
				httpStatus = httpResponse.getStatus();
			}
			log.info("补偿任务 乐态 入参：{},返回参数：{}", requestBody, responseBody);
			if (DeveloperNotification.success(responseBody, httpStatus)) {
				request.setRequestStatus(CommonEnum.RequestStatusEnum.SUCCESS);
				request.setResponseJson(responseBody);
				log.info("补偿任务 乐态 通知成功, url:{}, httpStatus:{}, response:{}",
						notifyAddress, httpStatus, responseBody);
			} else {
				request.setRequestStatus(CommonEnum.RequestStatusEnum.FAILED);
				request.setResponseJson(responseBody);
				request.setErrorMessage("通知失败 httpStatus=" + httpStatus);
			}
		} catch (Exception e) {
			request.setRequestStatus(CommonEnum.RequestStatusEnum.FAILED);
			request.setErrorMessage(e.getMessage());
			log.error("开发者通知补偿失败，调用API异常。业务号: {}", request.getBizOrderNo(), e);
		}
	}

	@Override
	public boolean supports(ThirdPartyOrderEnum.PlatformTypeEnum platformType) {
		return ThirdPartyOrderEnum.PlatformTypeEnum.LE_TAI == platformType;
	}
}
