package com.cinema.service.admin.strategy;

import com.cinema.common.BizException;
import com.cinema.common.ErrorCode;
import com.cinema.model.enums.PriceType;
import com.cinema.model.enums.SeatZone;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 节假日溢价策略（具体策略）：全场按 basePrice × multiplier 计价。
 *
 * <p>// @Pattern: Strategy(具体策略：节假日统一溢价), @UseCase: 课程验证活动（测试计划 §7）
 *
 * <p>课程验证活动新增（测试计划 §7 可扩展性实测，非 UC105 三档预设）：只追加本实现文件，
 * 接口/既有三实现/Resolver/调用方零改动，经 {@link PriceStrategyResolver} 构造注入自动注册。
 * 参数：{@code {"basePrice":38,"multiplier":1.2}}；
 * basePrice 必填且 &gt; 0，multiplier 必填且 &gt; 1（溢价口径，≤1 拒绝，UC105-3a 同款拒绝语义）。
 */
// @Pattern: Strategy(具体策略), @UseCase: 课程验证活动（测试计划 §7）
@Component
public class HolidayPricing implements PriceStrategy {

    /** 参数键：基础原价（与 {@link OriginalPrice} 同名参数）。 */
    static final String KEY_BASE_PRICE = OriginalPrice.KEY_BASE_PRICE;

    /** 参数键：节假日倍数。 */
    static final String KEY_MULTIPLIER = "multiplier";

    @Override
    public PriceType type() {
        return PriceType.HOLIDAY;
    }

    @Override
    public void validate(JsonNode params) {
        // basePrice 必填且 > 0；multiplier 必填且 > 1（节假日为溢价口径）
        OriginalPrice.requirePositive(params, KEY_BASE_PRICE);
        if (params == null || !params.has(KEY_MULTIPLIER) || params.get(KEY_MULTIPLIER).isNull()) {
            throw new BizException(ErrorCode.INVALID_STRATEGY_PARAM, "票价策略参数非法：" + KEY_MULTIPLIER + " 缺失");
        }
        BigDecimal multiplier = params.get(KEY_MULTIPLIER).decimalValue();
        if (multiplier.compareTo(BigDecimal.ONE) <= 0) {
            throw new BizException(ErrorCode.INVALID_STRATEGY_PARAM,
                    "票价策略参数非法：节假日倍数必须 > 1");
        }
    }

    @Override
    public BigDecimal calculate(SeatZone zone, JsonNode params) {
        BigDecimal price = params.get(KEY_BASE_PRICE).decimalValue()
                .multiply(params.get(KEY_MULTIPLIER).decimalValue());
        return price.setScale(2, RoundingMode.HALF_UP);
    }
}
