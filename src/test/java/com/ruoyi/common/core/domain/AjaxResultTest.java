package com.ruoyi.common.core.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AjaxResultTest
{
    @Test
    void successWithStringDataKeepsDataInDataField()
    {
        String dataUrl = "data:image/png;base64,AAAA";

        AjaxResult result = AjaxResult.success(dataUrl);

        assertEquals(200, result.getCode());
        assertEquals("操作成功", result.getMsg());
        assertEquals(dataUrl, result.getData());
    }
}
