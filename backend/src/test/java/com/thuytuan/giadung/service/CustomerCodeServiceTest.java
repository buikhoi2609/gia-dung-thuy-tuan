package com.thuytuan.giadung.service;

import com.thuytuan.giadung.repository.KhachHangRepository;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class CustomerCodeServiceTest {
    @Test
    void generatedCustomerIdHasKhPrefixAndExactlySixDigits() {
        var repository = mock(KhachHangRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        String code = new CustomerCodeService(repository).nextCode();
        assertTrue(code.matches("KH[0-9]{6}"), code);
        verify(repository).existsById(code);
    }

    @Test
    void collisionsAreRetriedUntilAnUnusedCustomerCodeIsFound() {
        var repository = mock(KhachHangRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        when(repository.existsById(anyString())).thenReturn(true, false);
        String code = new CustomerCodeService(repository).nextCode();
        assertTrue(code.matches("KH[0-9]{6}"));
        verify(repository, times(2)).existsById(anyString());
    }

    @Test
    void generatorFailsWithoutSilentlyReusingCustomerIdWhenAllAttemptsCollide() {
        var repository = mock(KhachHangRepository.class, withSettings().mockMaker(MockMakers.PROXY));
        when(repository.existsById(anyString())).thenReturn(true);
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
            () -> new CustomerCodeService(repository).nextCode());
        verify(repository, times(100)).existsById(anyString());
    }
}
