package lk.serendib.foodservice.dto;

import lk.serendib.foodservice.domain.Warehouse;

public record WarehouseDto(
        Long id,
        String code,
        String name,
        String city,
        String province,
        String address,
        boolean coldStorage,
        boolean active
) {
    public static WarehouseDto from(Warehouse warehouse) {
        return new WarehouseDto(
                warehouse.getId(),
                warehouse.getCode(),
                warehouse.getName(),
                warehouse.getCity(),
                warehouse.getProvince(),
                warehouse.getAddress(),
                warehouse.isColdStorage(),
                warehouse.isActive()
        );
    }
}
