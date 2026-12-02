package com.thuytuan.giadung.config;

import com.thuytuan.giadung.repository.*;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import static org.mockito.Mockito.*;

class DataSeederTest {
    @Test
    void startsWithCustomCategoriesAndEmptyProductTable() throws Exception {
        var users = mock(TaiKhoanRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var staff = mock(NhanVienRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var customers = mock(KhachHangRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var categories = mock(DanhMucRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var suppliers = mock(NhaCungCapRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        var products = mock(SanPhamRepository.class, withSettings().mockMaker(MockMakers.PROXY));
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
