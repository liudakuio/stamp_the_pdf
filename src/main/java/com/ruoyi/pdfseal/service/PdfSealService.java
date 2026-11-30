package com.ruoyi.pdfseal.service;

import java.io.IOException;
import java.util.List;
import com.ruoyi.pdfseal.domain.PdfInfo;
import com.ruoyi.pdfseal.domain.SealPosition;

/**
 * PDF 盖章能力接口。只描述输入 bytes、输出 bytes，不接触 HTTP、Session、数据库。
 * 这样以后想换 PDF 引擎，只替换实现类，Controller 不用动。
 */
public interface PdfSealService
{
    /** 读取页数和每页尺寸，供前端换算坐标。 */
    PdfInfo inspectPdf(byte[] pdfBytes) throws IOException;

    /** 把指定页渲染成 PNG，供前端预览。dpi 越大越清晰但越慢。 */
    byte[] renderPreview(byte[] pdfBytes, int page, int dpi) throws IOException;

    /** 把印章盖到指定页，返回完整的新 PDF。 */
    byte[] stamp(byte[] pdfBytes, byte[] sealBytes, String sealFilename, SealPosition position) throws IOException;

    /** 把印章按多个位置一次盖完，支持跨页和同页多处。 */
    byte[] stamp(byte[] pdfBytes, byte[] sealBytes, String sealFilename, List<SealPosition> positions) throws IOException;
}
