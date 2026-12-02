package com.hospital.controller;

import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.hospital.service.HospitalService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
public class WebHospitalController {

    private final PatientRepository patientRepository;
    private final AdmissionRepository admissionRepository;
    private final DrugRepository drugRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final DrugInteractionSignalRepository interactionSignalRepository;
    private final HospitalService hospitalService;

    public WebHospitalController(
            PatientRepository patientRepository,
            AdmissionRepository admissionRepository,
            DrugRepository drugRepository,
            PrescriptionRepository prescriptionRepository,
            DrugInteractionSignalRepository interactionSignalRepository,
            HospitalService hospitalService) {
        this.patientRepository = patientRepository;
        this.admissionRepository = admissionRepository;
        this.drugRepository = drugRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.interactionSignalRepository = interactionSignalRepository;
        this.hospitalService = hospitalService;
    }

    // =========================================================================
    // 1. QUẢN LÝ BỆNH NHÂN (Danh sách 5 cột + Tìm kiếm + Thêm/Sửa/Xóa)
    // =========================================================================
    @GetMapping("/patients")
    public String patients(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("activePage", "patients");
        model.addAttribute("q", q);
        model.addAttribute("patients", patientRepository.searchAll(q.trim()));
        return "hospital/patients";
    }

    @GetMapping("/patients/new")
    public String newPatientForm(Model model) {
        model.addAttribute("activePage", "patients");
        model.addAttribute("patient", new Patient());
        model.addAttribute("isEdit", false);
        return "hospital/patient_form";
    }

