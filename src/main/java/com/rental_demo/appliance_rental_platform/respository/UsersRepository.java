package com.rental_demo.appliance_rental_platform.respository;

import java.util.Optional;

import com.rental_demo.appliance_rental_platform.model.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UsersRepository extends JpaRepository<Users, Long>, JpaSpecificationExecutor<Users> {
    Optional<Users> findByEmail(String email);
    boolean existsByEmail(String email);
}
