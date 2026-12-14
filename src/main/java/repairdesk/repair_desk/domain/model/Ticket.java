package repairdesk.repair_desk.domain.model;

import java.time.Duration;
import java.time.Instant;

public class Ticket {
    private final Long id;
    private final String deviceName;
    private final String issueDescription;
    private final Priority priority;
    private final Instant receivedAt;
    private final Instant repairDeadline;

    private Status status;
    private Long technicianId;
    private String resolution;

    public Ticket(Long id, String deviceName, String issueDescription, Priority priority, Instant receivedAt, Duration sla) {
        this.id = id;
        this.deviceName = deviceName;
        this.issueDescription = issueDescription;
        this.priority = priority;
        this.receivedAt = receivedAt;
        this.repairDeadline = receivedAt.plus(sla);
        this.status = Status.RECEIVED;
    }

    public void assignTechnician(Long technicianId) {
        if (this.status != Status.RECEIVED) throw new IllegalStateException("Cannot assign technician. Invalid status: " + this.status);

        this.technicianId = technicianId;
        this.status = Status.IN_PROGRESS;
    }

    public void completeRepair(String resolution) {
        if (this.status != Status.IN_PROGRESS) throw new IllegalStateException("Cannot complete repair. Invalid status: " + this.status);
        if (resolution == null || resolution.isBlank()) throw new IllegalArgumentException("Resolution cannot be empty");

        this.resolution = resolution;
        this.status = Status.READY;
    }

    public void issue() {
        if (this.status != Status.READY) throw new IllegalStateException("Cannot issue. Invalid status: " + this.status);

        this.status = Status.ISSUED;
    }

    public Long getId() { return id; }
    public String getDeviceName() { return deviceName; }
    public String getIssueDescription() { return issueDescription; }
    public Priority getPriority() { return priority; }
    public Status getStatus() { return status; }
    public Instant getReceivedAt() { return receivedAt; }
    public Instant getRepairDeadline() { return repairDeadline; }
    public Long getTechnicianId() { return technicianId; }
    public String getResolution() { return resolution; }
}