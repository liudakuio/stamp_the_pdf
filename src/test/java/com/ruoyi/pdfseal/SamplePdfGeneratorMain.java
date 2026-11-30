package com.ruoyi.pdfseal;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

/**
 * 生成冒烟测试用的两页 PDF 与透明印章 PNG，输出到 target/verify。
 * 同时提供 main 方法便于手工重新生成素材。
 */
public final class SamplePdfGeneratorMain
{
    public static final Path VERIFY_DIR = Paths.get("target", "verify");
    public static final String SAMPLE_PDF = "sample.pdf";
    public static final String SAMPLE_PDF_3P = "sample-3pages.pdf";
    public static final String SAMPLE_SEAL = "sample-seal.png";

    private SamplePdfGeneratorMain()
    {
    }

    public static void main(String[] args) throws IOException
    {
        generate();
        System.out.println("已生成:");
        System.out.println(VERIFY_DIR.resolve(SAMPLE_PDF).toAbsolutePath());
        System.out.println(VERIFY_DIR.resolve(SAMPLE_PDF_3P).toAbsolutePath());
        System.out.println(VERIFY_DIR.resolve(SAMPLE_SEAL).toAbsolutePath());
    }

    public static void generate() throws IOException
    {
        Files.createDirectories(VERIFY_DIR);
        writeSamplePdf(VERIFY_DIR.resolve(SAMPLE_PDF), 2);
        writeSamplePdf(VERIFY_DIR.resolve(SAMPLE_PDF_3P), 3);
        writeSampleSeal(VERIFY_DIR.resolve(SAMPLE_SEAL));
    }

    private static void writeSamplePdf(Path path, int pages) throws IOException
    {
        try (PDDocument doc = new PDDocument())
        {
            PDRectangle a4 = PDRectangle.A4;
            for (int pageNo = 1; pageNo <= pages; pageNo++)
            {
                PDPage page = new PDPage(a4);
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page))
                {
                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA_BOLD, 22);
                    cs.newLineAtOffset(60, a4.getHeight() - 90);
                    cs.showText("Sample PDF - Page " + pageNo);
                    cs.endText();

                    cs.beginText();
                    cs.setFont(PDType1Font.HELVETICA, 12);
                    cs.newLineAtOffset(60, a4.getHeight() - 130);
                    cs.showText("Upload this PDF, then drag the seal to the signature area.");
                    cs.endText();

                    cs.setLineWidth(1f);
                    cs.moveTo(60, 140);
                    cs.lineTo(a4.getWidth() - 60, 140);
                    cs.stroke();
                }
            }
            doc.save(path.toFile());
        }
    }

    private static void writeSampleSeal(Path path) throws IOException
    {
        BufferedImage seal = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = seal.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(196, 0, 0, 255));
        g.setStroke(new BasicStroke(12f));
        g.drawOval(20, 20, 260, 260);
        g.setFont(new Font("SansSerif", Font.BOLD, 46));
        g.drawString("TEST", 92, 160);
        g.drawString("SEAL", 92, 215);
        g.dispose();
        ImageIO.write(seal, "png", path.toFile());
    }
}
