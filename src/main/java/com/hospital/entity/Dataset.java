package com.hospital.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "datasets")
public class Dataset {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 191)
    private String name;

    @Column(name = "source_name", nullable = false, length = 191)
    private String sourceName;

    @Column(name = "version_label", nullable = false, length = 64)
    private String versionLabel;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "total_rows", nullable = false)
    private Long totalRows = 0L;

    @Column(name = "patient_count", nullable = false)
    private Long patientCount = 0L;

    @Column(name = "admission_count", nullable = false)
    private Long admissionCount = 0L;

    @Column(name = "drug_count", nullable = false)
    private Long drugCount = 0L;

    @Column(nullable = false, length = 40)
    private String status = "IMPORTED";

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "uploaded_by", length = 64)
    private String uploadedBy;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public String getVersionLabel() { return versionLabel; }
    public void setVersionLabel(String versionLabel) { this.versionLabel = versionLabel; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public Long getTotalRows() { return totalRows; }
    public void setTotalRows(Long totalRows) { this.totalRows = totalRows; }
    public Long getPatientCount() { return patientCount; }
    public void setPatientCount(Long patientCount) { this.patientCount = patientCount; }
    public Long getAdmissionCount() { return admissionCount; }
    public void setAdmissionCount(Long admissionCount) { this.admissionCount = admissionCount; }
    public Long getDrugCount() { return drugCount; }
    public void setDrugCount(Long drugCount) { this.drugCount = drugCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
}
