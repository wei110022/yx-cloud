package com.yx.flowable.controller;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.yx.flowable.common.web.controller.BaseController;
import com.yx.flowable.common.web.domain.AjaxResult;
import com.yx.flowable.common.web.page.TableDataInfo;
import com.yx.flowable.constants.FlowableConstants;
import com.yx.flowable.service.ProcessHistoryService;

/**
 * 历史记录管理
 *
 * @author Yx
 */
@RestController
@RequestMapping("/history")
public class HistoryController extends BaseController
{
    @Autowired
    private ProcessHistoryService processHistoryService;

    @GetMapping("/instance/list")
    public TableDataInfo listFinishedInstances(@RequestParam(required = false) String processDefinitionKey,
                                                @RequestParam(required = false) String startTimeBegin,
                                                @RequestParam(required = false) String startTimeEnd)
    {
        List<Map<String, Object>> rows = processHistoryService.listFinishedInstances(processDefinitionKey, startTimeBegin, startTimeEnd);
        long total = processHistoryService.countFinishedInstances(processDefinitionKey, startTimeBegin, startTimeEnd);
        
        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal(total);
        return dataTable;
    }

    @GetMapping("/task/list")
    public TableDataInfo listDoneTasks(@RequestParam String userId,
                                        @RequestParam(required = false) String startTimeBegin,
                                        @RequestParam(required = false) String startTimeEnd,
                                        @RequestParam(required = false, defaultValue = "1") Integer pageNum,
                                        @RequestParam(required = false, defaultValue = "10") Integer pageSize)
    {
        List<Map<String, Object>> rows = processHistoryService.listDoneTasks(userId, startTimeBegin, startTimeEnd, pageNum, pageSize);
        long total = processHistoryService.countDoneTasks(userId, startTimeBegin, startTimeEnd);
        
        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal(total);
        return dataTable;
    }

    @GetMapping("/instance/{id}/activities")
    public TableDataInfo listActivities(@PathVariable String id)
    {
        List<Map<String, Object>> rows = processHistoryService.listActivities(id);
        
        TableDataInfo dataTable = new TableDataInfo();
        dataTable.setCode(200);
        dataTable.setMsg(FlowableConstants.MSG_QUERY_SUCCESS);
        dataTable.setRows(rows);
        dataTable.setTotal((long) rows.size());
        return dataTable;
    }
}
