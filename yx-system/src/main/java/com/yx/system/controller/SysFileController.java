package com.yx.system.controller;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.yx.common.core.domain.R;
import com.yx.common.core.utils.StringUtils;
import com.yx.common.core.utils.file.FileUtils;
import com.yx.system.service.ISysFileService;
import com.yx.common.api.domain.SysFile;

/**
 * 文件请求处理
 * 
 * @author yx
 */
@RestController
public class SysFileController
{
    private static final Logger log = LoggerFactory.getLogger(SysFileController.class);

    @Autowired
    private ISysFileService sysFileService;

    /**
     * 文件上传请求
     */
    @PostMapping("upload")
    public R<SysFile> upload(MultipartFile file)
    {
        try
        {
            // 上传并返回访问地址
            String url = sysFileService.uploadFile(file);
            SysFile sysFile = new SysFile();
            sysFile.setName(FileUtils.getName(url));
            sysFile.setUrl(url);
            return R.ok(sysFile);
        }
        catch (Exception e)
        {
            log.error("上传文件失败", e);
            return R.fail(e.getMessage());
        }
    }

    /**
     * 文件下载请求（后端中转，不暴露 MinIO 地址）
     *
     * @param fileUrl  文件存储URL
     * @param fileName 下载时的文件名（可选，不传则从URL中提取）
     */
    @GetMapping("download")
    public void download(@RequestParam String fileUrl,
                         @RequestParam(required = false) String fileName,
                         HttpServletResponse response)
    {
        InputStream inputStream = null;
        try
        {
            inputStream = sysFileService.downloadFile(fileUrl);

            // 获取文件名
            if (StringUtils.isEmpty(fileName))
            {
                fileName = FileUtils.getName(fileUrl);
            }

            // 设置响应头
            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=" + encodedFileName + "; filename*=UTF-8''" + encodedFileName);

            // 流式输出
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1)
            {
                response.getOutputStream().write(buffer, 0, bytesRead);
            }
            response.getOutputStream().flush();
        }
        catch (Exception e)
        {
            log.error("下载文件失败, fileUrl={}", fileUrl, e);
            response.setStatus(500);
        }
        finally
        {
            if (inputStream != null)
            {
                try { inputStream.close(); } catch (Exception ignored) {}
            }
        }
    }

    /**
     * 文件删除请求
     */
    @DeleteMapping("delete")
    public R<Boolean> delete(String fileUrl)
    {
        try
        {
            if (!FileUtils.validateFilePath(fileUrl))
            {
                throw new Exception(StringUtils.format("资源文件({})非法，不允许删除。 ", fileUrl));
            }
            sysFileService.deleteFile(fileUrl);
            return R.ok();
        }
        catch (Exception e)
        {
            log.error("删除文件失败", e);
            return R.fail(e.getMessage());
        }
    }
}
