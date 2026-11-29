package com.github.shuaidd.dto.smartsheet;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 查询记录的排序条件：官方查询记录接口只认 field_title（按 field_id 排序会被忽略）
 */
@NoArgsConstructor
@Data
public class RecordSortInfo {
    @JsonProperty("field_title")
    private String fieldTitle;
    @JsonProperty("desc")
    private Boolean desc;
}
