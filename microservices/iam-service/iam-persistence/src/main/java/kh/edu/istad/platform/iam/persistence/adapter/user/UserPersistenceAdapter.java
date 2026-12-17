package kh.edu.istad.platform.iam.persistence.adapter;

import kh.edu.istad.platform.iam.application.exception.ResourceNotFoundException;
import kh.edu.istad.platform.iam.application.exception.ResourceConflictException;
import org.springframework.dao.DataIntegrityViolationException;
import kh.edu.istad.platform.iam.dto.user.UserFilterQuery;
import kh.edu.istad.platform.iam.dto.pagination.PageResult;
import kh.edu.istad.platform.iam.exception.IamDomainException;
import kh.edu.istad.platform.iam.model.User;
import kh.edu.istad.platform.iam.persistence.mapper.user.UserPersistenceMapper;
import kh.edu.istad.platform.iam.persistence.repository.user.UserJpaRepository;
import kh.edu.istad.platform.iam.port.out.user.UserRepository;
import lombok.RequiredArgsConstructor;
import kh.edu.istad.platform.iam.persistence.entity.user.UserEntity;
import kh.edu.istad.platform.iam.persistence.query.PersistencePageQueries;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserPersistenceAdapter implements UserRepository {

    private final UserJpaRepository repository;
    private final UserPersistenceMapper mapper;

    @Override
    @Transactional
    public User create(User user) {
        var entity = mapper.toNewEntity(user);
        try { return mapper.toDomain(repository.saveAndFlush(entity)); }
        catch (DataIntegrityViolationException exception) { throw profileConflict(exception); }
    }

    @Override
    public Optional<User> findByUuid(UUID uuid) {
        return repository.findByUuidAndDeletedFalse(uuid).map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return repository.findByUsernameAndDeletedFalse(username).map(mapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        return repository.findByEmailAndDeletedFalse(normalizedEmail)
                .map(mapper::toDomain);
    }

    @Override public boolean isEmailRegistered(String email) {
        return repository.existsByEmailIgnoreCase(email.strip());
    }
    @Override public boolean isUsernameRegistered(String username) {
        return repository.isUsernameReserved(username);
    }


    @Override
    public PageResult<User> findAll(UserFilterQuery query) {
        var requestedPage = PersistencePageQueries.page(query.pageQuery(),
                "updatedAt", Set.of("username", "email", "createdAt", "updatedAt", "uuid", "enabled"));
        var stableSort = requestedPage.getSort().and(Sort.by("uuid"));
        Specification<UserEntity> specification = (entity, criteria, builder) -> {
            var predicates = new ArrayList<Predicate>();
            predicates.add(builder.isFalse(entity.get("deleted")));
            if (query.enabled() != null) predicates.add(builder.equal(entity.get("enabled"), query.enabled()));
            if (query.locked() != null) predicates.add(builder.equal(entity.get("accountNonLocked"), !query.locked()));
            if (query.emailVerified() != null) predicates.add(builder.equal(entity.get("emailVerified"), query.emailVerified()));
            if (query.search() != null) {
                String pattern = PersistencePageQueries.contains(query.search());
                predicates.add(builder.or(
                    builder.like(builder.lower(entity.get("username")), pattern, '\\'),
                    builder.like(builder.lower(entity.get("email")), pattern, '\\'),
                    builder.like(builder.lower(entity.get("givenName")), pattern, '\\'),
                    builder.like(builder.lower(entity.get("familyName")), pattern, '\\')
                ));
            }
            // Apply priority before pagination; filters and total counts remain unchanged.
            if (query.priorityUuid() != null && criteria.getResultType() != Long.class && criteria.getResultType() != long.class) {
                var order = new ArrayList<jakarta.persistence.criteria.Order>();
                order.add(builder.asc(builder.<Integer>selectCase()
                        .when(builder.equal(entity.get("uuid"), query.priorityUuid()), 0).otherwise(1)));
                stableSort.forEach(item -> order.add(item.isAscending()
                        ? builder.asc(entity.get(item.getProperty())) : builder.desc(entity.get(item.getProperty()))));
                criteria.orderBy(order);
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        var result = repository.findAll(specification, PageRequest.of(requestedPage.getPageNumber(), requestedPage.getPageSize(),
                query.priorityUuid() == null ? stableSort : Sort.unsorted()));
        return new PageResult<>(result.getContent().stream().map(mapper::toDomain).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Override
    @Transactional
    public User updateProfile(User user) {
        var entity = repository.findByUuidAndDeletedFalse(user.getUuid()).orElseThrow(() ->
                new ResourceNotFoundException("User", user.getUuid()
        ));
        mapper.updateProfileEntity(user, entity);
        try {
            return mapper.toDomain(repository.saveAndFlush(entity));
        } catch (DataIntegrityViolationException exception) {
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause.getMessage() != null && cause.getMessage().contains("uk_users_phone_number")) {
                    throw new ResourceConflictException("Phone number is already registered");
                }
            }
            throw exception;
        }
    }

    @Override
    @Transactional
    public User updateAccountProfile(User user) {
        var entity = repository.findByUuidAndDeletedFalse(user.getUuid())
                .orElseThrow(() -> new ResourceNotFoundException("User", user.getUuid()));
        mapper.updateProfileEntity(user, entity);
        entity.setUsername(user.getUsername());
        entity.setEmail(user.getEmail());
        entity.setEmailVerified(user.isEmailVerified());
        entity.setProfilePictureManaged(user.isProfilePictureManaged());
        try { return mapper.toDomain(repository.saveAndFlush(entity)); }
        catch (DataIntegrityViolationException exception) { throw profileConflict(exception); }
    }

    private RuntimeException profileConflict(DataIntegrityViolationException exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            String message = cause.getMessage();
            if (message == null) continue;
            if ((message.contains("uk_username_reservations_username") || message.contains("Username is reserved by another account"))) return new ResourceConflictException("Username is reserved by another account");
            if (message.contains("uk_users_username")) return new ResourceConflictException("Username is already registered");
            if (message.contains("uk_users_email")) return new ResourceConflictException("Email is already registered");
            if (message.contains("uk_users_phone_number")) return new ResourceConflictException("Phone number is already registered");
        }
        return exception;
    }

    @Override
    @Transactional
    public void updateAccountState(User user) {
        var entity = repository.findByUuidAndDeletedFalse(user.getUuid())
                .orElseThrow(() -> new ResourceNotFoundException("User", user.getUuid()));
        mapper.updateAccountStateEntity(user, entity);
        repository.saveAndFlush(entity);
    }

    @Override
    @Transactional
    public void softDelete(User user) {
        var entity = repository.findByUuidAndDeletedFalse(user.getUuid())
                .orElseThrow(() -> new ResourceNotFoundException("User", user.getUuid()));

        mapper.softDeleteEntity(user, entity);
        repository.saveAndFlush(entity);
    }

    @Override
    @Transactional
    public void updatePassword(User user) {
        var entity = repository.findByUuidAndDeletedFalse(user.getUuid())
                .orElseThrow(() -> new ResourceNotFoundException("User", user.getUuid()));

        mapper.updatePasswordEntity(user, entity);

        repository.saveAndFlush(entity);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<User> findByUuidForUpdate(UUID uuid) {
        return repository.findForUpdate(uuid)
                .map(mapper::toDomain);
    }
    @Override
    @Transactional
    public void updateLoginMetadata(User user) {
        var entity = repository
                .findByUuidAndDeletedFalse(user.getUuid())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User", user.getUuid()
                ));

        mapper.updateLoginMetadataEntity(user, entity);

        repository.saveAndFlush(entity);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<User> findByLoginForUpdate(String usernameOrEmail) {
        String login = usernameOrEmail.strip();

        return repository.findByUsernameForUpdate(login)
                .or(() -> repository.findByEmailForUpdate(login.toLowerCase(Locale.ROOT)))
                .map(mapper::toDomain);
    }


}
