package com.ruoyi.pdfseal.service.impl;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Service;
import com.ruoyi.pdfseal.domain.PdfInfo;
import com.ruoyi.pdfseal.domain.SealPosition;
import com.ruoyi.pdfseal.service.PdfSealService;
import com.ruoyi.pdfseal.util.SealImageProcessor;

/**
 * 基于 PDFBox 的默认实现。
 * 印章图片按 300 DPI 处理，写回 PDF 时按 72 point/inch 换算，保证打印清晰。
 */
@Service
public class PdfSealServiceImpl implements PdfSealService
{
    private static final int SEAL_DPI = 300;

    @Override
    public PdfInfo inspectPdf(byte[] pdfBytes) throws IOException
    {
        try (PDDocument doc = PDDocument.load(pdfBytes))
        {
            int pages = doc.getNumberOfPages();
            if (pages == 0)
            {
                throw new IOException("PDF 没有任何页面");
            }
            float[] widths = new float[pages];
            float[] heights = new float[pages];
            int[] rotations = new int[pages];
            for (int i = 0; i < pages; i++)
            {
                org.apache.pdfbox.pdmodel.common.PDRectangle box = doc.getPage(i).getMediaBox();
                widths[i] = box.getWidth();
                heights[i] = box.getHeight();
                rotations[i] = doc.getPage(i).getRotation();
            }
            PdfInfo info = new PdfInfo();
            info.setPages(pages);
            info.setWidths(widths);
            info.setHeights(heights);
            info.setRotations(rotations);
            return info;
        }
    }

    @Override
    public byte[] renderPreview(byte[] pdfBytes, int page, int dpi) throws IOException
    {
        try (PDDocument doc = PDDocument.load(pdfBytes))
        {
            if (page < 1 || page > doc.getNumberOfPages())
            {
                throw new IOException("页码超出范围：1 ~ " + doc.getNumberOfPages());
            }
            PDFRenderer renderer = new PDFRenderer(doc);
            BufferedImage image = renderer.renderImageWithDPI(page - 1, dpi);
            return SealImageProcessor.toPng(image);
        }
    }

    @Override
    public byte[] stamp(byte[] pdfBytes, byte[] sealBytes, String sealFilename, SealPosition pos) throws IOException
    {
        return stamp(pdfBytes, sealBytes, sealFilename, Collections.singletonList(pos));
    }

    @Override
    public byte[] stamp(byte[] pdfBytes, byte[] sealBytes, String sealFilename,
            List<SealPosition> positions) throws IOException
    {
        if (positions == null || positions.isEmpty())
        {
            throw new IOException("没有需要盖章的位置");
        }

        try (PDDocument doc = PDDocument.load(pdfBytes))
        {
            int pages = doc.getNumberOfPages();
            for (SealPosition pos : positions)
            {
                if (pos == null)
                {
                    throw new IOException("盖章位置不能为空");
                }
                if (pos.getPage() < 1 || pos.getPage() > pages)
                {
                    throw new IOException("盖章页码超出范围：1 ~ " + pages);
                }
            }

            BufferedImage seal = SealImageProcessor.load(sealBytes, sealFilename);
            for (SealPosition pos : positions)
            {
                BufferedImage processed = SealImageProcessor.transform(
                        seal, pos.getWidth(), pos.getHeight(), pos.getRotation(), pos.getOpacity());
                byte[] png = SealImageProcessor.toPng(processed);

                PDPage page = doc.getPage(pos.getPage() - 1);
                PDImageXObject image = PDImageXObject.createFromByteArray(doc, png, "seal");

                // 旋转后画布变大，按实际像素反算成 PDF point，保证视觉中心和前端预览一致
                float drawW = processed.getWidth() * 72f / SEAL_DPI;
                float drawH = processed.getHeight() * 72f / SEAL_DPI;
                float drawX = pos.getX() - drawW / 2f;
                float drawY = pos.getY() - drawH / 2f;

                try (PDPageContentStream cs = new PDPageContentStream(
                        doc, page, PDPageContentStream.AppendMode.APPEND, true, true))
                {
                    cs.drawImage(image, drawX, drawY, drawW, drawH);
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }
}
