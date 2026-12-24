package com.college.docverify.identity.application;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.paging.PageParams;
import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.UserRepository;
import com.college.docverify.identity.domain.UserStatus;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserQueries {

    private final UserRepository users;

    public UserQueries(UserRepository users) {
        this.users = users;
    }

    public PageResult<UserAdminView> list(CurrentUser me, Role role, UserStatus status, PageParams page) {
        AdminOnly.require(me);
        return users.search(role, status, page.page(), page.size()).map(UserAdminView::from);
    }

    public UserAdminView get(CurrentUser me, UUID id) {
        AdminOnly.require(me);
        return users.findById(id).map(UserAdminView::from)
                .orElseThrow(() -> DocVerifyException.notFound("User not found."));
    }
}