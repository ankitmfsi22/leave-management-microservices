package com.mindfire.leavemanagement.employeeservice.service.impl;

import com.mindfire.leavemanagement.employeeservice.dto.request.DepartmentRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.DepartmentResponse;
import com.mindfire.leavemanagement.employeeservice.dto.response.PageResponse;
import com.mindfire.leavemanagement.employeeservice.entity.Department;
import com.mindfire.leavemanagement.employeeservice.exception.ConflictException;
import com.mindfire.leavemanagement.employeeservice.exception.DuplicateResourceException;
import com.mindfire.leavemanagement.employeeservice.exception.ResourceNotFoundException;
import com.mindfire.leavemanagement.employeeservice.mapper.DepartmentMapper;
import com.mindfire.leavemanagement.employeeservice.repository.DepartmentRepository;
import com.mindfire.leavemanagement.employeeservice.repository.EmployeeRepository;
import com.mindfire.leavemanagement.employeeservice.service.DepartmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DepartmentServiceImpl implements DepartmentService {

    private static final Logger log = LoggerFactory.getLogger(DepartmentServiceImpl.class);
    private static final String RESOURCE = "Department";

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentMapper departmentMapper;

    public DepartmentServiceImpl(
            DepartmentRepository departmentRepository,
            EmployeeRepository employeeRepository,
            DepartmentMapper departmentMapper) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.departmentMapper = departmentMapper;
    }

    @Override
    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        String name = request.name().trim();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException(RESOURCE, "name", name);
        }
        Department saved = departmentRepository.save(departmentMapper.toEntity(request));
        log.info("Created department id={}", saved.getId());
        return departmentMapper.toResponse(saved);
    }

    @Override
    public DepartmentResponse getDepartment(Long id) {
        return departmentMapper.toResponse(findDepartment(id));
    }

    @Override
    public PageResponse<DepartmentResponse> getDepartments(Pageable pageable) {
        return PageResponse.from(departmentRepository.findAll(pageable).map(departmentMapper::toResponse));
    }

    @Override
    @Transactional
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest request) {
        Department department = findDepartment(id);
        String name = request.name().trim();
        if (departmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new DuplicateResourceException(RESOURCE, "name", name);
        }
        departmentMapper.updateEntity(department, request);
        Department saved = departmentRepository.saveAndFlush(department);
        log.info("Updated department id={}", id);
        return departmentMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteDepartment(Long id) {
        Department department = findDepartment(id);
        if (employeeRepository.existsByDepartmentId(id)) {
            throw new ConflictException("Department %d cannot be deleted because it has employees".formatted(id));
        }
        departmentRepository.delete(department);
        log.info("Deleted department id={}", id);
    }

    private Department findDepartment(Long id) {
        return departmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }
}
