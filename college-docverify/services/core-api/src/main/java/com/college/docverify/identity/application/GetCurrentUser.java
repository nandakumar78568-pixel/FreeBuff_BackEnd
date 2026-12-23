package com.college.docverify.identity.application;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.identity.domain.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetCurrentUser {

    private final UserRepository users;

    public GetCurrentUser(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public UserView execute(CurrentUser me) {
        return users.findById(me.id())
                .map(UserView::from)
                .orElseThrow(() -> DocVerifyException.unauthorized("unknown-user", "Unknown user",
                        "This account no longer exists."));
    }
}
