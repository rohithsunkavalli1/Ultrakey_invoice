package com.ultrakey.invoice.service;

import com.ultrakey.invoice.entity.BusinessSettings;
import com.ultrakey.invoice.repository.BusinessSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BusinessSettingsService {

    private final BusinessSettingsRepository repository;
    private final com.ultrakey.invoice.repository.BillingDocumentRepository documents;

    public BusinessSettings get() {
        return repository.findById(1L).orElseThrow();
    }

    @Transactional
    public void update(BusinessSettings input) {

        BusinessSettings s = repository.lockSettings().orElseThrow();

        s.setBusinessName(input.getBusinessName());
        s.setFinancialYearStartMonth(input.getFinancialYearStartMonth());
        s.setEmail(input.getEmail());
        s.setPhone(input.getPhone());
        s.setAddress(input.getAddress());
        s.setGstin(input.getGstin());
        s.setWebsite(input.getWebsite());
        s.setCurrency(input.getCurrency());
        s.setTaxName(input.getTaxName());
        s.setTaxRate(input.getTaxRate());
        s.setTaxInclusive(input.isTaxInclusive());
        s.setInvoicePrefix(input.getInvoicePrefix());
        s.setQuotationPrefix(input.getQuotationPrefix());
        s.setInvoiceDueDays(input.getInvoiceDueDays());
        s.setQuotationValidDays(input.getQuotationValidDays());
        s.setBankDetails(input.getBankDetails());
        s.setPaymentInstructions(input.getPaymentInstructions());
        s.setInvoiceTerms(input.getInvoiceTerms());
        s.setQuotationTerms(input.getQuotationTerms());
        s.setFooterText(input.getFooterText());
        s.setPdfTemplate(input.getPdfTemplate());
    }

    @Transactional
    public String nextInvoiceNumber() {
        BusinessSettings s = repository.lockSettings().orElseThrow();
        long number = Math.max(1L, s.getNextInvoiceNumber());
        String candidate;
        do {
            candidate = s.getInvoicePrefix() + String.format(java.util.Locale.ROOT, "%05d", number);
            number = Math.incrementExact(number);
        } while (documents.existsByNumber(candidate));
        s.setNextInvoiceNumber(number);
        return candidate;
    }

    @Transactional
    public String nextQuotationNumber() {
        BusinessSettings s = repository.lockSettings().orElseThrow();
        long number = Math.max(1L, s.getNextQuotationNumber());
        String candidate;
        do {
            candidate = s.getQuotationPrefix() + String.format(java.util.Locale.ROOT, "%05d", number);
            number = Math.incrementExact(number);
        } while (documents.existsByNumber(candidate));
        s.setNextQuotationNumber(number);
        return candidate;
    }
}
