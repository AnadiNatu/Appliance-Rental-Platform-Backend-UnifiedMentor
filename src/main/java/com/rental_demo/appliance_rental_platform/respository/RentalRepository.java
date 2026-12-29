package com.rental.platform.repository;

import com.rental.platform.entity.Rental;
import com.rental.platform.enums.RentalStatus;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface RentalRepository extends JpaRepository<Rental, Long>, JpaSpecificationExecutor<Rental> {
    List<Rental> findByRentalStatusAndExpectedReturnDateBefore(RentalStatus status, LocalDate date);
}
