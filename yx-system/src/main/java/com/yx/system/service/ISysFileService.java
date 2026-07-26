package com.yx.system.service;

import java.io.InputStream;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件上传接口
 * 
 * @author yx
 */
public interface ISysFileService
{
    /**
     * 文件上传接口
     * 
     * @param file 上传的文件
     * @return 访问地址
     * @throws Exception
     */
    public String uploadFile(MultipartFile file) throws Exception;

    /**
     * 文件删除接口
     * 
     * @param fileUrl 文件访问URL
     * @throws Exception
     */
    public void deleteFile(String fileUrl) throws Exception;

    /**
     * 文件下载接口
     *
     * @param fileUrl 文件访问URL
     * @return 文件输入流
     * @throws Exception
     */
    public InputStream downloadFile(String fileUrl) throws Exception;
}
