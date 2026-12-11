package com.drycleaning.repository;
import com.drycleaning.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface UserRepository extends JpaRepository<UserAccount,Long> {
    Optional<UserAccount> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
    long countByRole(Role role);
    List<UserAccount> findByRoleOrderByFullNameAsc(Role role);
}
