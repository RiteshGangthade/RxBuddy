package com.rxbuddy.billing;

import com.rxbuddy.platform.tenant.Tenant;
import com.rxbuddy.platform.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillPdfService {

    private final BillRepository billRepository;
    private final TenantRepository tenantRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Generates a text-based receipt (thermal printer friendly).
     * PDF generation via iText can be added later; this provides a working receipt now.
     */
    public byte[] generateReceipt(Long billId, Long tenantId) {
        Bill bill = billRepository.findByIdWithItemsAndPayments(billId, tenantId)
                .orElseThrow(() -> new RuntimeException("Bill not found: " + billId));

        Tenant tenant = tenantRepository.findById(tenantId).orElse(null);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintWriter pw = new PrintWriter(baos);

        int width = 48; // characters wide (standard thermal)
        String line = "=".repeat(width);
        String dottedLine = "-".repeat(width);

        // Header
        pw.println(center(tenant != null ? tenant.getName() : "Pharmacy", width));
        if (tenant != null && tenant.getAddressLine() != null) {
            pw.println(center(tenant.getAddressLine(), width));
            pw.println(center(String.format("%s, %s - %s",
                    tenant.getCity() != null ? tenant.getCity() : "",
                    tenant.getState() != null ? tenant.getState() : "",
                    tenant.getPincode() != null ? tenant.getPincode() : ""), width));
        }
        if (tenant != null && tenant.getPhone() != null) {
            pw.println(center("Ph: " + tenant.getPhone(), width));
        }
        if (tenant != null && tenant.getGstin() != null) {
            pw.println(center("GSTIN: " + tenant.getGstin(), width));
        }
        if (tenant != null && tenant.getDrugLicenseNo() != null) {
            pw.println(center("DL No: " + tenant.getDrugLicenseNo(), width));
        }
        pw.println(line);

        // Bill info
        pw.println("Bill No: " + bill.getBillNumber());
        pw.println("Date: " + bill.getBillDate().format(DATE_FMT));
        pw.println(dottedLine);

        // Items header
        pw.printf("%-20s %4s %8s %8s%n", "Item", "Qty", "Rate", "Amount");
        pw.println(dottedLine);

        // Items
        for (BillItem item : bill.getItems()) {
            String name = item.getProductName();
            if (name.length() > 20) name = name.substring(0, 18) + "..";
            pw.printf("%-20s %4d %8s %8s%n",
                    name,
                    item.getQuantity(),
                    formatMoney(item.getUnitPrice()),
                    formatMoney(item.getTotalAmount()));

            if (item.getDiscountPercentage() != null && item.getDiscountPercentage().compareTo(BigDecimal.ZERO) > 0) {
                pw.printf("  Disc: %s%%  -%s%n",
                        item.getDiscountPercentage().stripTrailingZeros().toPlainString(),
                        formatMoney(item.getDiscountAmount()));
            }
            if (item.getTaxPercentage() != null && item.getTaxPercentage().compareTo(BigDecimal.ZERO) > 0) {
                pw.printf("  GST: %s%%  +%s%n",
                        item.getTaxPercentage().stripTrailingZeros().toPlainString(),
                        formatMoney(item.getTaxAmount()));
            }
        }

        pw.println(dottedLine);

        // Totals
        pw.printf("%30s %8s%n", "Subtotal:", formatMoney(bill.getSubtotal()));
        if (bill.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
            pw.printf("%30s -%7s%n", "Discount:", formatMoney(bill.getDiscountAmount()));
        }
        if (bill.getCgstAmount().compareTo(BigDecimal.ZERO) > 0) {
            pw.printf("%30s %8s%n", "CGST:", formatMoney(bill.getCgstAmount()));
        }
        if (bill.getSgstAmount().compareTo(BigDecimal.ZERO) > 0) {
            pw.printf("%30s %8s%n", "SGST:", formatMoney(bill.getSgstAmount()));
        }
        if (bill.getRoundOff().compareTo(BigDecimal.ZERO) != 0) {
            pw.printf("%30s %8s%n", "Round Off:", formatMoney(bill.getRoundOff()));
        }
        pw.println(line);
        pw.printf("%30s %8s%n", "TOTAL:", formatMoney(bill.getTotalAmount()));
        pw.println(line);

        // Payments
        if (!bill.getPayments().isEmpty()) {
            pw.println("Payments:");
            for (BillPayment payment : bill.getPayments()) {
                pw.printf("  %-10s %s%n", payment.getPaymentMode(), formatMoney(payment.getAmount()));
            }
            if (bill.getBalanceAmount().compareTo(BigDecimal.ZERO) > 0) {
                pw.printf("%30s %8s%n", "Balance Due:", formatMoney(bill.getBalanceAmount()));
            }
        }

        pw.println(dottedLine);
        pw.println(center("Thank you for your purchase!", width));
        pw.println(center("Get well soon!", width));
        pw.println();

        pw.flush();
        return baos.toByteArray();
    }

    private String center(String text, int width) {
        if (text.length() >= width) return text;
        int padding = (width - text.length()) / 2;
        return " ".repeat(padding) + text;
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) return "0.00";
        return amount.setScale(2).toPlainString();
    }
}
