package lk.serendib.foodservice.config;

import lk.serendib.foodservice.domain.Role;
import lk.serendib.foodservice.domain.UserAccount;
import lk.serendib.foodservice.domain.Warehouse;
import lk.serendib.foodservice.repository.UserAccountRepository;
import lk.serendib.foodservice.repository.WarehouseRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoAccountSeeder implements ApplicationRunner {

    public static final String DEMO_PASSWORD = "Password@123";

    private final UserAccountRepository userAccountRepository;
    private final WarehouseRepository warehouseRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoAccountSeeder(UserAccountRepository userAccountRepository,
                             WarehouseRepository warehouseRepository,
                             PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.warehouseRepository = warehouseRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userAccountRepository.count() > 0) {
            return;
        }

        Warehouse colomboHub = warehouseRepository.findByCode("CMB-01").orElse(null);
        Warehouse kandyHub = warehouseRepository.findByCode("KDY-01").orElse(null);
        String encodedPassword = passwordEncoder.encode(DEMO_PASSWORD);

        userAccountRepository.save(new UserAccount(
                "admin@serendib.lk", encodedPassword, "Nimal Perera",
                Role.ADMIN, null, null, null));

        userAccountRepository.save(new UserAccount(
                "colombo.staff@serendib.lk", encodedPassword, "Kasun Jayawardena",
                Role.WAREHOUSE_STAFF, null, null, colomboHub));

        userAccountRepository.save(new UserAccount(
                "kandy.staff@serendib.lk", encodedPassword, "Dilshan Bandara",
                Role.WAREHOUSE_STAFF, null, null, kandyHub));

        userAccountRepository.save(new UserAccount(
                "chef@gallefacekitchen.lk", encodedPassword, "Anushka De Silva",
                Role.RESTAURANT, "Galle Face Heritage Kitchen", "Colombo", null));

        userAccountRepository.save(new UserAccount(
                "orders@dutchhospitalseafood.lk", encodedPassword, "Roshan Fernando",
                Role.RESTAURANT, "Dutch Hospital Seafood Kitchen", "Colombo", null));

        userAccountRepository.save(new UserAccount(
                "kitchen@kandyhills.lk", encodedPassword, "Tharushi Wickramasinghe",
                Role.RESTAURANT, "Kandy Hills Bistro", "Kandy", null));
    }
}
