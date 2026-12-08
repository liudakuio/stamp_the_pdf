package com.ruoyi.pdfseal;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import com.ruoyi.pdfseal.domain.PdfInfo;
import com.ruoyi.pdfseal.domain.SealPosition;
import com.ruoyi.pdfseal.service.impl.PdfSealServiceImpl;
import com.ruoyi.pdfseal.util.SealImageProcessor;

/**
 * 覆盖 PDF 检查、PNG 预览、盖章导出、越界页码与非法印章格式。
 */
class PdfSealServiceImplTest
{
    private static final Path VERIFY_DIR = SamplePdfGeneratorMain.VERIFY_DIR;

    private static byte[] pdfBytes;
    private static byte[] pdf3Bytes;
    private static byte[] sealBytes;

    private final PdfSealServiceImpl service = new PdfSealServiceImpl();

    @BeforeAll
    static void prepare() throws IOException
    {
        SamplePdfGeneratorMain.generate();
        pdfBytes = Files.readAllBytes(VERIFY_DIR.resolve(SamplePdfGeneratorMain.SAMPLE_PDF));
        pdf3Bytes = Files.readAllBytes(VERIFY_DIR.resolve(SamplePdfGeneratorMain.SAMPLE_PDF_3P));
        sealBytes = Files.readAllBytes(VERIFY_DIR.resolve(SamplePdfGeneratorMain.SAMPLE_SEAL));
    }

    @Test
    void inspectPdfReadsPageCountAndSize() throws IOException
    {
        PdfInfo info = service.inspectPdf(pdfBytes);

        assertEquals(2, info.getPages());
        assertEquals(2, info.getWidths().length);
        assertEquals(2, info.getHeights().length);
        assertEquals(2, info.getRotations().length);
        assertEquals(0, info.getRotations()[0]);
        assertTrue(info.getWidths()[0] > 500f);
        assertTrue(info.getHeights()[0] > 700f);
    }

    @Test
    void renderPreviewReturnsPngBytes() throws IOException
    {
        byte[] png = service.renderPreview(pdfBytes, 1, 72);

        assertArrayEquals(new byte[] { (byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10 }, Arrays.copyOf(png, 8));
        assertTrue(png.length > 1000);
    }

    @Test
    void stampProducesValidPdfWithSamePageCount() throws IOException
    {
        SealPosition pos = new SealPosition();
        pos.setPage(1);
        pos.setX(300f);
        pos.setY(400f);
        pos.setWidth(80f);
        pos.setHeight(80f);
        pos.setRotation(-8f);
        pos.setOpacity(0.9f);

        byte[] stamped = service.stamp(pdfBytes, sealBytes, SamplePdfGeneratorMain.SAMPLE_SEAL, pos);

        try (PDDocument doc = PDDocument.load(stamped))
        {
            assertEquals(2, doc.getNumberOfPages());
            assertTrue(doc.getPage(0).getResources().getXObjectNames().iterator().hasNext(),
                    "盖章后的首页应包含印章图片 XObject");
        }
        Files.write(VERIFY_DIR.resolve("stamped.pdf"), stamped);
    }

    @Test
    void stampRejectsOutOfRangePage()
    {
        SealPosition pos = new SealPosition();
        pos.setPage(9);
        pos.setX(100f);
        pos.setY(100f);
        pos.setWidth(50f);
        pos.setHeight(50f);

        assertThrows(IOException.class,
                () -> service.stamp(pdfBytes, sealBytes, SamplePdfGeneratorMain.SAMPLE_SEAL, pos));
    }

    @Test
    void sealProcessorRejectsUnknownFormat()
    {
        byte[] broken = "not an image".getBytes(StandardCharsets.UTF_8);

        assertThrows(IOException.class, () -> SealImageProcessor.load(broken, "bad.txt"));
    }

    @Test
    void batchStampCoversMultiplePagesAndMultiplePositions() throws IOException
    {
        List<SealPosition> positions = Arrays.asList(
                position(1, 180f, 700f),
                position(1, 420f, 700f),
                position(2, 300f, 400f));

        byte[] stamped = service.stamp(pdf3Bytes, sealBytes, SamplePdfGeneratorMain.SAMPLE_SEAL, positions);

        try (PDDocument doc = PDDocument.load(stamped))
        {
            assertEquals(3, doc.getNumberOfPages());
            assertEquals(2, countXObjects(doc.getPage(0)), "第 1 页应有两处盖章");
            assertEquals(1, countXObjects(doc.getPage(1)), "第 2 页应有一处盖章");
            assertEquals(0, countXObjects(doc.getPage(2)), "第 3 页不应有盖章");
        }
        Files.write(VERIFY_DIR.resolve("stamped-batch.pdf"), stamped);
    }

    @Test
    void batchStampRejectsOutOfRangePage()
    {
        List<SealPosition> positions = Collections.singletonList(position(4, 100f, 100f));

        assertThrows(IOException.class,
                () -> service.stamp(pdf3Bytes, sealBytes, SamplePdfGeneratorMain.SAMPLE_SEAL, positions));
    }

    @Test
    void batchStampRejectsEmptyPositions()
    {
        assertThrows(IOException.class,
                () -> service.stamp(pdf3Bytes, sealBytes, SamplePdfGeneratorMain.SAMPLE_SEAL,
                        Collections.<SealPosition>emptyList()));
    }

    private static SealPosition position(int page, float x, float y)
    {
        SealPosition pos = new SealPosition();
        pos.setPage(page);
        pos.setX(x);
        pos.setY(y);
        pos.setWidth(80f);
        pos.setHeight(80f);
        pos.setRotation(-8f);
        pos.setOpacity(0.9f);
        return pos;
    }

    private static int countXObjects(PDPage page)
    {
        int count = 0;
        for (Object ignored : page.getResources().getXObjectNames())
        {
            count++;
        }
        return count;
    }
}
