package feveid.department.controller;

import feveid.department.dto.DepartmentOverviewResponse;
import feveid.department.dto.DepartmentRequest;
import feveid.department.dto.DepartmentResponse;
import feveid.department.service.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
@RequiredArgsConstructor
@Tag(name = "Department", description = "Các ban trong CLB ")
public class DepartmentController {

    private final DepartmentService departmentService;

    @GetMapping
    @Operation(summary = "Danh sách ban", description = "Công khai, không cần đăng nhập")
    public ResponseEntity<List<DepartmentResponse>> getDepartments() {
        return ResponseEntity.ok(departmentService.getDepartments());
    }

    // Đường dẫn cố định "/overview" được Spring ưu tiên hơn "/{id}". SecurityConfig mở GET /api/departments/*
    // cho khách, nhưng @PreAuthorize vẫn chặn ở tầng method
    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
    @Operation(summary = "Tổng quan các ban", description = "Theo tên; kèm số thành viên hiện tại và trưởng ban")
    public ResponseEntity<List<DepartmentOverviewResponse>> getOverview() {
        return ResponseEntity.ok(departmentService.getOverview());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Xem thông tin ban" , description = "Công khai, không cần đăng nhập")
    public ResponseEntity<DepartmentResponse> getDepartmentById(@PathVariable Long id){
        return ResponseEntity.ok(departmentService.getDepartmentById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('PRESIDENT')")
    @Operation(summary = "Tạo ban mới")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody DepartmentRequest request){
        return new ResponseEntity<>(departmentService.createDepartment(request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PRESIDENT')")
    @Operation(summary = "Sửa thông tin ban")
    public ResponseEntity<DepartmentResponse> updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request){
        return ResponseEntity.ok(departmentService.updateDepartment(id, request));
    }
}

