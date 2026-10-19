package lk.serendib.foodservice;

import lk.serendib.foodservice.security.JwtProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(JwtProperties.class)
public class SerendibFoodserviceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SerendibFoodserviceApplication.class, args);
    }
}
