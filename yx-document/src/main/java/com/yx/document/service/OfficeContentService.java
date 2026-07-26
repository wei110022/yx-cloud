package com.yx.document.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.document.config.MinioConfig;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;

/**
 * OnlyOffice 文档二进制内容存取服务（MinIO）
 * <p>
 * docx/xlsx/pptx 均为二进制（ZIP）文件，全程以 byte[] 存取，禁止用 String 中转。
 *
 * @author yx
 */
@Service
public class OfficeContentService
{
    private static final Logger log = LoggerFactory.getLogger(OfficeContentService.class);

    @Autowired
    private MinioClient minioClient;

    @Autowired
    private MinioConfig minioConfig;

    /**
     * OnlyOffice 文档在 MinIO 中的存储 key
     *
     * @param docId 文档ID
     * @param ext   扩展名（docx/xlsx/pptx）
     * @return object key
     */
    public String buildObjectKey(Long docId, String ext)
    {
        return "office-content/" + docId + "." + ext;
    }

    /**
     * 保存二进制文档内容到 MinIO
     *
     * @param objectKey   object key
     * @param bytes       文件字节
     * @param contentType MIME 类型
     */
    public void saveBinary(String objectKey, byte[] bytes, String contentType)
    {
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(bytes))
        {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(objectKey)
                    .stream(inputStream, bytes.length, -1)
                    .contentType(contentType)
                    .build());
            log.info("OnlyOffice 文档已保存到 MinIO: {}, size={}", objectKey, bytes.length);
        }
        catch (Exception e)
        {
            log.error("保存 OnlyOffice 文档到 MinIO 失败, objectKey={}", objectKey, e);
            throw new RuntimeException("保存文档失败", e);
        }
    }

    /**
     * 从 MinIO 读取二进制文档内容
     *
     * @param objectKey object key
     * @return 文件字节，不存在返回 null
     */
    public byte[] getBinary(String objectKey)
    {
        if (objectKey == null || objectKey.isEmpty())
        {
            return null;
        }
        try (InputStream stream = minioClient.getObject(GetObjectArgs.builder()
                .bucket(minioConfig.getBucketName())
                .object(objectKey)
                .build()))
        {
            return stream.readAllBytes();
        }
        catch (Exception e)
        {
            log.warn("从 MinIO 读取 OnlyOffice 文档失败, objectKey={}", objectKey);
            return null;
        }
    }

    /**
     * 判断 MinIO 中对象是否存在
     */
    public boolean exists(String objectKey)
    {
        if (objectKey == null || objectKey.isEmpty())
        {
            return false;
        }
        try
        {
            minioClient.statObject(StatObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(objectKey)
                    .build());
            return true;
        }
        catch (Exception e)
        {
            return false;
        }
    }

    /**
     * 生成空白 Office 文档字节
     *
     * @param docType 文档类型：1=word(docx) 2=cell(xlsx) 3=slide(pptx)
     * @return 空白文档字节
     */
    public byte[] generateBlank(int docType)
    {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            switch (docType)
            {
                case 2:
                    try (XSSFWorkbook wb = new XSSFWorkbook())
                    {
                        wb.createSheet("Sheet1");
                        wb.write(out);
                    }
                    break;
                case 3:
                    try (XMLSlideShow ppt = new XMLSlideShow())
                    {
                        ppt.createSlide();
                        ppt.write(out);
                    }
                    break;
                default:
                    try (XWPFDocument docx = new XWPFDocument())
                    {
                        docx.createParagraph();
                        docx.write(out);
                    }
                    break;
            }
            return out.toByteArray();
        }
        catch (Exception e)
        {
            log.error("生成空白 Office 文档失败, docType={}", docType, e);
            throw new RuntimeException("生成空白文档失败", e);
        }
    }
}
