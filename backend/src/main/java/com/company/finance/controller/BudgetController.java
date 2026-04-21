package com.company.finance.controller;

import com.company.finance.dto.BudgetRequest;
import com.company.finance.dto.BudgetView;
import com.company.finance.service.FinanceStore;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final FinanceStore store;

    public BudgetController(FinanceStore store) {
        this.store = store;
    }

    @GetMapping
    public List<BudgetView> list(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return store.listBudgets(month);
    }

    @GetMapping("/overbudget")
    public List<BudgetView> getOverBudget(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
        return store.getOverBudgetItems(month);
    }

    @PostMapping
    public List<BudgetView> create(@Valid @RequestBody BudgetRequest body) {
        return store.createBudget(body);
    }

    @PutMapping("/{id}")
    public ResponseEntity<BudgetView> update(@PathVariable String id, @Valid @RequestBody BudgetRequest body) {
        return store.updateBudget(id, body)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        return store.deleteBudget(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
