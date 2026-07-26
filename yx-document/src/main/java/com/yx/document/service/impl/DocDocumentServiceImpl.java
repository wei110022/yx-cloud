package com.yx.document.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.common.core.utils.DateUtils;
import com.yx.document.domain.DocDocument;
import com.yx.document.mapper.DocDocumentMapper;
import com.yx.document.service.IDocDocumentService;

/**
 * 云文档Service实现
 *
 * @author yx
 */
@Service
public class DocDocumentServiceImpl implements IDocDocumentService
{
    @Autowired
    private DocDocumentMapper documentMapper;

    @Override
    public DocDocument selectDocumentById(Long id)
    {
        return documentMapper.selectDocumentById(id);
    }

    @Override
    public List<DocDocument> selectDocumentList(DocDocument document)
    {
        return documentMapper.selectDocumentList(document);
    }

    @Override
    public List<DocDocument> selectRecentByUserId(Long userId, Integer limit)
    {
        return documentMapper.selectRecentByUserId(userId, limit);
    }

    @Override
    public List<DocDocument> selectStarredByUserId(Long userId)
    {
        return documentMapper.selectStarredByUserId(userId);
    }

    @Override
    public int insertDocument(DocDocument document)
    {
        document.setCreateTime(DateUtils.getNowDate());
        document.setUpdateTime(DateUtils.getNowDate());
        return documentMapper.insertDocument(document);
    }

    @Override
    public int updateDocument(DocDocument document)
    {
        document.setUpdateTime(DateUtils.getNowDate());
        return documentMapper.updateDocument(document);
    }

    @Override
    public int deleteDocumentById(Long id)
    {
        return documentMapper.deleteDocumentById(id);
    }

    @Override
    public int deleteDocumentByIds(Long[] ids)
    {
        return documentMapper.deleteDocumentByIds(ids);
    }

    @Override
    public int toggleStar(Long id, Long userId)
    {
        DocDocument doc = documentMapper.selectDocumentById(id);
        if (doc == null)
        {
            return 0;
        }
        DocDocument update = new DocDocument();
        update.setId(id);
        update.setIsStar(doc.getIsStar() == null || doc.getIsStar() == 0 ? 1 : 0);
        update.setUpdateTime(DateUtils.getNowDate());
        return documentMapper.updateDocument(update);
    }

    @Override
    public List<DocDocument> selectDeletedByUserId(Long userId)
    {
        return documentMapper.selectDeletedByUserId(userId);
    }

    @Override
    public List<DocDocument> selectSharedToUser(Long userId)
    {
        return documentMapper.selectSharedToUser(userId);
    }
}
