package com.ruoyi.pdfseal.util;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;

/**
 * 印章图片处理器：把 PNG / JPG / PDF 三种印章统一转成带透明通道的 BufferedImage。
 * 纯工具类，不依赖 Spring、不依赖若依任何类，可以单独拿出去用。
 */
public final class SealImageProcessor
{
    /** 印章渲染精度。300 DPI 打印级，印出来的章边缘不会糊。 */
    private static final int RENDER_DPI = 300;

    private SealImageProcessor()
    {
    }

    /**
     * 读取印章文件并转成透明底图片。
     * PDF 印章取第一页渲染；白底 PNG / JPG 做去白；本来就有透明通道的 PNG 原样保留。
     */
    public static BufferedImage load(byte[] bytes, String filename) throws IOException
    {
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);

        if (name.endsWith(".pdf"))
        {
            try (PDDocument doc = PDDocument.load(bytes))
            {
                if (doc.getNumberOfPages() == 0)
                {
                    throw new IOException("印章 PDF 没有任何页面");
                }
                PDFRenderer renderer = new PDFRenderer(doc);
                BufferedImage rendered = renderer.renderImageWithDPI(0, RENDER_DPI);
                return trimTransparent(removeWhiteBackground(toArgb(rendered)));
            }
        }

        BufferedImage src = ImageIO.read(new ByteArrayInputStream(bytes));
        if (src == null)
        {
            throw new IOException("无法识别印章格式，仅支持 PNG / JPG / PDF");
        }
        BufferedImage argb = toArgb(src);
        if (name.endsWith(".jpg") || name.endsWith(".jpeg") || !hasTransparentPixel(argb))
        {
            return trimTransparent(removeWhiteBackground(argb));
        }
        return trimTransparent(argb);
    }

    /** 裁掉透明留白，避免图片四周空白参与比例计算导致印章被拉伸。 */
    private static BufferedImage trimTransparent(BufferedImage src)
    {
        int w = src.getWidth();
        int h = src.getHeight();
        int minX = w;
        int minY = h;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                if (((src.getRGB(x, y) >>> 24) & 0xFF) > 50)
                {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0)
        {
            return src;
        }
        int margin = 2;
        minX = Math.max(0, minX - margin);
        minY = Math.max(0, minY - margin);
        maxX = Math.min(w - 1, maxX + margin);
        maxY = Math.min(h - 1, maxY + margin);
        return src.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    /**
     * 按目标尺寸、旋转角、透明度变换印章。
     * 旋转会放大画布，返回图片的宽高是旋转后的外接矩形。
     */
    public static BufferedImage transform(BufferedImage src, float widthPt, float heightPt,
            float rotation, float opacity)
    {
        int targetW = Math.max(1, Math.round(widthPt * RENDER_DPI / 72f));
        int targetH = Math.max(1, Math.round(heightPt * RENDER_DPI / 72f));

        BufferedImage scaled = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g1 = scaled.createGraphics();
        g1.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g1.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g1.drawImage(src, 0, 0, targetW, targetH, null);
        g1.dispose();

        double rad = Math.toRadians(rotation);
        int canvasW = (int) Math.ceil(Math.abs(targetW * Math.cos(rad)) + Math.abs(targetH * Math.sin(rad)));
        int canvasH = (int) Math.ceil(Math.abs(targetW * Math.sin(rad)) + Math.abs(targetH * Math.cos(rad)));
        canvasW = Math.max(1, canvasW);
        canvasH = Math.max(1, canvasH);

        BufferedImage rotated = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = rotated.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(canvasW / 2.0, canvasH / 2.0);
        g2.rotate(rad);
        g2.drawImage(scaled, -targetW / 2, -targetH / 2, null);
        g2.dispose();

        if (opacity < 0.999f)
        {
            applyOpacity(rotated, opacity);
        }
        return rotated;
    }

    /** 输出 PNG 字节，保留透明通道。 */
    public static byte[] toPng(BufferedImage image) throws IOException
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static BufferedImage toArgb(BufferedImage src)
    {
        if (src.getType() == BufferedImage.TYPE_INT_ARGB)
        {
            return src;
        }
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return out;
    }

    private static boolean hasTransparentPixel(BufferedImage img)
    {
        int w = img.getWidth();
        int h = img.getHeight();
        int step = Math.max(1, Math.min(w, h) / 100);
        for (int y = 0; y < h; y += step)
        {
            for (int x = 0; x < w; x += step)
            {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) < 250)
                {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 去白底：接近纯白的像素变全透明，浅灰边缘做渐变，保证红章边缘不出现白边。
     * 判断依据是 RGB 三通道最小值，红章（如 192,0,0）的最小值为 0，会被完整保留。
     */
    private static BufferedImage removeWhiteBackground(BufferedImage src)
    {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                int rgb = src.getRGB(x, y);
                int a = (rgb >>> 24) & 0xFF;
                if (a == 0)
                {
                    continue;
                }
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int min = Math.min(r, Math.min(g, b));
                int newAlpha;
                if (min >= 248)
                {
                    newAlpha = 0;
                }
                else if (min >= 225)
                {
                    newAlpha = (int) (255 * (248 - min) / 23f);
                }
                else
                {
                    newAlpha = 255;
                }
                if (newAlpha < a)
                {
                    a = newAlpha;
                }
                out.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        return out;
    }

    private static void applyOpacity(BufferedImage img, float opacity)
    {
        int w = img.getWidth();
        int h = img.getHeight();
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                int rgb = img.getRGB(x, y);
                int a = Math.round(((rgb >>> 24) & 0xFF) * opacity);
                img.setRGB(x, y, (a << 24) | (rgb & 0x00FFFFFF));
            }
        }
    }
}
