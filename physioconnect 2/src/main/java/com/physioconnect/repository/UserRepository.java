package com.physioconnect.repository;

import com.physioconnect.entity.User;
import com.physioconnect.entity.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
    @Query("""
        select u from User u
        where u.role in :roles
          and (:active is null or u.isActive = :active)
          and (:search is null or lower(u.fullName) like lower(concat('%', :search, '%'))
               or lower(u.email) like lower(concat('%', :search, '%'))
               or u.phone like concat('%', :search, '%'))
        """)
    Page<User> searchManagedUsers(@Param("roles") Collection<Role> roles,
            @Param("active") Boolean active, @Param("search") String search, Pageable pageable);
}
