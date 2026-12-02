package com.thuytuan.giadung.config;

import com.thuytuan.giadung.repository.*;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class DataSeederTest {
    @Test
    void startsWithCustomCategoriesAndEmptyProductTable() throws Exception {
        var users = mock(TaiKhoanRepository.class);
        var staff = mock(NhanVienRepository.class);
        var customers = mock(KhachHangRepository.class);
        var categories = mock(DanhMucRepository.class);
        var suppliers = mock(NhaCungCapRepository.class);
        var products = mock(SanPhamRepository.class);
        when(users.count()).thenReturn(1L);
        when(staff.count()).thenReturn(1L);
        when(customers.count()).thenReturn(1L);
        when(categories.count()).thenReturn(1L);
        when(suppliers.count()).thenReturn(1L);

        new DataSeeder().seed(users, staff, customers, categories, suppliers, products, null).run();

        verify(products, never()).save(any());
        verify(categories, never()).save(any());
    }
}
