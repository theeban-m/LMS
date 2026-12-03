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
import java.util.Optional;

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

        Department department = new Department();
        department.setName(request.getName().trim());
        department.setCode(request.getCode().trim().toUpperCase());
        department.setDescription(request.getDescription());
        department.setIsActive(true);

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
        Optional<Department> optionalDepartment = departmentRepository.findById(id);
        if (optionalDepartment.isEmpty()) {
            throw new ResourceNotFoundException("Department not found with id: " + id);
        }
        return optionalDepartment.get();
    }

    public DesignationResponse addDesignation(Long departmentId, CreateDesignationRequest request) {
        Department department = getDepartmentEntityById(departmentId);

        Designation designation = new Designation();
        designation.setTitle(request.getTitle().trim());
        designation.setDepartment(department);
        designation.setIsActive(true);

        Designation saved = designationRepository.save(designation);
        return mapToDesignationResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DesignationResponse> getDesignationsByDepartment(Long departmentId) {
        // Verify department exists before fetching designations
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
        Optional<Designation> optionalDesignation = designationRepository.findById(id);
        if (optionalDesignation.isEmpty()) {
            throw new ResourceNotFoundException("Designation not found with id: " + id);
        }
        return optionalDesignation.get();
    }

    public DepartmentResponse updateDepartment(Long id, CreateDepartmentRequest request) {
        Department department = getDepartmentEntityById(id);

        if (!department.getName().equalsIgnoreCase(request.getName()) &&
                departmentRepository.existsByNameIgnoreCase(request.getName())) {
            throw new DuplicateResourceException("Department with name '" + request.getName() + "' already exists");
        }
        if (!department.getCode().equalsIgnoreCase(request.getCode()) &&
                departmentRepository.existsByCodeIgnoreCase(request.getCode())) {
            throw new DuplicateResourceException("Department with code '" + request.getCode() + "' already exists");
        }

        department.setName(request.getName().trim());
        department.setCode(request.getCode().trim().toUpperCase());
        department.setDescription(request.getDescription());

        Department updated = departmentRepository.save(department);
        return mapToDepartmentResponse(updated);
    }

    private DepartmentResponse mapToDepartmentResponse(Department dept) {
        DepartmentResponse response = new DepartmentResponse();
        response.setId(dept.getId());
        response.setName(dept.getName());
        response.setCode(dept.getCode());
        response.setDescription(dept.getDescription());
        response.setIsActive(dept.getIsActive());
        response.setCreatedAt(dept.getCreatedAt());
        return response;
    }

    public void deleteDepartment(Long id) {
        Department department = getDepartmentEntityById(id);
        departmentRepository.delete(department);
    }


    public DesignationResponse updateDesignation(Long id, CreateDesignationRequest request) {
        Designation designation = getDesignationEntityById(id);
        designation.setTitle(request.getTitle().trim());
        Designation updated = designationRepository.save(designation);
        return mapToDesignationResponse(updated);
    }

    public void deleteDesignation(Long id) {
        Designation designation = getDesignationEntityById(id);
        designationRepository.delete(designation);
    }




    private DesignationResponse mapToDesignationResponse(Designation desig) {
        DesignationResponse response = new DesignationResponse();
        response.setId(desig.getId());
        response.setTitle(desig.getTitle());
        response.setIsActive(desig.getIsActive());

        if (desig.getDepartment() != null) {
            response.setDepartmentId(desig.getDepartment().getId());
            response.setDepartmentName(desig.getDepartment().getName());
        }
        return response;
    }
}
