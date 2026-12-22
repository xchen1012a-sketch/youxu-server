package com.youxu.framework.common.util.string;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class StrUtilsTest {

    @Test
    void maxLengthTruncatesWithEllipsis() {
        assertThat(StrUtils.maxLength("abcdef", 4)).isEqualTo("a...");
        assertThat(StrUtils.maxLength("abc", 6)).isEqualTo("abc");
        assertThat(StrUtils.maxLength("a", 4)).isEqualTo("a");
    }

    @Test
    void startWithAnyHandlesEmptyInput() {
        assertThat(StrUtils.startWithAny("youxu", List.of("you", "xu"))).isTrue();
        assertThat(StrUtils.startWithAny("youxu", List.of("YOU"))).isFalse();
        assertThat(StrUtils.startWithAny("", List.of("you"))).isFalse();
        assertThat(StrUtils.startWithAny("youxu", List.of())).isFalse();
    }

    @Test
    void splitHelpersParseDelimitedValues() {
        assertThat(StrUtils.splitToLongSet("1,2,3")).containsExactlyInAnyOrder(1L, 2L, 3L);
        assertThat(StrUtils.splitToLong("1-2", "-")).containsExactly(1L, 2L);
        assertThat(StrUtils.splitToInteger("4,5", ",")).containsExactly(4, 5);
    }

    @Test
    void removeLineContainsFiltersMatchingLines() {
        assertThat(StrUtils.removeLineContains("keep\nskip-me\nkeep2", "skip")).isEqualTo("keep\nkeep2");
        assertThat(StrUtils.removeLineContains("keep", "")).isEqualTo("keep");
    }

    @Test
    void maskNameKeepsFirstCharacterAndMasksRest() {
        assertThat(StrUtils.maskName("张三")).isEqualTo("张*");
        assertThat(StrUtils.maskName("欧阳娜娜")).isEqualTo("欧***");
        assertThat(StrUtils.maskName("张")).isEqualTo("张*");
        assertThat(StrUtils.maskName("  张三  ")).isEqualTo("张*");
        assertThat(StrUtils.maskName("  ")).isEmpty();
        assertThat(StrUtils.maskName(null)).isEmpty();
    }

    @Test
    void maskNameDoesNotSplitSurrogatePair() {
        String name = "😀a";
        assertThat(StrUtils.maskName(name)).isEqualTo("😀*");
        assertThat(StrUtils.maskName("😀")).isEqualTo("😀*");
    }

}
