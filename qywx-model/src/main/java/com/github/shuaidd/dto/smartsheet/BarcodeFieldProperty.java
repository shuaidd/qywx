package com.github.shuaidd.dto.smartsheet;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class BarcodeFieldProperty {

    /**
     * 仅限手机扫描录入
     */
    @JsonProperty("mobile_scan_only")
    private Boolean mobileScanOnly;
}
