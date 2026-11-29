package com.github.shuaidd.dto.smartsheet;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class ReferenceFieldProperty {

    @JsonProperty("sub_id")
    private String subId;
    /**
     * 关联字段的 ID。官方参数名为 field_id，Java 字段名沿用 filedId 以兼容既有调用方
     */
    @JsonProperty("field_id")
    private String filedId;
    @JsonProperty("is_multiple")
    private Boolean isMultiple;
    @JsonProperty("view_id")
    private String viewId;
}
