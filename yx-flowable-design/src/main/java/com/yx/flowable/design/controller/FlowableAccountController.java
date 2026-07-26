package com.yx.flowable.design.controller;

import org.flowable.ui.common.model.RemoteUser;
import org.flowable.ui.common.model.UserRepresentation;
import org.flowable.ui.common.security.DefaultPrivileges;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 覆盖 Flowable Modeler 的 RemoteAccountResource，
 * 避免因 SecurityContext 中无 Authentication 导致 NPE。
 * 直接返回默认管理员用户信息。
 */
@RestController
public class FlowableAccountController {

    @GetMapping("/modeler-app/rest/account")
    public UserRepresentation getAccount() {
        UserRepresentation user = new UserRepresentation();
        user.setId("admin");
        user.setFirstName("Admin");
        user.setLastName("User");
        user.setFullName("管理员");
        user.setEmail("admin@yx.vip");

        List<String> privileges = new ArrayList<>();
        privileges.add(DefaultPrivileges.ACCESS_MODELER);
        privileges.add(DefaultPrivileges.ACCESS_IDM);
        privileges.add(DefaultPrivileges.ACCESS_ADMIN);
        privileges.add(DefaultPrivileges.ACCESS_TASK);
        privileges.add(DefaultPrivileges.ACCESS_REST_API);
        user.setPrivileges(privileges);

        return user;
    }
}
