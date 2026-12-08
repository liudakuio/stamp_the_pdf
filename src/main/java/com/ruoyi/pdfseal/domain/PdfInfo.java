package com.ruoyi.pdfseal.domain;

import java.util.Arrays;

/**
 * 上传成功后返回给前端的 PDF 元信息。
 * 只描述页面数量和每页尺寸，不含文件本身，方便前端做坐标换算。
 */
public class PdfInfo
{
    private String token;
    private int pages;
    /** 每页宽度，单位 PDF point（1 point = 1/72 inch），下标从 0 开始 */
    private float[] widths;
    /** 每页高度，单位同上 */
    private float[] heights;
    /** 每页旋转角度（0 / 90 / 180 / 270），前端据此判断视觉方向并换算坐标 */
    private int[] rotations;

    public String getToken()
    {
        return token;
    }

    public void setToken(String token)
    {
        this.token = token;
    }

    public int getPages()
    {
        return pages;
    }

    public void setPages(int pages)
    {
        this.pages = pages;
    }

    public float[] getWidths()
    {
        return widths;
    }

    public void setWidths(float[] widths)
    {
        this.widths = widths;
    }

    public float[] getHeights()
    {
        return heights;
    }

    public void setHeights(float[] heights)
    {
        this.heights = heights;
    }

    public int[] getRotations()
    {
        return rotations;
    }

    public void setRotations(int[] rotations)
    {
        this.rotations = rotations;
    }

    @Override
    public String toString()
    {
        return "PdfInfo{token='" + token + "', pages=" + pages
                + ", widths=" + Arrays.toString(widths)
                + ", heights=" + Arrays.toString(heights)
                + ", rotations=" + Arrays.toString(rotations) + '}';
    }
}
