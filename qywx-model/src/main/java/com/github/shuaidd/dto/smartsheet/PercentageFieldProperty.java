package com.github.shuaidd.dto.smartsheet;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class PercentageFieldProperty {

    /**
     * 小数位数，即数字精度
     */
    @JsonProperty("decimal_places")
    private Integer decimalPlaces;
    /**
     * 是否使用千位符，设置后数字字段将以英文逗号分隔千分位，如 1,000
     */
    @JsonProperty("use_separate")
    private Boolean useSeparate;
}
