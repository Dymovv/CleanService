package com.drycleaning;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.PropertySource;
@SpringBootApplication
@PropertySource(value = "file:./author.properties", encoding = "UTF-8", ignoreResourceNotFound = true)
public class DrycleaningApplication {
    public static void main(String[] args) { SpringApplication.run(DrycleaningApplication.class,args); }
}
