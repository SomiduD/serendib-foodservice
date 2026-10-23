package lk.serendib.foodservice.security;

import lk.serendib.foodservice.domain.Role;
import lk.serendib.foodservice.domain.UserAccount;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class UserPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String passwordHash;
    private final String fullName;
    private final Role role;
    private final String restaurantName;
    private final String restaurantCity;
    private final Long assignedWarehouseId;
    private final String assignedWarehouseCode;
    private final boolean active;

    private UserPrincipal(Long id, String email, String passwordHash, String fullName, Role role,
                          String restaurantName, String restaurantCity,
                          Long assignedWarehouseId, String assignedWarehouseCode, boolean active) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.restaurantName = restaurantName;
        this.restaurantCity = restaurantCity;
        this.assignedWarehouseId = assignedWarehouseId;
        this.assignedWarehouseCode = assignedWarehouseCode;
        this.active = active;
    }

    public static UserPrincipal from(UserAccount account) {
        Long warehouseId = account.getAssignedWarehouse() != null ? account.getAssignedWarehouse().getId() : null;
        String warehouseCode = account.getAssignedWarehouse() != null ? account.getAssignedWarehouse().getCode() : null;
        return new UserPrincipal(
                account.getId(),
                account.getEmail(),
                account.getPasswordHash(),
                account.getFullName(),
                account.getRole(),
                account.getRestaurantName(),
                account.getRestaurantCity(),
                warehouseId,
                warehouseCode,
                account.isActive()
        );
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public String getRestaurantName() {
        return restaurantName;
    }

    public String getRestaurantCity() {
        return restaurantCity;
    }

    public Long getAssignedWarehouseId() {
        return assignedWarehouseId;
    }

    public String getAssignedWarehouseCode() {
        return assignedWarehouseCode;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
