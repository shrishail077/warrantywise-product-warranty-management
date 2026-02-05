package com.warrantywise;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point for the WarrantyWise Digital Product Warranty & Repair Management System.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class WarrantyWiseApplication {

    public static void main(String[] args) {
        SpringApplication.run(WarrantyWiseApplication.class, args);
    }
}
