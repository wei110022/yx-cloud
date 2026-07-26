package com.yx.document.controller;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.yx.common.core.web.controller.BaseController;
import com.yx.common.core.web.domain.AjaxResult;
import com.yx.common.core.web.page.TableDataInfo;
import com.yx.common.security.utils.SecurityUtils;
import com.yx.document.domain.DocDocument;
import com.yx.document.service.IDocDocumentService;
import com.yx.document.service.DocContentService;
import com.yx.document.service.OfficeContentService;

/**
 * 云文档Controller
 *
 * @author yx
 */
@RestController
@RequestMapping("/document")
public class DocumentController extends BaseController
{
    @Autowired
    private IDocDocumentService documentService;

    @Autowired
    private DocContentService docContentService;

    @Autowired
    private OfficeContentService officeContentService;

    /**
     * OnlyOffice 回调基础地址（OnlyOffice Document Server 能访问到的网关地址）
     * 例如 docker 部署时配置为 http://host.docker.internal:8080 或宿主机IP:8080
     */
    @Value("${onlyoffice.callback-base-url:}")
    private String onlyofficeCallbackBaseUrl;

    /**
     * 查询文档列表（分页）
     */
    @GetMapping("/list")
    public TableDataInfo list(DocDocument document)
    {
        startPage();
        List<DocDocument> list = documentService.selectDocumentList(document);
        return getDataTable(list);
    }

