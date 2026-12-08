package com.ruoyi.pdfseal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.pdfseal.controller.PdfSealController;
import com.ruoyi.pdfseal.service.impl.PdfSealServiceImpl;
import com.ruoyi.pdfseal.support.PdfTokenStore;

/**
 * 覆盖 /pdfseal/stampZip 的 ZIP 响应、原文件名、重名与失败跳过。
 */
class PdfSealControllerZipTest
{
    private static byte[] pdfBytes;
    private static byte[] sealBytes;

    private MockMvc mockMvc;
    private PdfTokenStore tokenStore;

    @BeforeAll
    static void prepare() throws Exception
    {
        SamplePdfGeneratorMain.generate();
        pdfBytes = Files.readAllBytes(SamplePdfGeneratorMain.VERIFY_DIR.resolve(SamplePdfGeneratorMain.SAMPLE_PDF));
        sealBytes = Files.readAllBytes(SamplePdfGeneratorMain.VERIFY_DIR.resolve(SamplePdfGeneratorMain.SAMPLE_SEAL));
    }

    @BeforeEach
    void setUp() throws Exception
    {
        PdfSealController controller = new PdfSealController();
        tokenStore = new PdfTokenStore();
        tokenStore.init();
        ReflectionTestUtils.setField(controller, "sealService", new PdfSealServiceImpl());
        ReflectionTestUtils.setField(controller, "tokenStore", tokenStore);
        ReflectionTestUtils.setField(controller, "objectMapper", new ObjectMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void stampZipKeepsOriginalNamesAndHandlesDuplicates() throws Exception
    {
        String token1 = tokenStore.save(pdfBytes, new PdfSealServiceImpl().inspectPdf(pdfBytes));
        String token2 = tokenStore.save(pdfBytes, new PdfSealServiceImpl().inspectPdf(pdfBytes));
        String positions = "[{\"page\":1,\"x\":100,\"y\":100,\"width\":50,\"height\":50,"
                + "\"rotation\":0,\"opacity\":1}]";

        MockHttpServletResponse response = mockMvc.perform(multipart("/pdfseal/stampZip")
                .file(new MockMultipartFile("sealFile", "seal.png", "image/png", sealBytes))
                .param("tokens", "[\"" + token1 + "\",\"" + token2 + "\"]")
                .param("names", "[\"货物报关单.pdf\",\"货物报关单.pdf\"]")
                .param("positions", "[" + positions + "," + positions + "]"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"))
                .andReturn().getResponse();

        List<String> entries = readEntries(response.getContentAsByteArray());
        assertTrue(entries.contains("货物报关单.pdf"), "ZIP 应保留上传原名");
        assertTrue(entries.contains("货物报关单(2).pdf"), "重名应自动加序号");
        for (String entry : entries)
        {
            assertTrue(entry.endsWith(".pdf"));
        }
    }

    @Test
    void stampZipSkipsInvalidTokenAndAddsFailureList() throws Exception
    {
        String token = tokenStore.save(pdfBytes, new PdfSealServiceImpl().inspectPdf(pdfBytes));
        String positions = "[{\"page\":1,\"x\":100,\"y\":100,\"width\":50,\"height\":50,"
                + "\"rotation\":0,\"opacity\":1}]";

        MockHttpServletResponse response = mockMvc.perform(multipart("/pdfseal/stampZip")
                .file(new MockMultipartFile("sealFile", "seal.png", "image/png", sealBytes))
                .param("tokens", "[\"missing-token\",\"" + token + "\"]")
                .param("names", "[\"失效.pdf\",\"正常.pdf\"]")
                .param("positions", "[" + positions + "," + positions + "]"))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        List<String> entries = readEntries(response.getContentAsByteArray());
        assertTrue(entries.contains("正常.pdf"));
        assertTrue(entries.contains("失败清单.txt"));
    }

    private List<String> readEntries(byte[] bytes) throws Exception
    {
        List<String> names = new ArrayList<String>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8))
        {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null)
            {
                names.add(entry.getName());
            }
        }
        return names;
    }
}
