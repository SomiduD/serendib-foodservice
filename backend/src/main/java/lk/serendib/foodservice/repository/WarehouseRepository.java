package lk.serendib.foodservice.repository;

import lk.serendib.foodservice.domain.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {

    List<Warehouse> findByActiveTrueOrderByCodeAsc();

    Optional<Warehouse> findByCode(String code);

    boolean existsByCode(String code);
}
