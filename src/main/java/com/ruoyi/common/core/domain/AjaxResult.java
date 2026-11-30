package com.ruoyi.common.core.domain;

import java.io.Serializable;

/**
 * 与若依风格兼容的最小通用响应对象，供前端 ok() 判断使用。
 */
public class AjaxResult implements Serializable
{
    private static final long serialVersionUID = 1L;

    public static final int SUCCESS = 200;
    public static final int ERROR = 500;

    private int code;
    private String msg;
    private Object data;

    public AjaxResult()
    {
    }

    public AjaxResult(int code, String msg, Object data)
    {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static AjaxResult success()
    {
        return new AjaxResult(SUCCESS, "操作成功", null);
    }

    public static AjaxResult success(Object data)
    {
        return success("操作成功", data);
    }

    public static AjaxResult success(String msg, Object data)
    {
        return new AjaxResult(SUCCESS, msg, data);
    }

    public static AjaxResult error(String msg)
    {
        return new AjaxResult(ERROR, msg, null);
    }

    public int getCode()
    {
        return code;
    }

    public void setCode(int code)
    {
        this.code = code;
    }

    public String getMsg()
    {
        return msg;
    }

    public void setMsg(String msg)
    {
        this.msg = msg;
    }

    public Object getData()
    {
        return data;
    }

    public void setData(Object data)
    {
        this.data = data;
    }
}
