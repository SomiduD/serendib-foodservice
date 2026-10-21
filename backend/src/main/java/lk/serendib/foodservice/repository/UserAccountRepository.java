package lk.serendib.foodservice.repository;

import lk.serendib.foodservice.domain.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    @Query("SELECT u FROM UserAccount u LEFT JOIN FETCH u.assignedWarehouse WHERE LOWER(u.email) = LOWER(:email)")
    Optional<UserAccount> findByEmailWithWarehouse(@Param("email") String email);

    boolean existsByEmailIgnoreCase(String email);
}
