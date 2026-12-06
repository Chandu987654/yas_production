
package com.yas.inventory.service;

import com.yas.commonlibrary.exception.BadRequestException;
import com.yas.inventory.constants.ApiConstant;
import com.yas.inventory.model.Stock;
import com.yas.inventory.repository.StockRepository;
import com.yas.inventory.viewmodel.stock.StockQuantityVm;
import com.yas.inventory.viewmodel.stock.StockQuantityUpdateVm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.anyList;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {

    @Mock
    private StockRepository stockRepository;

    @Mock
    private StockHistoryService stockHistoryService;

    @Mock
    private ProductService productService;

    @InjectMocks
    private StockService stockService;

    private Stock stock;

    @BeforeEach
    void setUp() {
        stock = Stock.builder()
                .id(101L)
                .quantity(10L)
                .build();
    }

    // Test 1: Positive adjustment should increase stock from 10 to 15
    @Test
    void shouldUpdateStockForPositiveAdjustment() {

        StockQuantityVm adjustment =
                new StockQuantityVm(101L, 5L, "Adding new stock");

        StockQuantityUpdateVm request =
                new StockQuantityUpdateVm(List.of(adjustment));

        when(stockRepository.findAllById(anyList()))
                .thenReturn(List.of(stock));

        stockService.updateProductQuantityInStock(request);

        // Verify actual stock quantity
        assertEquals(15L, stock.getQuantity());

        // Verify dependent service calls
        verify(stockRepository).saveAll(anyList());
        verify(stockHistoryService).createStockHistories(anyList(), anyList());
        verify(productService).updateProductQuantity(anyList());
    }

    // Test 2: Stock should become exactly zero
    @Test
    void shouldAllowStockToBecomeZero() {

        StockQuantityVm adjustment =
                new StockQuantityVm(101L, -10L, "Removing available stock");

        StockQuantityUpdateVm request =
                new StockQuantityUpdateVm(List.of(adjustment));

        when(stockRepository.findAllById(anyList()))
                .thenReturn(List.of(stock));

        stockService.updateProductQuantityInStock(request);

        // Verify actual stock quantity
        assertEquals(0L, stock.getQuantity());

        // Verify dependent service calls
        verify(stockRepository).saveAll(anyList());
        verify(stockHistoryService).createStockHistories(anyList(), anyList());
        verify(productService).updateProductQuantity(anyList());
    }

    // Test 3: Negative final stock should throw BadRequestException
    @Test
    void shouldThrowExceptionWhenAdjustmentExceedsAvailableStock() {

        StockQuantityVm adjustment =
                new StockQuantityVm(101L, -50L, "Removing excess stock");

        StockQuantityUpdateVm request =
                new StockQuantityUpdateVm(List.of(adjustment));

        when(stockRepository.findAllById(anyList()))
                .thenReturn(List.of(stock));

        // Verify expected exception
        BadRequestException ex = assertThrows(
                BadRequestException.class,
                () -> stockService.updateProductQuantityInStock(request)
        );

        // Verify exception message
        assertEquals(
                "Invalid adjusted quantity make a negative quantity",
                ex.getMessage()
        );

        // Verify stock quantity remains unchanged
        assertEquals(10L, stock.getQuantity());

        // Verify no persistence or downstream updates happen
        verify(stockRepository, never()).saveAll(anyList());
        verify(stockHistoryService, never()).createStockHistories(anyList(), anyList());
        verify(productService, never()).updateProductQuantity(anyList());
    }
}
