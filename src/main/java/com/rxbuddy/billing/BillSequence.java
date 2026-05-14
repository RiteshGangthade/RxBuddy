package com.rxbuddy.billing;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "bill_sequences", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"tenant_id", "store_id", "financial_year"})
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillSequence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "store_id")
    private Long storeId;

    @Column(name = "current_sequence")
    @Builder.Default
    private Long currentSequence = 0L;

    @Column(name = "prefix", length = 20)
    @Builder.Default
    private String prefix = "INV";

    @Column(name = "financial_year", length = 10)
    private String financialYear;
}
