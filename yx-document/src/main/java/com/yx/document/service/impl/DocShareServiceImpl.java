package com.yx.document.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.document.domain.DocShare;
import com.yx.document.mapper.DocShareMapper;
import com.yx.document.service.IDocShareService;

/**
 * 文档分享Service业务层处理
 *
 * @author yx
 */
@Service
public class DocShareServiceImpl implements IDocShareService
{
    @Autowired
    private DocShareMapper shareMapper;

    @Override
    public DocShare selectShareById(Long id)
    {
        return shareMapper.selectShareById(id);
    }

    @Override
    public List<DocShare> selectShareByDocumentId(Long documentId)
    {
        return shareMapper.selectShareByDocumentId(documentId);
    }

    @Override
    public List<DocShare> selectShareByUserId(Long userId)
    {
        return shareMapper.selectShareByUserId(userId);
    }

    @Override
    public int insertShare(DocShare share)
    {
        return shareMapper.insertShare(share);
    }

    @Override
    public int updateShare(DocShare share)
    {
        return shareMapper.updateShare(share);
    }

    @Override
    public int deleteShareById(Long id)
    {
        return shareMapper.deleteShareById(id);
    }

    @Override
    public int deleteShareByDocAndUser(Long documentId, Long userId)
    {
        return shareMapper.deleteShareByDocAndUser(documentId, userId);
    }
}
