package com.ultrakey.invoice.service;

import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class CalculationService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public record LineInput(
            BigDecimal quantity,
            BigDecimal rate,
            BigDecimal adjustmentPercent,
            boolean taxable
    ) {}

    public record Totals(
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal tax,
            BigDecimal total
    ) {}

    public Totals calculate(
            List<LineInput> lines,
            BigDecimal discountPercent,
            BigDecimal taxRate,
            boolean taxInclusive) {

        validatePercent(discountPercent, "Discount");
        validatePercent(taxRate, "Tax");

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;

        for (LineInput line : lines) {

            if (line.quantity() == null || line.rate() == null
                    || line.adjustmentPercent() == null
                    || line.quantity().signum() <= 0
                    || line.rate().signum() < 0) {
                throw new IllegalArgumentException("Invalid line item.");
            }

            if (line.adjustmentPercent().compareTo(HUNDRED.negate()) < 0
                    || line.adjustmentPercent().compareTo(HUNDRED) > 0) {
                throw new IllegalArgumentException("Invalid adjustment.");
            }

            BigDecimal amount = money(
                    line.quantity().multiply(line.rate())
                    .multiply(BigDecimal.ONE.add(
                            line.adjustmentPercent().movePointLeft(2))));

            BigDecimal lineDiscount = money(
                    amount.multiply(discountPercent.movePointLeft(2)));

            BigDecimal net = amount.subtract(lineDiscount);
            BigDecimal lineTax = BigDecimal.ZERO;

            if (line.taxable()) {
                if (taxInclusive) {
                    lineTax = net.multiply(taxRate)
                            .divide(HUNDRED.add(taxRate),
                                    2, RoundingMode.HALF_UP);
                } else {
                    lineTax = money(net.multiply(taxRate.movePointLeft(2)));
                }
            }

            subtotal = subtotal.add(amount);
            discount = discount.add(lineDiscount);
            tax = tax.add(lineTax);
            total = total.add(taxInclusive ? net : net.add(lineTax));
        }

        return new Totals(
                money(subtotal),
                money(discount),
                money(tax),
                money(total));
    }

    private void validatePercent(BigDecimal value, String name) {
        if (value == null || value.signum() < 0
                || value.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException(name + " must be 0 to 100.");
        }
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
