package com.ruoyi.pdfseal.controller;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.pdfseal.domain.PdfInfo;
import com.ruoyi.pdfseal.domain.SealPosition;
import com.ruoyi.pdfseal.service.PdfSealService;
import com.ruoyi.pdfseal.support.PdfTokenStore;
import com.ruoyi.pdfseal.util.SealImageProcessor;

/**
 * PDF 盖章的 HTTP 入口。只做三件事：收文件、转参数、回结果。
 * 业务逻辑全在 PdfSealService 里，这里不写任何 PDF 处理代码。
 */
@Controller
@RequestMapping("/pdfseal")
public class PdfSealController {
    private static final Logger log = LoggerFactory.getLogger(PdfSealController.class);

    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private static final String[] PDF_TYPES = {".pdf"};
    private static final String[] SEAL_TYPES = {".png", ".jpg", ".jpeg", ".pdf"};
    private static final int MAX_STAMP_POSITIONS = 100;

    @Autowired
    private PdfSealService sealService;

    @Autowired
    private PdfTokenStore tokenStore;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 菜单页面
     */
    @GetMapping("/seal")
    public String sealPage() {
        return "pdfseal/seal";
    }

    /**
     * 上传待盖章的 PDF，返回 token 和每页尺寸
     */
    @PostMapping("/uploadPdf")
    @ResponseBody
    public AjaxResult uploadPdf(@RequestParam("file") MultipartFile file) {
        try {
            checkFile(file, PDF_TYPES, "PDF（.pdf）");
            byte[] bytes = file.getBytes();
            PdfInfo info = sealService.inspectPdf(bytes);
            tokenStore.save(bytes, info);
            return AjaxResult.success(info);
        } catch (Exception e) {
            log.warn("PDF 上传失败: {}", e.getMessage());
            return AjaxResult.error(e.getMessage());
        }
    }

    /**
     * 上传印章，返回可直接显示的透明 PNG dataURL（同时验证印章能否被解析）
     */
    @PostMapping("/uploadSeal")
    @ResponseBody
    public AjaxResult uploadSeal(@RequestParam("file") MultipartFile file) {
        try {
            checkFile(file, SEAL_TYPES, "PNG / JPG / PDF");
            BufferedImage image = SealImageProcessor.load(file.getBytes(), file.getOriginalFilename());
            float ratio = (float) image.getWidth() / image.getHeight();
            float wPt = 360f * 72f / 300f;
            BufferedImage preview = SealImageProcessor.transform(image, wPt, wPt / ratio, 0f, 1f);
            String dataUrl = "data:image/png;base64," + Base64.getEncoder().encodeToString(SealImageProcessor.toPng(preview));
            return AjaxResult.success(dataUrl);
        } catch (Exception e) {
            log.warn("印章上传失败: {}", e.getMessage());
            return AjaxResult.error(e.getMessage());
        }
    }

    /**
     * 预览 PDF 某一页，返回 PNG 图片流
     */
    @GetMapping("/preview")
    public void preview(@RequestParam String token, @RequestParam int page,
                        @RequestParam(defaultValue = "130") int dpi, HttpServletResponse response) throws IOException {
        byte[] png = sealService.renderPreview(Files.readAllBytes(tokenStore.get(token).getPath()), page, dpi);
        response.setContentType("image/png");
        response.setHeader("Cache-Control", "no-store");
        response.getOutputStream().write(png);
    }

    /**
     * 盖章导出（单页，保留旧调用兼容）
     */
    @PostMapping("/stamp")
    public void stamp(@RequestParam String token,
                      @RequestParam("sealFile") MultipartFile sealFile,
                      @RequestParam int page,
                      @RequestParam float x,
                      @RequestParam float y,
                      @RequestParam float width,
                      @RequestParam float height,
                      @RequestParam(defaultValue = "0") float rotation,
                      @RequestParam(defaultValue = "1") float opacity,
                      HttpServletResponse response) throws IOException {
        checkFile(sealFile, SEAL_TYPES, "PNG / JPG / PDF");
        SealPosition pos = new SealPosition();
        pos.setPage(page);
        pos.setX(x);
        pos.setY(y);
        pos.setWidth(width);
        pos.setHeight(height);
        pos.setRotation(rotation);
        pos.setOpacity(opacity);

        byte[] pdf = sealService.stamp(
                Files.readAllBytes(tokenStore.get(token).getPath()),
                sealFile.getBytes(), sealFile.getOriginalFilename(), pos);
        writePdfResponse(response, pdf);
    }

    /**
     * 批量盖章导出，一次完成跨页与同页多处的盖章
     */
    @PostMapping("/stampBatch")
    public void stampBatch(@RequestParam String token,
                           @RequestParam("sealFile") MultipartFile sealFile,
                           @RequestParam("positions") String positionsJson,
                           HttpServletResponse response) throws IOException {
        checkFile(sealFile, SEAL_TYPES, "PNG / JPG / PDF");
        List<SealPosition> positions = parsePositions(positionsJson);
        byte[] pdf = sealService.stamp(
                Files.readAllBytes(tokenStore.get(token).getPath()),
                sealFile.getBytes(), sealFile.getOriginalFilename(), positions);
        writePdfResponse(response, pdf);
    }

    private List<SealPosition> parsePositions(String json) throws IOException {
        if (json == null || json.trim().isEmpty()) {
            throw new IOException("请先添加盖章位置");
        }
        List<SealPosition> positions;
        try {
            positions = objectMapper.readValue(json, new TypeReference<List<SealPosition>>() {
            });
        } catch (Exception e) {
            log.warn("盖章位置解析失败: {}", e.getMessage());
            throw new IOException("盖章位置格式不正确");
        }
        if (positions == null || positions.isEmpty()) {
            throw new IOException("请先添加盖章位置");
        }
        if (positions.size() > MAX_STAMP_POSITIONS) {
            throw new IOException("单次最多支持 " + MAX_STAMP_POSITIONS + " 处盖章");
        }
        return positions;
    }

    private void writePdfResponse(HttpServletResponse response, byte[] pdf) throws IOException {
        String name = URLEncoder.encode("盖章文件.pdf", "UTF-8");
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + name + "\"");
        response.setContentLength(pdf.length);
        response.getOutputStream().write(pdf);
    }

    private void checkFile(MultipartFile file, String[] allowedTypes, String typeHint) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IOException("文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IOException("文件不能超过 20MB");
        }
        String name = file.getOriginalFilename();
        if (name != null) {
            String lower = name.toLowerCase(Locale.ROOT);
            boolean allowed = false;
            for (String type : allowedTypes) {
                if (lower.endsWith(type)) {
                    allowed = true;
                    break;
                }
            }
            if (!allowed) {
                throw new IOException("仅支持 " + typeHint + " 格式");
            }
        }
    }
}
