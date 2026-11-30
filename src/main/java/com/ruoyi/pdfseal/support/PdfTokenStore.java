package com.ruoyi.pdfseal.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import com.ruoyi.pdfseal.domain.PdfInfo;

/**
 * 上传 PDF 的临时暂存区。只用本地文件系统 + 内存索引，不依赖 Redis、数据库或若依上传工具。
 * token 默认 2 小时过期，过期文件会在下次上传时顺带清理。
 */
@Component
public class PdfTokenStore
{
    private static final long TTL_MS = 2L * 60 * 60 * 1000;

    private final Path dir = Paths.get(System.getProperty("java.io.tmpdir"), "ruoyi-pdfseal");

    private final ConcurrentHashMap<String, Entry> store = new ConcurrentHashMap<String, Entry>();

    @PostConstruct
    public void init() throws IOException
    {
        Files.createDirectories(dir);
    }

    /** 保存原始 PDF，返回 token；元信息里的 token 也会一并填好。 */
    public String save(byte[] pdfBytes, PdfInfo info) throws IOException
    {
        cleanupExpired();
        String token = UUID.randomUUID().toString().replace("-", "");
        Path path = dir.resolve(token + ".pdf");
        Files.write(path, pdfBytes);
        info.setToken(token);
        store.put(token, new Entry(path, info, System.currentTimeMillis()));
        return token;
    }

    /** 取暂存项；不存在或过期都当作需要重新上传处理。 */
    public Entry get(String token)
    {
        if (token == null || token.length() == 0)
        {
            throw new IllegalArgumentException("缺少 PDF token，请先上传 PDF");
        }
        Entry entry = store.get(token);
        if (entry == null)
        {
            throw new IllegalArgumentException("PDF 不存在或已过期，请重新上传");
        }
        if (System.currentTimeMillis() - entry.created > TTL_MS)
        {
            remove(token);
            throw new IllegalArgumentException("PDF 已过期，请重新上传");
        }
        return entry;
    }

    public void remove(String token)
    {
        Entry entry = store.remove(token);
        if (entry != null)
        {
            try
            {
                Files.deleteIfExists(entry.path);
            }
            catch (IOException ignored)
            {
                // 临时文件删不掉不影响主流程，下次重启系统会自动清理
            }
        }
    }

    private void cleanupExpired()
    {
        Iterator<Map.Entry<String, Entry>> it = store.entrySet().iterator();
        while (it.hasNext())
        {
            Map.Entry<String, Entry> e = it.next();
            if (System.currentTimeMillis() - e.getValue().created > TTL_MS)
            {
                remove(e.getKey());
            }
        }
    }

    /** 暂存项：文件路径 + 元信息 + 创建时间。 */
    public static class Entry
    {
        private final Path path;
        private final PdfInfo info;
        private final long created;

        Entry(Path path, PdfInfo info, long created)
        {
            this.path = path;
            this.info = info;
            this.created = created;
        }

        public Path getPath()
        {
            return path;
        }

        public PdfInfo getInfo()
        {
            return info;
        }
    }
}
