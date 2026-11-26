package com.lms.service;

import com.lms.dto.CreateDepartmentRequest;
import com.lms.dto.CreateDesignationRequest;
import com.lms.dto.DepartmentResponse;
import com.lms.dto.DesignationResponse;
import com.lms.entity.Department;
import com.lms.entity.Designation;
import com.lms.exception.DuplicateResourceException;
import com.lms.exception.ResourceNotFoundException;
import com.lms.repository.DepartmentRepository;
import com.lms.repository.DesignationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;

    public DepartmentService(DepartmentRepository departmentRepository, DesignationRepository designationRepository) {
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
    }

    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        if (departmentRepository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException("Department with name '" + request.getName() + "' already exists");
        }
        if (departmentRepository.existsByCodeIgnoreCase(request.getCode())) {
            throw new DuplicateResourceException("Department with code '" + request.getCode() + "' already exists");
        }

        Department department = Department.builder()
                .name(request.getName().trim())
                .code(request.getCode().trim().toUpperCase())
                .description(request.getDescription())
                .isActive(true)
                .build();

        Department saved = departmentRepository.save(department);
        return mapToDepartmentResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> getAllDepartments() {
        List<Department> departments = departmentRepository.findAll();
        List<DepartmentResponse> responses = new ArrayList<>();
        for (Department dept : departments) {
            responses.add(mapToDepartmentResponse(dept));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public Department getDepartmentEntityById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
    }

    public DesignationResponse addDesignation(Long departmentId, CreateDesignationRequest request) {
        Department department = getDepartmentEntityById(departmentId);

        Designation designation = Designation.builder()
                .title(request.getTitle().trim())
                .department(department)
                .isActive(true)
                .build();

        Designation saved = designationRepository.save(designation);
        return mapToDesignationResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DesignationResponse> getDesignationsByDepartment(Long departmentId) {
        getDepartmentEntityById(departmentId);
        List<Designation> designations = designationRepository.findByDepartmentId(departmentId);
        List<DesignationResponse> responses = new ArrayList<>();
        for (Designation desig : designations) {
            responses.add(mapToDesignationResponse(desig));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public Designation getDesignationEntityById(Long id) {
        return designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation not found with id: " + id));
    }

    private DepartmentResponse mapToDepartmentResponse(Department dept) {
        return DepartmentResponse.builder()
                .id(dept.getId())
                .name(dept.getName())
                .code(dept.getCode())
                .description(dept.getDescription())
                .isActive(dept.getIsActive())
                .createdAt(dept.getCreatedAt())
                .build();
    }

    private DesignationResponse mapToDesignationResponse(Designation desig) {
        return DesignationResponse.builder()
                .id(desig.getId())
                .title(desig.getTitle())
                .departmentId(desig.getDepartment() != null ? desig.getDepartment().getId() : null)
                .departmentName(desig.getDepartment() != null ? desig.getDepartment().getName() : null)
                .isActive(desig.getIsActive())
                .build();
    }
}

