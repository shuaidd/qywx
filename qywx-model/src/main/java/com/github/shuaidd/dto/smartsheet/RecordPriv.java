package com.github.shuaidd.dto.smartsheet;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * RecordPriv
 */
@NoArgsConstructor
@Data
public class RecordPriv {
    /**
     * recordRangeType
     */
    @JsonProperty("record_range_type")
    private Integer recordRangeType;
    /**
     * recordRuleList
     */
    @JsonProperty("record_rule_list")
    private List<RecordRuleList> recordRuleList;
    /**
     * 当记录不满足条件时的权限类型：1-不可编辑 2-不可查看（record_range_type 为 2/3 时必填）
     */
    @JsonProperty("other_priv")
    private Integer otherPriv;
}
