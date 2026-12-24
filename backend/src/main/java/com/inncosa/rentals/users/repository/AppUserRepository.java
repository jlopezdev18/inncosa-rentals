package com.inncosa.rentals.users.repository;

import com.inncosa.rentals.users.domain.AppUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {
    Optional<AppUser> findByPhone(String phone);
    boolean existsByPhoneAndIdNot(String phone, UUID id);
    boolean existsByPhone(String phone);
    List<AppUser> findAllByOrderByActiveDescNameAsc();
}
