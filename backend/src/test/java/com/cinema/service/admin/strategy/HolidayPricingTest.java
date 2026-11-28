package com.cinema.service.admin.strategy;

import com.cinema.common.BizException;
import com.cinema.model.enums.SeatZone;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 课程验证活动 · 可扩展性实测（测试计划 §7）：新增节假日策略的单元验证。
 *
 * <p>纯单元测试（风格对齐 {@link PriceStrategyTest}）：计价 38×1.2=45.60（HALF_UP 两位），
 * 参数非法（multiplier ≤ 1 / 缺失）拒绝，口径与 UC105 三档一致。
 */
@DisplayName("课程验证：HolidayPricing 计价正确且参数非法拒绝（测试计划 §7 可扩展性实测）")
class HolidayPricingTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HolidayPricing holidayPricing = new HolidayPricing();

    @Test
    @DisplayName("计价口径：38×1.2=45.60（HALF_UP 两位），全场类策略忽略分区")
    void calculateMultipliesAndRoundsHalfUp() throws Exception {
        JsonNode params = objectMapper.readTree("{\"basePrice\":38,\"multiplier\":1.2}");

        BigDecimal golden = holidayPricing.calculate(SeatZone.GOLDEN, params);

        assertEquals(0, new BigDecimal("45.60").compareTo(golden), "节假日价应为 38×1.2=45.60");
        assertEquals(2, golden.scale());
        assertEquals(golden, holidayPricing.calculate(SeatZone.NORMAL, params), "全场类策略忽略分区");
    }

    @Test
    @DisplayName("参数非法拒绝：multiplier≤1 与缺失均抛 INVALID_STRATEGY_PARAM(11003)")
    void validateRejectsIllegalParams() throws Exception {
        BizException notGreaterThanOne = assertThrows(BizException.class,
                () -> holidayPricing.validate(objectMapper.readTree("{\"basePrice\":38,\"multiplier\":1}")));
        BizException missing = assertThrows(BizException.class,
                () -> holidayPricing.validate(objectMapper.readTree("{\"basePrice\":38}")));

        assertEquals(11003, notGreaterThanOne.getCode(), "multiplier ≤ 1 应拒绝");
        assertEquals(11003, missing.getCode(), "multiplier 缺失应拒绝");
    }
}
