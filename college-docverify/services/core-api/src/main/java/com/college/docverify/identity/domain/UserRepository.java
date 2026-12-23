package com.college.docverify.identity.domain;

import java.util.Optional;
import java.util.UUID;

/** Port. Implemented in identity.infrastructure. */
public interface UserRepository {

    Optional<User> findById(UUID id);

    Optional<User> findByEmail(String email);

    Optional<User> findByContact(ContactIdentifier contact);

    User save(User user);
}
