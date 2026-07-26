package com.yx.system.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.yx.common.core.web.controller.BaseController;
import com.yx.common.core.web.domain.AjaxResult;
import com.yx.common.security.utils.OrgNameCacheUtils;
import com.yx.system.service.ISysUserService;
import com.yx.system.service.ISysDeptService;
import com.yx.system.service.ISysRoleService;
import com.yx.system.service.ISysPostService;
import com.yx.common.api.domain.SysUser;
import com.yx.common.api.domain.SysDept;
import com.yx.common.api.domain.SysRole;
import com.yx.system.domain.SysPost;

/**
 * 组织名称批量查询接口
 * <p>
 * 根据 ID 批量查询用户/部门/角色/岗位的显示名称。
 * 优先从 Redis 缓存读取，缓存未命中则查数据库并回填缓存。
 *
 * @author YX
 */
@RestController
@RequestMapping("/org")
public class SysOrgNameController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysDeptService deptService;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysPostService postService;

    /**
     * 批量查询组织名称
     * <p>
     * 请求体格式：
     * {
     *   "userNames": ["admin", "zhangsan"],
     *   "deptIds": ["100", "101"],
     *   "roleKeys": ["admin", "common"],
     *   "postCodes": ["ceo", "hr"]
     * }
     * <p>
     * 返回格式：
     * {
     *   "users": {"admin": "管理员", "zhangsan": "张三"},
     *   "depts": {"100": "总公司", "101": "研发部"},
     *   "roles": {"admin": "超级管理员", "common": "普通角色"},
     *   "posts": {"ceo": "董事长", "hr": "人力资源"}
     * }
     */
    @PostMapping("/names")
    public AjaxResult getOrgNames(@RequestBody Map<String, List<String>> body)
    {
        Map<String, Object> result = new HashMap<>();

        // 查询用户名称
        List<String> userNames = body.get("userNames");
        if (userNames != null && !userNames.isEmpty())
        {
            Map<String, String> userMap = new HashMap<>();
            for (String userName : userNames)
            {
                String cached = OrgNameCacheUtils.getUserName(userName);
                if (cached != null)
                {
                    userMap.put(userName, cached);
                }
                else
                {
                    // 缓存未命中，查数据库
                    SysUser user = userService.selectUserByUserName(userName);
                    String nickName = user != null ? user.getNickName() : userName;
                    userMap.put(userName, nickName);
                    // 回填缓存
                    OrgNameCacheUtils.setUserName(userName, nickName);
                }
            }
            result.put("users", userMap);
        }

        // 查询部门名称
        List<String> deptIds = body.get("deptIds");
        if (deptIds != null && !deptIds.isEmpty())
        {
            Map<String, String> deptMap = new HashMap<>();
            for (String deptId : deptIds)
            {
                String cached = OrgNameCacheUtils.getDeptName(deptId);
                if (cached != null)
                {
                    deptMap.put(deptId, cached);
                }
                else
                {
                    try
                    {
                        SysDept dept = deptService.selectDeptById(Long.parseLong(deptId));
                        String deptName = dept != null ? dept.getDeptName() : deptId;
                        deptMap.put(deptId, deptName);
                        OrgNameCacheUtils.setDeptName(Long.parseLong(deptId), deptName);
                    }
                    catch (NumberFormatException e)
                    {
                        deptMap.put(deptId, deptId);
                    }
                }
            }
            result.put("depts", deptMap);
        }

        // 查询角色名称
        List<String> roleKeys = body.get("roleKeys");
        if (roleKeys != null && !roleKeys.isEmpty())
        {
            Map<String, String> roleMap = new HashMap<>();
            for (String roleKey : roleKeys)
            {
                String cached = OrgNameCacheUtils.getRoleName(roleKey);
                if (cached != null)
                {
                    roleMap.put(roleKey, cached);
                }
                else
                {
                    // 通过 roleKey 查角色（需要遍历，因为没有按 roleKey 查的方法）
                    List<SysRole> roles = roleService.selectRoleAll();
                    String roleName = roleKey;
                    for (SysRole role : roles)
                    {
                        if (roleKey.equals(role.getRoleKey()))
                        {
                            roleName = role.getRoleName();
                            break;
                        }
                    }
                    roleMap.put(roleKey, roleName);
                    OrgNameCacheUtils.setRoleName(roleKey, roleName);
                }
            }
            result.put("roles", roleMap);
        }

        // 查询岗位名称
        List<String> postCodes = body.get("postCodes");
        if (postCodes != null && !postCodes.isEmpty())
        {
            Map<String, String> postMap = new HashMap<>();
            for (String postCode : postCodes)
            {
                String cached = OrgNameCacheUtils.getPostName(postCode);
                if (cached != null)
                {
                    postMap.put(postCode, cached);
                }
                else
                {
                    List<SysPost> posts = postService.selectPostAll();
                    String postName = postCode;
                    for (SysPost post : posts)
                    {
                        if (postCode.equals(post.getPostCode()))
                        {
                            postName = post.getPostName();
                            break;
                        }
                    }
                    postMap.put(postCode, postName);
                    OrgNameCacheUtils.setPostName(postCode, postName);
                }
            }
            result.put("posts", postMap);
        }

        return AjaxResult.success(result);
    }
}
