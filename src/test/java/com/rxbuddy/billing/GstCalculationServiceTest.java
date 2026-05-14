package com.rxbuddy.billing;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("GST Calculation Service Tests")
class GstCalculationServiceTest {

    private GstCalculationService gstCalculationService;

    @BeforeEach
    void setUp() {
        gstCalculationService = new GstCalculationService();
    }

    @Test
    @DisplayName("Should calculate 18% GST correctly — CGST 9% + SGST 9%")
    void shouldCalculate18PercentGst() {
        BigDecimal taxable = new BigDecimal("1000.00");
        BigDecimal gstPct = new BigDecimal("18");

        GstCalculationService.GstBreakdown result = gstCalculationService.calculateGst(taxable, gstPct);

        assertEquals(new BigDecimal("180.00"), result.getTotalTax());
        assertEquals(new BigDecimal("9.00"), result.getCgstPercentage());
        assertEquals(new BigDecimal("9.00"), result.getSgstPercentage());
        assertEquals(new BigDecimal("90.00"), result.getCgstAmount());
        assertEquals(new BigDecimal("90.00"), result.getSgstAmount());
    }

    @Test
    @DisplayName("Should calculate 12% GST correctly")
    void shouldCalculate12PercentGst() {
        BigDecimal taxable = new BigDecimal("500.00");
        BigDecimal gstPct = new BigDecimal("12");

        GstCalculationService.GstBreakdown result = gstCalculationService.calculateGst(taxable, gstPct);

        assertEquals(new BigDecimal("60.00"), result.getTotalTax());
        assertEquals(new BigDecimal("6.00"), result.getCgstPercentage());
        assertEquals(new BigDecimal("30.00"), result.getCgstAmount());
        assertEquals(new BigDecimal("30.00"), result.getSgstAmount());
    }

    @Test
    @DisplayName("Should calculate 5% GST with proper rounding")
    void shouldCalculate5PercentGstWithRounding() {
        BigDecimal taxable = new BigDecimal("333.33");
        BigDecimal gstPct = new BigDecimal("5");

        GstCalculationService.GstBreakdown result = gstCalculationService.calculateGst(taxable, gstPct);

        assertEquals(new BigDecimal("16.67"), result.getTotalTax());
        assertEquals(new BigDecimal("2.50"), result.getCgstPercentage());
    }

    @Test
    @DisplayName("Should calculate 28% GST for luxury items")
    void shouldCalculate28PercentGst() {
        BigDecimal taxable = new BigDecimal("2000.00");
        BigDecimal gstPct = new BigDecimal("28");

        GstCalculationService.GstBreakdown result = gstCalculationService.calculateGst(taxable, gstPct);

        assertEquals(new BigDecimal("560.00"), result.getTotalTax());
        assertEquals(new BigDecimal("14.00"), result.getCgstPercentage());
        assertEquals(new BigDecimal("280.00"), result.getCgstAmount());
        assertEquals(new BigDecimal("280.00"), result.getSgstAmount());
    }

    @Test
    @DisplayName("Should return zero breakdown for 0% GST")
    void shouldReturnZeroForZeroGst() {
        BigDecimal taxable = new BigDecimal("1000.00");
        BigDecimal gstPct = BigDecimal.ZERO;

        GstCalculationService.GstBreakdown result = gstCalculationService.calculateGst(taxable, gstPct);

        assertEquals(BigDecimal.ZERO, result.getTotalTax());
        assertEquals(BigDecimal.ZERO, result.getCgstAmount());
        assertEquals(BigDecimal.ZERO, result.getSgstAmount());
    }

    @Test
    @DisplayName("Should return zero breakdown for null GST percentage")
    void shouldReturnZeroForNullGst() {
        BigDecimal taxable = new BigDecimal("1000.00");

        GstCalculationService.GstBreakdown result = gstCalculationService.calculateGst(taxable, null);

        assertEquals(BigDecimal.ZERO, result.getTotalTax());
        assertEquals(BigDecimal.ZERO, result.getCgstPercentage());
        assertEquals(BigDecimal.ZERO, result.getSgstPercentage());
    }

    @Test
    @DisplayName("Should CGST + SGST always equal total tax")
    void cgstPlusSgstShouldEqualTotal() {
        BigDecimal taxable = new BigDecimal("1999.99");
        BigDecimal gstPct = new BigDecimal("18");

        GstCalculationService.GstBreakdown result = gstCalculationService.calculateGst(taxable, gstPct);

        assertEquals(result.getTotalTax(), result.getCgstAmount().add(result.getSgstAmount()));
    }
}
