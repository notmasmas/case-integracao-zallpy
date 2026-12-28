package com.branch_master.ecovolt360.project.infrastructure.config;

import com.branch_master.ecovolt360.customer.domain.repository.CustomerRepository;
import com.branch_master.ecovolt360.energy.domain.repository.EnergyReadingRepository;
import com.branch_master.ecovolt360.project.application.service.ProjectIndicatorsService;
import com.branch_master.ecovolt360.project.application.service.ProjectService;
import com.branch_master.ecovolt360.project.domain.repository.ProjectRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ProjectConfiguration {

    @Bean
    public ProjectService projectService(
            ProjectRepository projectRepository,
            CustomerRepository customerRepository
    ) {
        return new ProjectService(projectRepository, customerRepository);
    }

    @Bean
    public ProjectIndicatorsService projectIndicatorsService(
            ProjectService projectService,
            EnergyReadingRepository energyReadingRepository,
            Clock clock
    ) {
        return new ProjectIndicatorsService(projectService, energyReadingRepository, clock);
    }
}
