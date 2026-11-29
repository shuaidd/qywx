package com.github.shuaidd.dto.wedoc;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author ddshuai
 */
@NoArgsConstructor
@Data
public class DeleteDimension {

    /**
     * 工作表唯一标识
     */
    @JsonProperty("sheet_id")
    private String sheetId;
    /**
     * 声明删除的维度为行或者列：必须是大写单数 ROW / COLUMN（复数 ROWS、COLUMNS 或小写都返回 errcode 2400001）
     */
    @JsonProperty("dimension")
    private String dimension;
    /**
     * 删除行列的起始序号（从1开始）
     */
    @JsonProperty("start_index")
    private Integer startIndex;
    /**
     * 删除行列的终止序号（从1开始）；区间左闭右开 [start_index, end_index)，不含 end_index 这一维度
     */
    @JsonProperty("end_index")
    private Integer endIndex;
}
