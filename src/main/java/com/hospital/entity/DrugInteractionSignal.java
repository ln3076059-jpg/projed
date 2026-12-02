package com.hospital.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "drug_interaction_signals")
public class DrugInteractionSignal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "drug_a_name", nullable = false, length = 191)
    private String drugAName;

    @Column(name = "drug_b_name", nullable = false, length = 191)
    private String drugBName;

    @Column(name = "adverse_event", nullable = false, length = 255)
    private String adverseEvent;

    @Column(name = "source_name", nullable = false, length = 120)
    private String sourceName;

    @Column(name = "source_id", length = 64)
    private String sourceId;

    @Column(name = "source_version", length = 32)
    private String sourceVersion;

    @Column(name = "raw_drug_code", length = 64)
    private String rawDrugCode;

    @Column(name = "signal_type", nullable = false, length = 64)
    private String signalType = "DEMO_REFERENCE_SIGNAL";

    @Column(name = "mapping_confidence", nullable = false)
    private Double mappingConfidence = 0.85;

    @Column(name = "severity_note", length = 255)
    private String severityNote;

    @Column(name = "reference_url", length = 500)
    private String referenceUrl;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getDrugAName() { return drugAName; }
    public void setDrugAName(String drugAName) { this.drugAName = drugAName; }
    public String getDrugBName() { return drugBName; }
    public void setDrugBName(String drugBName) { this.drugBName = drugBName; }
    public String getAdverseEvent() { return adverseEvent; }
    public void setAdverseEvent(String adverseEvent) { this.adverseEvent = adverseEvent; }
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public String getSourceId() { return sourceId; }
    public void setSourceId(String sourceId) { this.sourceId = sourceId; }
    public String getSourceVersion() { return sourceVersion; }
    public void setSourceVersion(String sourceVersion) { this.sourceVersion = sourceVersion; }
    public String getRawDrugCode() { return rawDrugCode; }
    public void setRawDrugCode(String rawDrugCode) { this.rawDrugCode = rawDrugCode; }
    public String getSignalType() { return signalType; }
    public void setSignalType(String signalType) { this.signalType = signalType; }
    public Double getMappingConfidence() { return mappingConfidence; }
    public void setMappingConfidence(Double mappingConfidence) { this.mappingConfidence = mappingConfidence; }
    public String getSeverityNote() { return severityNote; }
    public void setSeverityNote(String severityNote) { this.severityNote = severityNote; }
    public String getReferenceUrl() { return referenceUrl; }
    public void setReferenceUrl(String referenceUrl) { this.referenceUrl = referenceUrl; }
}
