package com.thuytuan.giadung.controller;

import com.thuytuan.giadung.entity.NhanVien;
import com.thuytuan.giadung.repository.NhanVienRepository;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class NhanVienControllerTest {
    private final NhanVienRepository employees =
        mock(NhanVienRepository.class, withSettings().mockMaker(MockMakers.PROXY));
    private final NhanVienController controller = new NhanVienController(employees);

    @Test
    void filtersEmployeeByStatusAndContact() {
        var active = employee("NV001", "Đang làm");
        var paused = employee("NV002", "Tạm nghỉ");
        var retired = employee("NV003", "Nghỉ hẳn");
        var legacy = employee("NV004", "Đã nghỉ");
        retired.setEmail("retired@example.com");
        retired.setDiaChi("Hà Nội");
        when(employees.findAll()).thenReturn(List.of(legacy, paused, retired, active));

        assertEquals(List.of(active), controller.all(null, "Đang làm"));
        assertEquals(List.of(paused), controller.all(null, "Tạm nghỉ"));
        assertEquals(List.of(retired, legacy), controller.all(null, "Nghỉ hẳn"));
        assertEquals(List.of(retired), controller.all("RETIRED@EXAMPLE.COM", "Nghỉ hẳn"));
        assertEquals("Nghỉ hẳn", legacy.getTrangThai());
        assertEquals("Hà Nội", retired.getDiaChi());
    }

    private NhanVien employee(String id, String status) {
        var employee = new NhanVien();
        employee.setMaNV(id);
        employee.setTrangThai(status);
        return employee;
    }
}
