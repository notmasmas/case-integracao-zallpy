package com.branch_master.ecovolt360.energy.infrastructure.importer;

import com.branch_master.ecovolt360.energy.application.service.PvgisImportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Importação sob demanda das leituras do PVGIS (sem endpoint HTTP). Só existe no perfil "demo" e só roda com
 * app.pvgis-import.enabled=true. Sem project-id importa os projetos de project-ids que ainda não têm leituras;
 * com project-id importa aquele projeto mesmo que já tenha leituras (completa o que faltar, por exemplo um novo ano).
 */
@Component
@Profile("demo")
public class PvgisImportRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PvgisImportRunner.class);

    private final PvgisImportService importService;
    private final ConfigurableApplicationContext context;
    private final boolean enabled;
    private final String projectIds;
    private final String projectId;
    private final boolean exitAfterRun;

    public PvgisImportRunner(
            PvgisImportService importService,
            ConfigurableApplicationContext context,
            @Value("${app.pvgis-import.enabled:false}") boolean enabled,
            @Value("${app.pvgis-import.project-ids:}") String projectIds,
            @Value("${app.pvgis-import.project-id:}") String projectId,
            @Value("${app.pvgis-import.exit-after-run:true}") boolean exitAfterRun
    ) {
        this.importService = importService;
        this.context = context;
        this.enabled = enabled;
        this.projectIds = projectIds;
        this.projectId = projectId;
        this.exitAfterRun = exitAfterRun;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            log.info("Importação do PVGIS desligada (app.pvgis-import.enabled=false).");
            return;
        }
        boolean singleProject = !projectId.isBlank();
        List<UUID> ids = Arrays.stream((singleProject ? projectId : projectIds).split(","))
                .map(String::trim).filter(id -> !id.isEmpty()).map(UUID::fromString).toList();
        Map<UUID, String> failures = importService.importProjects(ids, !singleProject);
        log.info("Importação do PVGIS concluída: {} projeto(s), {} falha(s).", ids.size(), failures.size());
        if (exitAfterRun) {
            System.exit(SpringApplication.exit(context, () -> failures.isEmpty() ? 0 : 1));
        }
    }
}
