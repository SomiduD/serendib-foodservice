package lk.serendib.foodservice.service;

import lk.serendib.foodservice.domain.Warehouse;
import lk.serendib.foodservice.dto.CreateWarehouseRequest;
import lk.serendib.foodservice.dto.WarehouseDto;
import lk.serendib.foodservice.exception.DuplicateResourceException;
import lk.serendib.foodservice.exception.ResourceNotFoundException;
import lk.serendib.foodservice.repository.WarehouseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;

    public WarehouseService(WarehouseRepository warehouseRepository) {
        this.warehouseRepository = warehouseRepository;
    }

    public List<WarehouseDto> listActiveWarehouses() {
        return warehouseRepository.findByActiveTrueOrderByCodeAsc().stream()
                .map(WarehouseDto::from)
                .toList();
    }

    public WarehouseDto getWarehouse(Long id) {
        return WarehouseDto.from(findWarehouseEntity(id));
    }

    public Warehouse findWarehouseEntity(Long id) {
        return warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with id: " + id));
    }

    @Transactional
    public WarehouseDto createWarehouse(CreateWarehouseRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (warehouseRepository.existsByCode(normalizedCode)) {
            throw new DuplicateResourceException("Warehouse already exists with code: " + normalizedCode);
        }

        Warehouse warehouse = new Warehouse(
                normalizedCode,
                request.name().trim(),
                request.city().trim(),
                request.province().trim(),
                request.address().trim(),
                request.coldStorage()
        );
        return WarehouseDto.from(warehouseRepository.save(warehouse));
    }
}
