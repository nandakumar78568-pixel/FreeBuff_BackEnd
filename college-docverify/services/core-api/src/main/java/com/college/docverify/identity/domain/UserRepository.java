package com.college.docverify.identity.domain;

import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.Role;
import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in identity.infrastructure. */
public interface UserRepository {

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(String email);

    Optional<User> findByContact(ContactIdentifier contact);

    User save(User user);

    /** Filters are optional (null = any). Newest first. */
    PageResult<User> search(Role role, UserStatus status, int page, int size);
}