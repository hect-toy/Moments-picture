package app.moments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MomentsApplication {

    public static void main(String[] args) {
        SpringApplication.run(MomentsApplication.class, args);
    }
}
