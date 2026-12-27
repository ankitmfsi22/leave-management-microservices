package com.mindfire.leavemanagement.employeeservice.service.impl;

import static com.mindfire.leavemanagement.employeeservice.support.TestDataFactory.department;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mindfire.leavemanagement.employeeservice.dto.request.DepartmentRequest;
import com.mindfire.leavemanagement.employeeservice.dto.response.DepartmentResponse;
import com.mindfire.leavemanagement.employeeservice.entity.Department;
import com.mindfire.leavemanagement.employeeservice.exception.ConflictException;
import com.mindfire.leavemanagement.employeeservice.exception.DuplicateResourceException;
import com.mindfire.leavemanagement.employeeservice.mapper.DepartmentMapper;
import com.mindfire.leavemanagement.employeeservice.repository.DepartmentRepository;
import com.mindfire.leavemanagement.employeeservice.repository.EmployeeRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceImplTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Spy
    private DepartmentMapper departmentMapper = new DepartmentMapper();

    @InjectMocks
    private DepartmentServiceImpl departmentService;

    @Test
    void createDepartmentSavesTrimmedName() {
        when(departmentRepository.existsByNameIgnoreCase("Finance")).thenReturn(false);
        when(departmentRepository.save(any(Department.class))).thenAnswer(invocation -> {
            Department saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 3L);
            return saved;
        });

        DepartmentResponse response = departmentService.createDepartment(new DepartmentRequest(" Finance ", null));

        assertThat(response.id()).isEqualTo(3L);
        assertThat(response.name()).isEqualTo("Finance");
    }

    @Test
    void createDepartmentRejectsDuplicateName() {
        when(departmentRepository.existsByNameIgnoreCase("Finance")).thenReturn(true);

        assertThatThrownBy(() -> departmentService.createDepartment(new DepartmentRequest("Finance", null)))
                .isInstanceOf(DuplicateResourceException.class);
        verify(departmentRepository, never()).save(any(Department.class));
    }

    @Test
    void deleteDepartmentRejectsDepartmentWithEmployees() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department(1L, "Engineering")));
        when(employeeRepository.existsByDepartmentId(1L)).thenReturn(true);

        assertThatThrownBy(() -> departmentService.deleteDepartment(1L)).isInstanceOf(ConflictException.class);
        verify(departmentRepository, never()).delete(any(Department.class));
    }
}
