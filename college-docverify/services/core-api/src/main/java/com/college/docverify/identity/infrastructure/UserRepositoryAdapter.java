package com.college.docverify.identity.infrastructure;

import com.college.docverify.identity.domain.ContactIdentifier;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class UserRepositoryAdapter implements UserRepository {

    private final SpringDataUserRepository jpa;

    UserRepositoryAdapter(SpringDataUserRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jpa.findById(id);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpa.findByEmail(email);
    }

    @Override
    public Optional<User> findByContact(ContactIdentifier contact) {
        return contact.email() ? jpa.findByEmail(contact.value()) : jpa.findByMobile(contact.value());
    }

    @Override
    public User save(User user) {
        return jpa.save(user);
    }
}
