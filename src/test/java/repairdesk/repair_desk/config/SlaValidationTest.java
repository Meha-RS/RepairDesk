package repairdesk.repair_desk.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class SlaValidationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(AppConfig.class);

    @Test
    void shouldFailStartupWhenUrgentSlaLargerThanNormal() {
        contextRunner
                .withPropertyValues(
                        "repair.sla.normal=8h",
                        "repair.sla.urgent=100h"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasMessageContaining("Urgent SLA must be less than Normal SLA");
                });
    }
}