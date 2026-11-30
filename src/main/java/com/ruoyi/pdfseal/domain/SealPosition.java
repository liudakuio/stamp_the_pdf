package com.ruoyi.pdfseal.domain;

/**
 * 印章在 PDF 页面上的定位参数。
 * 坐标原点在页面左下角（PDF 原生坐标系），单位为 point。
 * x / y 表示印章中心点，不是左上角 —— 这样旋转后视觉中心不会偏移。
 */
public class SealPosition
{
    /** 页码，从 1 开始 */
    private int page = 1;
    /** 印章中心 X 坐标 */
    private float x;
    /** 印章中心 Y 坐标（左下原点） */
    private float y;
    /** 印章未旋转时的宽度 */
    private float width;
    /** 印章未旋转时的高度 */
    private float height;
    /** 顺时针旋转角度，可以是负数 */
    private float rotation;
    /** 透明度，0 ~ 1 */
    private float opacity = 1f;

    public int getPage()
    {
        return page;
    }

    public void setPage(int page)
    {
        this.page = page;
    }

    public float getX()
    {
        return x;
    }

    public void setX(float x)
    {
        this.x = x;
    }

    public float getY()
    {
        return y;
    }

    public void setY(float y)
    {
        this.y = y;
    }

    public float getWidth()
    {
        return width;
    }

    public void setWidth(float width)
    {
        this.width = width;
    }

    public float getHeight()
    {
        return height;
    }

    public void setHeight(float height)
    {
        this.height = height;
    }

    public float getRotation()
    {
        return rotation;
    }

    public void setRotation(float rotation)
    {
        this.rotation = rotation;
    }

    public float getOpacity()
    {
        return opacity;
    }

    public void setOpacity(float opacity)
    {
        this.opacity = opacity;
    }
}
