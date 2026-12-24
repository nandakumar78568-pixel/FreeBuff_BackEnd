package com.college.docverify.identity.infrastructure;

import com.college.docverify.common.paging.PageResult;
import com.college.docverify.common.security.Role;
import com.college.docverify.identity.domain.ContactIdentifier;
import com.college.docverify.identity.domain.User;
import com.college.docverify.identity.domain.UserRepository;
import com.college.docverify.identity.domain.UserStatus;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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

    @Override
    public PageResult<User> search(Role role, UserStatus status, int page, int size) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<User> result = jpa.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PageResult<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }
}