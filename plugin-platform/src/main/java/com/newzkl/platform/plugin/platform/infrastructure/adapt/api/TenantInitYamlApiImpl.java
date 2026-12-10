package com.newzkl.platform.plugin.platform.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.cloud.nacos.NacosConfigProperties;
import com.alibaba.nacos.api.exception.NacosException;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantInitYamlApi;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.representer.Representer;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 基于总平台模板生成分发初始化配置
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantInitYamlApiImpl implements TenantInitYamlApi {

    private static final String TEMPLATE_DATA_ID = "platform-scm.yml";

    private final ObjectProvider<NacosConfigManager> nacosConfigManagerProvider;

    @Override
    public String render(String appId, String appSecret) {
        ThrowsException.isTrue(StrUtil.hasBlank(appId, appSecret), BaseErrorCode.PARAM, "租户缺少 OpenAPI 接入凭证");
        return renderTemplate(readTemplate(), appId, appSecret);
    }

    private String readTemplate() {
        NacosConfigManager manager = nacosConfigManagerProvider.getIfAvailable();
        ThrowsException.isTrue(manager == null, BaseErrorCode.NOT_SERVICE);
        NacosConfigProperties config = manager.getNacosConfigProperties();
        try {
            String template = manager.getConfigService().getConfig(TEMPLATE_DATA_ID, config.getGroup(),
                    config.getTimeout());
            ThrowsException.isTrue(StrUtil.isBlank(template), BaseErrorCode.NODATA,
                    "Nacos 分发配置模板 " + TEMPLATE_DATA_ID);
            return template;
        } catch (NacosException e) {
            log.warn("读取分发配置模板 {} 失败，Nacos 错误码 {}", TEMPLATE_DATA_ID, e.getErrCode());
            return ThrowsException.exception(BaseErrorCode.REMOTE, "读取 Nacos 分发配置模板 " + TEMPLATE_DATA_ID);
        }
    }

    private static String renderTemplate(String template, String appId, String appSecret) {
        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setAllowDuplicateKeys(false);
        DumperOptions dumperOptions = new DumperOptions();
        dumperOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        Yaml yaml = new Yaml(new SafeConstructor(loaderOptions), new Representer(dumperOptions), dumperOptions,
                loaderOptions);
        try {
            Object document = yaml.load(template);
            if (!(document instanceof Map<?, ?> root) || !(root.get("platform") instanceof Map<?, ?> platform)
                    || !(platform.get("api") instanceof Map<?, ?> api)) {
                return ThrowsException.exception(BaseErrorCode.PARAM, TEMPLATE_DATA_ID + " 缺少 platform.api 配置");
            }
            Map<Object, Object> apiConfig = new LinkedHashMap<>(api);
            apiConfig.remove("appId");
            apiConfig.remove("app_id");
            apiConfig.remove("appSecret");
            apiConfig.remove("app_secret");
            apiConfig.put("app-id", appId);
            apiConfig.put("app-secret", appSecret);

            Map<Object, Object> platformConfig = new LinkedHashMap<>(platform);
            platformConfig.put("api", apiConfig);
            Map<Object, Object> scmConfig = new LinkedHashMap<>(root);
            scmConfig.put("platform", platformConfig);
            return yaml.dump(scmConfig);
        } catch (YAMLException e) {
            return ThrowsException.exception(BaseErrorCode.PARAM, TEMPLATE_DATA_ID + " 的 YAML 格式无效");
        }
    }
}
