package com.ultrakey.invoice.controller;
import com.ultrakey.invoice.service.BusinessSettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import java.time.*;
@ControllerAdvice(assignableTypes=FinanceController.class) @RequiredArgsConstructor
public class FinancialYearAdvice {
 private final BusinessSettingsService settings;
 @ModelAttribute public void year(Model model){LocalDate now=LocalDate.now(ZoneId.of("Asia/Kolkata"));LocalDate start=LocalDate.of(now.getYear(),settings.get().getFinancialYearStartMonth(),1);if(now.isBefore(start))start=start.minusYears(1);model.addAttribute("fyStart",start);model.addAttribute("fyEnd",start.plusYears(1).minusDays(1));model.addAttribute("prevFyStart",start.minusYears(1));model.addAttribute("prevFyEnd",start.minusDays(1));}
}
