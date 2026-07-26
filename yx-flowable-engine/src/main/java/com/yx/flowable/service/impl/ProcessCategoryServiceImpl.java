package com.yx.flowable.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.flowable.domain.category.ProcessCategory;
import com.yx.flowable.domain.category.ProcessCategorySaveReq;
import com.yx.flowable.domain.category.ProcessCategoryVO;
import com.yx.flowable.mapper.ProcessCategoryMapper;
import com.yx.flowable.service.ProcessCategoryService;

/**
 * 流程分类服务实现
 *
 * @author YX
 */
@Service
public class ProcessCategoryServiceImpl implements ProcessCategoryService {

    @Autowired
    private ProcessCategoryMapper categoryMapper;

    @Override
    public void create(ProcessCategorySaveReq req) {
        ProcessCategory entity = new ProcessCategory();
        entity.setCategoryName(req.getCategoryName());
        entity.setCategoryCode(req.getCategoryCode());
        entity.setParentId(req.getParentId() != null ? req.getParentId() : 0L);
        entity.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : 0);
        entity.setStatus(req.getStatus() != null ? req.getStatus() : "normal");
        categoryMapper.insert(entity);
    }

    @Override
    public void update(Long id, ProcessCategorySaveReq req) {
        ProcessCategory entity = new ProcessCategory();
        entity.setId(id);
        entity.setCategoryName(req.getCategoryName());
        entity.setCategoryCode(req.getCategoryCode());
        entity.setParentId(req.getParentId() != null ? req.getParentId() : 0L);
        entity.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : 0);
        entity.setStatus(req.getStatus());
        categoryMapper.update(entity);
    }

    @Override
    public List<ProcessCategoryVO> getTree() {
        List<ProcessCategory> all = categoryMapper.selectAll();

        // 查询每个分类下的流程数量
        List<Map<String, Object>> countList = categoryMapper.selectProcessCountGroupByCategory();
        Map<Long, Integer> countMap = new HashMap<>();
        for (Map<String, Object> row : countList) {
            Object catIdObj = row.get("categoryId");
            Object cntObj = row.get("cnt");
            if (catIdObj != null && cntObj != null) {
                countMap.put(Long.valueOf(catIdObj.toString()), Integer.valueOf(cntObj.toString()));
            }
        }

        // 转为 VO 并构建树
        Map<Long, ProcessCategoryVO> voMap = new HashMap<>();
        List<ProcessCategoryVO> voList = new ArrayList<>();
        for (ProcessCategory c : all) {
            ProcessCategoryVO vo = toVO(c);
            // 设置当前分类自身的流程数量
            vo.setProcessCount(countMap.getOrDefault(vo.getId(), 0));
            voMap.put(vo.getId(), vo);
            voList.add(vo);
        }

        List<ProcessCategoryVO> roots = new ArrayList<>();
        for (ProcessCategoryVO vo : voList) {
            if (vo.getParentId() == null || vo.getParentId() == 0L) {
                roots.add(vo);
            } else {
                ProcessCategoryVO parent = voMap.get(vo.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) {
                        parent.setChildren(new ArrayList<>());
                    }
                    parent.getChildren().add(vo);
                } else {
                    // 父节点不存在，作为根节点
                    roots.add(vo);
                }
            }
        }

        // 按 sortOrder 排序
        Comparator<ProcessCategoryVO> cmp = Comparator
                .comparingInt(v -> v.getSortOrder() != null ? v.getSortOrder() : 0);
        roots.sort(cmp);
        sortChildren(roots, cmp);
        return roots;
    }

    @Override
    public void delete(Long id) {
        int childCount = categoryMapper.countByParentId(id);
        if (childCount > 0) {
            throw new RuntimeException("请先删除子分类");
        }
        int modelCount = categoryMapper.countModelsByCategoryId(id);
        if (modelCount > 0) {
            throw new RuntimeException("该分类下存在流程模型，请先移除关联");
        }
        categoryMapper.deleteById(id);
    }

    // ========== 私有方法 ==========

    private ProcessCategoryVO toVO(ProcessCategory c) {
        ProcessCategoryVO vo = new ProcessCategoryVO();
        vo.setId(c.getId());
        vo.setCategoryName(c.getCategoryName());
        vo.setCategoryCode(c.getCategoryCode());
        vo.setParentId(c.getParentId());
        vo.setSortOrder(c.getSortOrder());
        vo.setStatus(c.getStatus());
        vo.setCreateBy(c.getCreateBy());
        vo.setDeptId(c.getDeptId());
        vo.setCreateTime(c.getCreateTime());
        return vo;
    }

    private void sortChildren(List<ProcessCategoryVO> list, Comparator<ProcessCategoryVO> cmp) {
        for (ProcessCategoryVO vo : list) {
            if (vo.getChildren() != null && !vo.getChildren().isEmpty()) {
                vo.getChildren().sort(cmp);
                sortChildren(vo.getChildren(), cmp);
            }
        }
    }
}
