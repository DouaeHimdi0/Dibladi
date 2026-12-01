package com.dibladi.dibladibackend.repository;

import com.dibladi.dibladibackend.entity.User;
import com.dibladi.dibladibackend.enums.AccountStatus;
import com.dibladi.dibladibackend.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;
import jakarta.persistence.LockModeType;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByEmailIgnoreCase(String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from User user where lower(user.email) = lower(:email)")
    Optional<User> findByEmailIgnoreCaseForUpdate(@Param("email") String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from User user where user.role = com.dibladi.dibladibackend.enums.UserRole.ADMIN and user.status = com.dibladi.dibladibackend.enums.AccountStatus.ACTIVE")
    List<User> findActiveAdministratorsForUpdate();
    boolean existsByEmail(String email);
    long countByRoleAndStatus(UserRole role, AccountStatus status);
}
