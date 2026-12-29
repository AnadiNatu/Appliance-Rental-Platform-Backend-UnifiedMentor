package com.rental_demo.appliance_rental_platform.respository;

import java.time.LocalDate;
import java.util.List;

import com.rental_demo.appliance_rental_platform.model.Rental;
import com.rental_demo.appliance_rental_platform.model.enums.RentalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RentalRepository extends JpaRepository<Rental, Long>, JpaSpecificationExecutor<Rental> {
    List<Rental> findByRentalStatusAndExpectedReturnDateBefore(RentalStatus status, LocalDate date);
}