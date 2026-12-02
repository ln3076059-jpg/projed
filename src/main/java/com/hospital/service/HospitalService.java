package com.hospital.service;

import com.hospital.entity.*;
import com.hospital.exception.BusinessValidationException;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class HospitalService {

    private final PatientRepository patientRepository;
    private final AdmissionRepository admissionRepository;
    private final DrugRepository drugRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public HospitalService(
            PatientRepository patientRepository,
            AdmissionRepository admissionRepository,
            DrugRepository drugRepository,
            PrescriptionRepository prescriptionRepository,
            UserRepository userRepository,
            AuditLogService auditLogService) {
        this.patientRepository = patientRepository;
        this.admissionRepository = admissionRepository;
        this.drugRepository = drugRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public Patient savePatient(Patient patient, String username) {
        patient.setIsDemo(true);
        Patient saved = patientRepository.save(patient);
        auditLogService.log(username, "SAVE_DEMO_PATIENT", "Patient#" + saved.getId(), saved.getPatientCode());
        return saved;
    }

    @Transactional
    public void deletePatient(Long id, String username) {
        Patient p = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bệnh nhân ID=" + id));
        String code = p.getPatientCode();
        patientRepository.delete(p);
        auditLogService.log(username, "DELETE_DEMO_PATIENT", "Patient#" + id, code);
    }

    @Transactional
    public Admission saveAdmission(Long id, Long patientId, String admissionCode, String department, String status, String notes, String username) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bệnh nhân ID=" + patientId));
        Admission adm = (id != null)
                ? admissionRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đợt điều trị ID=" + id))
                : new Admission();
        adm.setPatient(patient);
        adm.setAdmissionCode(admissionCode);
        adm.setDepartment(department);
        if (adm.getAdmissionDate() == null) {
            adm.setAdmissionDate(LocalDateTime.now());
        }
        adm.setStatus(status != null && !status.isBlank() ? status : "ACTIVE");
        if ("DISCHARGED".equalsIgnoreCase(adm.getStatus()) && adm.getDischargeDate() == null) {
            adm.setDischargeDate(LocalDateTime.now());
        }
        adm.setNotes(notes);
        adm.setIsDemo(true);
        Admission saved = admissionRepository.save(adm);
        auditLogService.log(username, id != null ? "UPDATE_DEMO_ADMISSION" : "CREATE_DEMO_ADMISSION",
                "Admission#" + saved.getId(), admissionCode);
        return saved;
    }

    @Transactional
    public void deleteAdmission(Long id, String username) {
        Admission adm = admissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đợt điều trị ID=" + id));
        String code = adm.getAdmissionCode();
        admissionRepository.delete(adm);
        auditLogService.log(username, "DELETE_DEMO_ADMISSION", "Admission#" + id, code);
    }

    @Transactional
    public Drug saveDrug(Drug drug, String username) {
        drug.setIsDemo(true);
        Drug saved = drugRepository.save(drug);
        auditLogService.log(username, "SAVE_DRUG", "Drug#" + saved.getId(), saved.getDrugCode());
        return saved;
    }

    @Transactional
    public void deleteDrug(Long id, String username) {
        Drug d = drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thuốc ID=" + id));
        try {
            String code = d.getDrugCode();
            drugRepository.delete(d);
            drugRepository.flush();
            auditLogService.log(username, "DELETE_DRUG", "Drug#" + id, code);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessValidationException("Không thể xóa thuốc '" + d.getDrugName() + "' vì đang được sử dụng trong đơn thuốc minh họa.");
        }
    }

    @Transactional
    public Prescription createPrescription(Long admissionId, List<Long> drugIds, String notes, String username) {
        return savePrescription(null, admissionId, drugIds, "SAVED", notes, username);
    }

    @Transactional
    public Prescription savePrescription(Long id, Long admissionId, List<Long> drugIds, String status, String notes, String username) {
        if (drugIds == null || drugIds.isEmpty()) {
            throw new BusinessValidationException("Vui lòng chọn ít nhất một thuốc trong đơn.");
        }
        Admission admission = admissionRepository.findById(admissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đợt điều trị ID=" + admissionId));

        Prescription p = (id != null)
                ? prescriptionRepository.findByIdWithDetails(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn thuốc ID=" + id))
                : new Prescription();

        if (p.getPrescriptionCode() == null) {
            p.setPrescriptionCode("DT-" + System.currentTimeMillis() % 1000000);
        }
        p.setAdmission(admission);
        p.setPatient(admission.getPatient());
        if (p.getDoctor() == null) {
            userRepository.findByUsername(username).ifPresent(p::setDoctor);
        }
        if (p.getPrescribedAt() == null) {
            p.setPrescribedAt(LocalDateTime.now());
        }
        p.setStatus(status != null && !status.isBlank() ? status : "SAVED");
        p.setNotes(notes);
        p.setIsDemo(true);

        p.getDetails().clear();
        for (Long drugId : drugIds) {
            Drug drug = drugRepository.findById(drugId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thuốc ID=" + drugId));
            PrescriptionDetail detail = new PrescriptionDetail();
            detail.setPrescription(p);
            detail.setDrug(drug);
            detail.setDoseValue("Theo chỉ định");
            detail.setDoseUnit(drug.getUnit() != null ? drug.getUnit() : "đơn vị");
            detail.setFrequency("Minh họa");
            detail.setDurationDays(5);
            p.getDetails().add(detail);
        }

        Prescription saved = prescriptionRepository.save(p);
        auditLogService.log(username, id != null ? "UPDATE_DEMO_PRESCRIPTION" : "CREATE_DEMO_PRESCRIPTION",
                "Prescription#" + saved.getId(), saved.getPrescriptionCode() + " (" + drugIds.size() + " thuốc)");
        return saved;
    }

    @Transactional
    public void deletePrescription(Long id, String username) {
        Prescription p = prescriptionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn thuốc ID=" + id));
        String code = p.getPrescriptionCode();
        prescriptionRepository.delete(p);
        auditLogService.log(username, "DELETE_DEMO_PRESCRIPTION", "Prescription#" + id, code);
    }
}
