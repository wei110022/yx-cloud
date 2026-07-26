package com.yx.system.service.impl;

import java.util.ArrayList;
import java.util.List;

import com.yx.common.api.domain.SysUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yx.system.domain.SysNotice;
import com.yx.system.mapper.SysNoticeMapper;
import com.yx.system.mapper.SysUserMapper;
import com.yx.system.message.domain.MessageDTO;
import com.yx.system.message.service.IMessageSendService;
import com.yx.system.service.ISysNoticeService;

/**
 * 公告 服务层实现
 * 
 * @author Yx
 */
@Service
public class SysNoticeServiceImpl implements ISysNoticeService
{
    private static final Logger log = LoggerFactory.getLogger(SysNoticeServiceImpl.class);

    private static final String MSG_TYPE_SYSTEM_NOTICE = "system_notice";

    @Autowired
    private SysNoticeMapper noticeMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private IMessageSendService messageSendService;

    /**
     * 查询公告信息
     * 
     * @param noticeId 公告ID
     * @return 公告信息
     */
    @Override
    public SysNotice selectNoticeById(Long noticeId)
    {
        return noticeMapper.selectNoticeById(noticeId);
    }

    /**
     * 查询公告列表
     * 
     * @param notice 公告信息
     * @return 公告集合
     */
    @Override
    public List<SysNotice> selectNoticeList(SysNotice notice)
    {
        return noticeMapper.selectNoticeList(notice);
    }

    /**
     * 新增公告，并向所有正常状态用户发送系统公告消息
     * 
     * @param notice 公告信息
     * @return 结果
     */
    @Override
    public int insertNotice(SysNotice notice)
    {
        int rows = noticeMapper.insertNotice(notice);
        if (rows > 0)
        {
            sendNoticeToAllUsers(notice);
        }
        return rows;
    }

    /**
     * 修改公告
     * 
     * @param notice 公告信息
     * @return 结果
     */
    @Override
    public int updateNotice(SysNotice notice)
    {
        return noticeMapper.updateNotice(notice);
    }

    /**
     * 删除公告对象
     * 
     * @param noticeId 公告ID
     * @return 结果
     */
    @Override
    public int deleteNoticeById(Long noticeId)
    {
        return noticeMapper.deleteNoticeById(noticeId);
    }

    /**
     * 批量删除公告信息
     * 
     * @param noticeIds 需要删除的公告ID
     * @return 结果
     */
    @Override
    public int deleteNoticeByIds(Long[] noticeIds)
    {
        return noticeMapper.deleteNoticeByIds(noticeIds);
    }

    /**
     * 向所有正常状态用户批量发送系统公告消息
     *
     * @param notice 公告信息
     */
    private void sendNoticeToAllUsers(SysNotice notice)
    {
        try
        {
            // 查询所有正常状态用户（status=0）
            SysUser query = new SysUser();
            query.setStatus("0");
            List<SysUser> users = userMapper.selectUserList(query);
            if (users == null || users.isEmpty())
            {
                return;
            }

            List<MessageDTO> dtoList = new ArrayList<>(users.size());
            for (SysUser user : users)
            {
                if (user.getUserId() == null)
                {
                    continue;
                }
                MessageDTO dto = new MessageDTO();
                dto.setMsgType(MSG_TYPE_SYSTEM_NOTICE);
                dto.setTitle(notice.getNoticeTitle());
                dto.setContent(notice.getNoticeContent());
                dto.setSenderName(notice.getCreateBy());
                dto.setReceiverId(user.getUserId());
                dtoList.add(dto);
            }

            if (!dtoList.isEmpty())
            {
                messageSendService.sendBatchMessage(dtoList);
                log.info("系统公告消息已发送, noticeTitle={}, userCount={}", notice.getNoticeTitle(), dtoList.size());
            }
        }
        catch (Exception e)
        {
            log.warn("系统公告消息发送失败, noticeTitle={}", notice.getNoticeTitle(), e);
        }
    }
}
