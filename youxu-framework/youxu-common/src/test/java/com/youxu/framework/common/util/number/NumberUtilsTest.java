package com.youxu.framework.common.util.number;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NumberUtilsTest {

    @Test
    void parseNullAndEmptyValues() {
        assertThat(NumberUtils.parseLong("")).isNull();
        assertThat(NumberUtils.parseLong(null)).isNull();
        assertThat(NumberUtils.parseLong("12")).isEqualTo(12L);
        assertThat(NumberUtils.parseInt("")).isNull();
        assertThat(NumberUtils.parseInt("34")).isEqualTo(34);
    }

    @Test
    void zeroIfNullReturnsZeroOnlyForNull() {
        assertThat(NumberUtils.zeroIfNull(null)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(NumberUtils.zeroIfNull(new BigDecimal("1.5"))).isEqualByComparingTo("1.5");
    }

    @Test
    void getPlainStringLengthMatchesPlainTextLength() {
        assertThat(NumberUtils.getPlainStringLength(new BigDecimal("12.3400"))).isEqualTo(5);
        assertThat(NumberUtils.getPlainStringLength(new BigDecimal("-0.05"))).isEqualTo(5);
        assertThat(NumberUtils.getPlainStringLength(new BigDecimal("0"))).isEqualTo(1);
        assertThat(NumberUtils.getPlainStringLength(new BigDecimal("100.000"))).isEqualTo(3);
        assertThat(NumberUtils.getPlainStringLength(new BigDecimal("-12.34"))).isEqualTo(6);
    }

    @Test
    void parseFirstBigDecimalReadsFirstNumber() {
        assertThat(NumberUtils.parseFirstBigDecimal("共 1,234.50 元")).isEqualByComparingTo("1234.50");
        assertThat(NumberUtils.parseFirstBigDecimal("")).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(NumberUtils.parseFirstBigDecimal(null)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void mulReturnsNullIfAnyFactorIsNull() {
        assertThat(NumberUtils.mul(new BigDecimal("2"), new BigDecimal("3"))).isEqualByComparingTo("6");
        assertThat(NumberUtils.mul(new BigDecimal("2"), null)).isNull();
    }

    @Test
    void isAllNumberRequiresNonEmptyAllNumbers() {
        assertThat(NumberUtils.isAllNumber(List.of("1", "2.5", "-3"))).isTrue();
        assertThat(NumberUtils.isAllNumber(List.of("1", "abc"))).isFalse();
        assertThat(NumberUtils.isAllNumber(List.of())).isFalse();
    }

}
