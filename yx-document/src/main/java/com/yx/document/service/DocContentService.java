package com.yx.document.service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.document.config.MinioConfig;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;

/**
 * 文档内容存取服务（MinIO）
 *
 * @author yx
 */
@Service
public class DocContentService
{
    private static final Logger log = LoggerFactory.getLogger(DocContentService.class);

    @Autowired
    private MinioClient minioClient;

    @Autowired
    private MinioConfig minioConfig;

    /**
     * 保存文档内容 JSON 到 MinIO
     *
     * @param docId 文档ID
     * @param contentJson Univer 文档 snapshot JSON
     * @return MinIO 中的 object key
     */
    public String saveContent(Long docId, String contentJson)
    {
        String objectKey = "doc-content/" + docId + ".json";
        try
        {
            byte[] bytes = contentJson.getBytes(StandardCharsets.UTF_8);
            ByteArrayInputStream inputStream = new ByteArrayInputStream(bytes);
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(objectKey)
                    .stream(inputStream, bytes.length, -1)
                    .contentType("application/json")
                    .build());
            log.info("文档内容已保存到 MinIO: {}", objectKey);
            return objectKey;
        }
        catch (Exception e)
        {
            log.error("保存文档内容到 MinIO 失败, docId={}", docId, e);
            throw new RuntimeException("保存文档内容失败", e);
        }
    }

    /**
     * 从 MinIO 读取文档内容 JSON
     *
     * @param contentKey MinIO 中的 object key
     * @return 文档内容 JSON 字符串，不存在返回 null
     */
    public String getContent(String contentKey)
    {
        if (contentKey == null || contentKey.isEmpty())
        {
            return null;
        }
        try
        {
            InputStream stream = minioClient.getObject(GetObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(contentKey)
                    .build());
            String content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            stream.close();
            return content;
        }
        catch (Exception e)
        {
            log.warn("从 MinIO 读取文档内容失败, key={}", contentKey, e);
            return null;
        }
    }
}
