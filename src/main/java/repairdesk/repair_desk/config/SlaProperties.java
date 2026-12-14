package repairdesk.repair_desk.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "repair.sla")
public class SlaProperties {
    @NotNull
    private Duration normal;

    @NotNull
    private Duration urgent;

    public Duration getNormal() { return normal; }
    public void setNormal(Duration normal) { this.normal = normal; }

    public Duration getUrgent() { return urgent; }
    public void setUrgent(Duration urgent) { this.urgent = urgent; }
}