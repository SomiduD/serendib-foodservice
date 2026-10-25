package lk.serendib.foodservice.dto;

import lk.serendib.foodservice.domain.Role;
import lk.serendib.foodservice.domain.UserAccount;
import lk.serendib.foodservice.security.UserPrincipal;

public record UserProfileDto(
        Long id,
        String email,
        String fullName,
        Role role,
        String restaurantName,
        String restaurantCity,
        Long assignedWarehouseId,
        String assignedWarehouseCode
) {
    public static UserProfileDto from(UserPrincipal principal) {
        return new UserProfileDto(
                principal.getId(),
                principal.getEmail(),
                principal.getFullName(),
                principal.getRole(),
                principal.getRestaurantName(),
                principal.getRestaurantCity(),
                principal.getAssignedWarehouseId(),
                principal.getAssignedWarehouseCode()
        );
    }

    public static UserProfileDto from(UserAccount account) {
        return UserProfileDto.from(UserPrincipal.from(account));
    }
}
