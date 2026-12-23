package com.college.docverify;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DocverifyApplication {

    public static void main(String[] args) {
        // The API works in UTC (timestamps are ISO-8601 UTC). Setting it also stops Java from sending the legacy
        // zone name "Asia/Calcutta" to PostgreSQL, which the postgres:18 image rejects on Indian machines.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(DocverifyApplication.class, args);
    }
}