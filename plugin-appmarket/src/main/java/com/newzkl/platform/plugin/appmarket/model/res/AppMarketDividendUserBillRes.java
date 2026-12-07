package com.newzkl.platform.plugin.appmarket.model.res;

import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendUserBillDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 应用市场分红人员明细出参
 *
 * <p>账单人员明细, 账号昵称与头像经账号端口按页补齐</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppMarketDividendUserBillRes extends AppMarketDividendUserBillDTO {

    /**
     * 用户昵称
     * @ext 账号查不到时留空
     */
    private String nickname;

    /**
     * 用户头像
     * @ext 账号查不到时留空
     */
    private String head;
}