    @GetMapping("/patients/{id}/edit")
    public String editPatientForm(@PathVariable Long id, Model model) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bệnh nhân ID=" + id));
        model.addAttribute("activePage", "patients");
        model.addAttribute("patient", patient);
        model.addAttribute("isEdit", true);
        return "hospital/patient_form";
    }

    @PostMapping({"/patients", "/patients/save"})
    public String savePatient(
            @RequestParam(required = false) Long id,
            @RequestParam String patientCode,
            @RequestParam String fullName,
            @RequestParam String gender,
            @RequestParam(required = false) String dateOfBirth,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String address,
            Authentication auth,
            RedirectAttributes ra) {
        Patient p = (id != null)
                ? patientRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bệnh nhân ID=" + id))
                : new Patient();
        p.setPatientCode(patientCode.trim());
        p.setFullName(fullName.trim());
        p.setGender(gender);
        if (dateOfBirth != null && !dateOfBirth.isBlank()) {
            p.setDateOfBirth(LocalDate.parse(dateOfBirth));
        } else {
            p.setDateOfBirth(null);
        }
        p.setPhone(phone != null ? phone.trim() : null);
        p.setAddress(address != null ? address.trim() : null);
        hospitalService.savePatient(p, auth.getName());
        ra.addFlashAttribute("successMessage", (id != null ? "Đã cập nhật" : "Đã thêm") + " bệnh nhân minh họa " + fullName);
        return "redirect:/patients";
    }

    @PostMapping("/patients/{id}/delete")
    public String deletePatient(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        hospitalService.deletePatient(id, auth.getName());
        ra.addFlashAttribute("successMessage", "Đã xóa bệnh nhân minh họa.");
        return "redirect:/patients";
    }

    // =========================================================================
    // 2. QUẢN LÝ THUỐC (Danh sách 5 cột + Tìm kiếm + Thêm/Sửa/Xóa)
    // =========================================================================
    @GetMapping("/drugs")
    public String drugs(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("activePage", "drugs");
        model.addAttribute("q", q);
        model.addAttribute("drugs", drugRepository.searchList(q.trim()));
        return "hospital/drugs";
    }

    @GetMapping("/drugs/new")
    public String newDrugForm(Model model) {
        model.addAttribute("activePage", "drugs");
        model.addAttribute("drug", new Drug());
        model.addAttribute("isEdit", false);
        return "hospital/drug_form";
    }

    @GetMapping("/drugs/{id}/edit")
    public String editDrugForm(@PathVariable Long id, Model model) {
        Drug drug = drugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thuốc ID=" + id));
        model.addAttribute("activePage", "drugs");
        model.addAttribute("drug", drug);
        model.addAttribute("isEdit", true);
        model.addAttribute("signals", interactionSignalRepository.findSignalsForDrug(drug.getGenericName()));
        return "hospital/drug_form";
    }

    @PostMapping({"/drugs", "/drugs/save"})
    public String saveDrug(
            @RequestParam(required = false) Long id,
            @RequestParam String drugCode,
            @RequestParam String drugName,
            @RequestParam String genericName,
            @RequestParam(defaultValue = "MAIN") String drugType,
            @RequestParam(required = false) String route,
            @RequestParam(required = false) String unit,
            @RequestParam(required = false) String description,
            Authentication auth,
            RedirectAttributes ra) {
        Drug d = (id != null)
                ? drugRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thuốc ID=" + id))
                : new Drug();
        d.setDrugCode(drugCode.trim());
        d.setDrugName(drugName.trim());
        d.setGenericName(genericName.trim().toUpperCase());
        d.setDrugType(drugType);
        d.setRoute(route != null ? route.trim() : null);
        d.setUnit(unit != null ? unit.trim() : null);
        d.setDescription(description);
        hospitalService.saveDrug(d, auth.getName());
        ra.addFlashAttribute("successMessage", (id != null ? "Đã cập nhật" : "Đã thêm") + " thuốc " + drugName);
        return "redirect:/drugs";
    }

    @PostMapping("/drugs/{id}/delete")
    public String deleteDrug(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        try {
            hospitalService.deleteDrug(id, auth.getName());
            ra.addFlashAttribute("successMessage", "Đã xóa thuốc khỏi danh mục.");
        } catch (Exception ex) {
            ra.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/drugs";
    }

    // =========================================================================
    // 3. HỒ SƠ ĐIỀU TRỊ (Danh sách 5 cột + Tìm kiếm + Thêm/Sửa/Xóa)
    // =========================================================================
    @GetMapping("/admissions")
    public String admissions(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("activePage", "admissions");
        model.addAttribute("q", q);
        model.addAttribute("admissions", admissionRepository.searchWithPatient(q.trim()));
        return "hospital/admissions";
    }

    @GetMapping("/admissions/new")
    public String newAdmissionForm(Model model) {
        model.addAttribute("activePage", "admissions");
        model.addAttribute("admission", new Admission());
        model.addAttribute("patients", patientRepository.findAll());
        model.addAttribute("isEdit", false);
        return "hospital/admission_form";
    }

    @GetMapping("/admissions/{id}/edit")
    public String editAdmissionForm(@PathVariable Long id, Model model) {
        Admission admission = admissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đợt điều trị ID=" + id));
        model.addAttribute("activePage", "admissions");
        model.addAttribute("admission", admission);
        model.addAttribute("patients", patientRepository.findAll());
        model.addAttribute("isEdit", true);
        return "hospital/admission_form";
    }

    @PostMapping({"/admissions", "/admissions/save"})
    public String saveAdmission(
            @RequestParam(required = false) Long id,
            @RequestParam Long patientId,
            @RequestParam String admissionCode,
            @RequestParam String department,
            @RequestParam(defaultValue = "ACTIVE") String status,
            @RequestParam(required = false) String notes,
            Authentication auth,
            RedirectAttributes ra) {
        hospitalService.saveAdmission(id, patientId, admissionCode.trim(), department.trim(), status, notes, auth.getName());
        ra.addFlashAttribute("successMessage", (id != null ? "Đã cập nhật" : "Đã tạo") + " hồ sơ đợt điều trị " + admissionCode);
        return "redirect:/admissions";
    }

    @PostMapping("/admissions/{id}/delete")
    public String deleteAdmission(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        hospitalService.deleteAdmission(id, auth.getName());
        ra.addFlashAttribute("successMessage", "Đã xóa hồ sơ đợt điều trị.");
        return "redirect:/admissions";
    }

    // =========================================================================
    // 4. ĐƠN THUỐC MINH HỌA (Danh sách 5 cột + Tìm kiếm + Thêm/Sửa/Xóa)
    // =========================================================================
    @GetMapping("/prescriptions")
    public String prescriptions(@RequestParam(defaultValue = "") String q, Model model) {
        model.addAttribute("activePage", "prescriptions");
        model.addAttribute("q", q);
        model.addAttribute("prescriptions", prescriptionRepository.searchWithDetails(q.trim()));
        return "hospital/prescriptions";
    }

    @GetMapping("/prescriptions/new")
    public String newPrescriptionForm(Model model) {
        model.addAttribute("activePage", "prescriptions");
        model.addAttribute("prescription", new Prescription());
        model.addAttribute("admissions", admissionRepository.findAllWithPatient());
        model.addAttribute("drugs", drugRepository.findByActiveTrueOrderByDrugNameAsc());
        model.addAttribute("selectedDrugIds", List.of());
        model.addAttribute("isEdit", false);
        return "hospital/prescription_form";
    }

    @GetMapping("/prescriptions/{id}/edit")
    public String editPrescriptionForm(@PathVariable Long id, Model model) {
        Prescription prescription = prescriptionRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn thuốc ID=" + id));
        model.addAttribute("activePage", "prescriptions");
        model.addAttribute("prescription", prescription);
        model.addAttribute("admissions", admissionRepository.findAllWithPatient());
        model.addAttribute("drugs", drugRepository.findByActiveTrueOrderByDrugNameAsc());
        model.addAttribute("selectedDrugIds", prescription.getDetails().stream().map(d -> d.getDrug().getId()).toList());
        model.addAttribute("isEdit", true);
        return "hospital/prescription_form";
    }

    @PostMapping({"/prescriptions", "/prescriptions/save"})
    public String savePrescription(
            @RequestParam(required = false) Long id,
            @RequestParam Long admissionId,
            @RequestParam List<Long> drugIds,
            @RequestParam(defaultValue = "SAVED") String status,
            @RequestParam(required = false) String notes,
            Authentication auth,
            RedirectAttributes ra) {
        hospitalService.savePrescription(id, admissionId, drugIds, status, notes, auth.getName());
        ra.addFlashAttribute("successMessage", (id != null ? "Đã cập nhật" : "Đã lưu") + " đơn thuốc minh họa.");
        return "redirect:/prescriptions";
    }

    @PostMapping("/prescriptions/{id}/delete")
    public String deletePrescription(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        hospitalService.deletePrescription(id, auth.getName());
        ra.addFlashAttribute("successMessage", "Đã xóa đơn thuốc minh họa.");
        return "redirect:/prescriptions";
    }
}