    /**
     * 获取文档详情
     */
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(documentService.selectDocumentById(id));
    }

    /**
     * 查询用户最近文档
     */
    @GetMapping("/recent")
    public AjaxResult recent(@RequestParam(defaultValue = "20") Integer limit)
    {
        Long userId = SecurityUtils.getUserId();
        return success(documentService.selectRecentByUserId(userId, limit));
    }

    /**
     * 查询用户收藏文档
     */
    @GetMapping("/starred")
    public AjaxResult starred()
    {
        Long userId = SecurityUtils.getUserId();
        return success(documentService.selectStarredByUserId(userId));
    }

    /**
     * 查询回收站（已删除文档）
     */
    @GetMapping("/trash")
    public AjaxResult trash()
    {
        Long userId = SecurityUtils.getUserId();
        return success(documentService.selectDeletedByUserId(userId));
    }

    /**
     * 查询分享给我的文档
     */
    @GetMapping("/shared")
    public AjaxResult shared()
    {
        Long userId = SecurityUtils.getUserId();
        return success(documentService.selectSharedToUser(userId));
    }

    /**
     * 新增文档
     */
    @PostMapping
    public AjaxResult add(@RequestBody DocDocument document)
    {
        Long userId = SecurityUtils.getUserId();
        String userName = SecurityUtils.getUsername();
        document.setCreatorId(userId);
        document.setCreatorName(userName);
        document.setUpdaterId(userId);
        document.setUpdaterName(userName);
        if (document.getFolderId() == null)
        {
            document.setFolderId(0L);
        }
        if (document.getFileSize() == null)
        {
            document.setFileSize(0L);
        }
        return toAjax(documentService.insertDocument(document));
    }

    /**
     * 修改文档
     */
    @PutMapping
    public AjaxResult edit(@RequestBody DocDocument document)
    {
        Long userId = SecurityUtils.getUserId();
        document.setUpdaterId(userId);
        document.setUpdaterName(SecurityUtils.getUsername());
        return toAjax(documentService.updateDocument(document));
    }

    /**
     * 删除文档
     */
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(documentService.deleteDocumentByIds(ids));
    }

    /**
     * 切换收藏
     */
    @PutMapping("/star/{id}")
    public AjaxResult toggleStar(@PathVariable Long id)
    {
        Long userId = SecurityUtils.getUserId();
        return toAjax(documentService.toggleStar(id, userId));
    }

    /**
     * 保存文档内容（JSON存MinIO）
     */
    @PutMapping("/content/{id}")
    public AjaxResult saveContent(@PathVariable Long id, @RequestBody String contentJson)
    {
        DocDocument doc = documentService.selectDocumentById(id);
        if (doc == null)
        {
            return error("文档不存在");
        }
        String contentKey = docContentService.saveContent(id, contentJson);
        // 更新 content_key
        DocDocument update = new DocDocument();
        update.setId(id);
        update.setContentKey(contentKey);
        update.setUpdaterId(SecurityUtils.getUserId());
        update.setUpdaterName(SecurityUtils.getUsername());
        documentService.updateDocument(update);
        return success("保存成功");
    }

    /**
     * 获取文档内容（从MinIO读取）
     */
    @GetMapping("/content/{id}")
    public AjaxResult getContent(@PathVariable Long id)
    {
        DocDocument doc = documentService.selectDocumentById(id);
        if (doc == null)
        {
            return error("文档不存在");
        }
        String content = docContentService.getContent(doc.getContentKey());
        return success(content);
    }

    /**
     * 批量下载文档（打包为ZIP）
     *
     * @param ids 逗号分隔的文档ID
     */
    @GetMapping("/download/{ids}")
    public void batchDownload(@PathVariable String ids, HttpServletResponse response) throws IOException
    {
        String[] idArr = ids.split(",");
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", "attachment; filename=documents.zip");

        try (ZipOutputStream zos = new ZipOutputStream(response.getOutputStream()))
        {
            for (String idStr : idArr)
            {
                Long id = Long.parseLong(idStr.trim());
                DocDocument doc = documentService.selectDocumentById(id);
                if (doc == null)
                {
                    continue;
                }
                String content = docContentService.getContent(doc.getContentKey());
                if (content == null)
                {
                    content = "{}";
                }
                // 文件名：标题.json
                String fileName = (doc.getTitle() != null ? doc.getTitle() : "untitled") + ".json";
                ZipEntry entry = new ZipEntry(fileName);
                zos.putNextEntry(entry);
                zos.write(content.getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
            zos.finish();
        }
    }

    /** OnlyOffice JWT 秘钥 */
    private static final String ONLYOFFICE_SECRET = "iujlgDlrFc2VOH9P5WbcFls5u3RBXv";

    /**
     * 获取 OnlyOffice 编辑器配置（含 JWT token 签名）
     */
    @GetMapping("/onlyoffice-config/{id}")
    public AjaxResult getOnlyOfficeConfig(@PathVariable Long id, HttpServletRequest request)
    {
        DocDocument doc = documentService.selectDocumentById(id);
        if (doc == null)
        {
            return error("文档不存在");
        }

        String title = doc.getTitle() != null ? doc.getTitle() : "未命名文档";
        int docTypeNum = doc.getDocType() != null ? doc.getDocType() : 1;

        String fileType;
        String documentType;
        switch (docTypeNum)
        {
            case 2:
                fileType = "xlsx";
                documentType = "cell";
                break;
            case 3:
                fileType = "pptx";
                documentType = "slide";
                break;
            default:
                fileType = "docx";
                documentType = "word";
                break;
        }

        // OnlyOffice Server 回调地址：优先用配置的 base（docker 场景必须配置宿主机可达地址），
        // 未配置则回退到当前请求地址。路径为两层 /document/document/**（经网关 StripPrefix=1 后到达 controller）
        String serverUrl;
        if (onlyofficeCallbackBaseUrl != null && !onlyofficeCallbackBaseUrl.isEmpty())
        {
            serverUrl = onlyofficeCallbackBaseUrl;
        }
        else
        {
            serverUrl = request.getScheme() + "://" + request.getServerName() + ":" + request.getServerPort();
        }
        String fileUrl = serverUrl + "/document/document/file/" + id;
        String callbackUrl = serverUrl + "/document/document/callback/" + id;

        String userName = SecurityUtils.getUsername();
        Long userId = SecurityUtils.getUserId();

        // 构建 config
        Map<String, Object> documentObj = new LinkedHashMap<>();
        documentObj.put("fileType", fileType);
        documentObj.put("key", "doc-" + id + "-" + (doc.getUpdateTime() != null ? doc.getUpdateTime().getTime() : System.currentTimeMillis()));
        documentObj.put("title", title + "." + fileType);
        documentObj.put("url", fileUrl);

        Map<String, Object> permissions = new LinkedHashMap<>();
        permissions.put("edit", true);
        permissions.put("download", true);
        documentObj.put("permissions", permissions);

        Map<String, Object> userObj = new LinkedHashMap<>();
        userObj.put("id", String.valueOf(userId));
        userObj.put("name", userName);

        Map<String, Object> customization = new LinkedHashMap<>();
        customization.put("autosave", true);
        customization.put("forcesave", true);
        customization.put("chat", false);
        customization.put("compactHeader", true);

        Map<String, Object> editorConfig = new LinkedHashMap<>();
        editorConfig.put("callbackUrl", callbackUrl);
        editorConfig.put("lang", "zh-CN");
        editorConfig.put("mode", "edit");
        editorConfig.put("user", userObj);
        editorConfig.put("customization", customization);

        Map<String, Object> config = new LinkedHashMap<>();
        config.put("document", documentObj);
        config.put("documentType", documentType);
        config.put("editorConfig", editorConfig);
        config.put("height", "100%");
        config.put("width", "100%");

        // JWT 签名
        String token = Jwts.builder()
                .setClaims(config)
                .signWith(SignatureAlgorithm.HS256, ONLYOFFICE_SECRET.getBytes(StandardCharsets.UTF_8))
                .compact();
        config.put("token", token);

        return success(config);
    }

    /**
     * OnlyOffice 获取文档文件接口
     * OnlyOffice Document Server 通过此 URL 下载文档（二进制原样返回）
     */
    @GetMapping("/file/{id}")
    public void getFile(@PathVariable Long id, HttpServletResponse response) throws IOException
    {
        DocDocument doc = documentService.selectDocumentById(id);
        if (doc == null)
        {
            response.sendError(404, "文档不存在");
            return;
        }
        int docType = doc.getDocType() != null ? doc.getDocType() : 1;
        String ext = officeExt(docType);
        String contentType = officeContentType(docType);
        String objectKey = officeContentService.buildObjectKey(id, ext);

        // 从 MinIO 读取二进制；不存在则生成空白文档并存入（新建文档首次打开）
        byte[] bytes = officeContentService.getBinary(objectKey);
        if (bytes == null)
        {
            bytes = officeContentService.generateBlank(docType);
            officeContentService.saveBinary(objectKey, bytes, contentType);
            DocDocument update = new DocDocument();
            update.setId(id);
            update.setContentKey(objectKey);
            documentService.updateDocument(update);
        }

        response.setContentType(contentType);
        String encodedName = java.net.URLEncoder.encode(doc.getTitle() + "." + ext, StandardCharsets.UTF_8).replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedName);
        response.setContentLength(bytes.length);
        response.getOutputStream().write(bytes);
        response.getOutputStream().flush();
    }

    /**
     * OnlyOffice 回调接口
     * 文档保存时 OnlyOffice Document Server 会调用此接口（下载二进制原样存 MinIO）
     */
    @PostMapping("/callback/{id}")
    public Map<String, Integer> onlyOfficeCallback(@PathVariable Long id, @RequestBody Map<String, Object> body)
    {
        // status: 2=文档已编辑并关闭，6=强制保存
        Integer status = (Integer) body.get("status");
        if (status != null && (status == 2 || status == 6))
        {
            String downloadUrl = (String) body.get("url");
            if (downloadUrl != null && !downloadUrl.isEmpty())
            {
                try
                {
                    DocDocument doc = documentService.selectDocumentById(id);
                    int docType = (doc != null && doc.getDocType() != null) ? doc.getDocType() : 1;
                    String ext = officeExt(docType);
                    String contentType = officeContentType(docType);

                    // 二进制下载 OnlyOffice 编辑后的文件
                    byte[] bytes;
                    java.net.URL url = new java.net.URL(downloadUrl);
                    try (java.io.InputStream is = url.openStream())
                    {
                        bytes = is.readAllBytes();
                    }

                    String objectKey = officeContentService.buildObjectKey(id, ext);
                    officeContentService.saveBinary(objectKey, bytes, contentType);

                    DocDocument update = new DocDocument();
                    update.setId(id);
                    update.setContentKey(objectKey);
                    update.setFileSize((long) bytes.length);
                    documentService.updateDocument(update);
                }
                catch (Exception e)
                {
                    logger.error("OnlyOffice 回调保存文档失败, docId={}", id, e);
                }
            }
        }
        // OnlyOffice 要求返回 {"error": 0} 表示成功
        return Map.of("error", 0);
    }

    /** 文档类型对应扩展名 */
    private String officeExt(int docType)
    {
        switch (docType)
        {
            case 2:
                return "xlsx";
            case 3:
                return "pptx";
            default:
                return "docx";
        }
    }

    /** 文档类型对应 MIME 类型 */
    private String officeContentType(int docType)
    {
        switch (docType)
        {
            case 2:
                return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case 3:
                return "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            default:
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }
    }
}
