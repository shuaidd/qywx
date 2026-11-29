package com.github.shuaidd.dto.wedoc;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Watermark
 */
@NoArgsConstructor
@Data
public class Watermark {
    /**
     * 水印间距类型，合法值为 1 / 2（实测传 0 返回 errcode 640051 invalid param）
     */
    @JsonProperty("margin_type")
    private Integer marginType;
    /**
     * showVisitorName
     */
    @JsonProperty("show_visitor_name")
    private Boolean showVisitorName;
    /**
     * showText
     */
    @JsonProperty("show_text")
    private Boolean showText;
    /**
     * 自定义水印文本。实测当前只要 text 非空，服务端一律返回 errcode -1 系统繁忙（属上游限制）；只开 showText 不传 text 可成功
     */
    @JsonProperty("text")
    private String text;
}
