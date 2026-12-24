package com.college.docverify.identity.application;

import com.college.docverify.common.error.DocVerifyException;
import com.college.docverify.common.security.CurrentUser;
import com.college.docverify.common.security.Role;

final class AdminOnly {

    private AdminOnly() {
    }

    static void require(CurrentUser me) {
        if (!me.is(Role.ADMIN)) {
            throw DocVerifyException.forbidden("Only an admin can do this.");
        }
    }
}