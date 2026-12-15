package com.errorbook.config;

import com.errorbook.service.AdminAccountService;
import com.errorbook.service.SampleDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Runs once at every start: creates the admin on first run and loads the samples once. */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AdminAccountService adminAccountService;
    private final SampleDataService sampleDataService;

    public DataInitializer(AdminAccountService adminAccountService, SampleDataService sampleDataService) {
        this.adminAccountService = adminAccountService;
        this.sampleDataService = sampleDataService;
    }

    @Override
    public void run(String... args) {
        sampleDataService.seedIfNeeded();
        adminAccountService.ensureInitialAdmin();
        log.info("ErrorBook is ready.");
    }
}
