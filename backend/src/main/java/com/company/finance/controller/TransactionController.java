package com.company.finance.controller;

import com.company.finance.dto.TransactionRequest;
import com.company.finance.dto.TransactionView;
import com.company.finance.model.TransactionType;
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

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final FinanceStore store;

    public TransactionController(FinanceStore store) {
        this.store = store;
    }

    @GetMapping
    public List<TransactionView> list(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String categoryId) {
        return store.listTransactions(type, from, to, categoryId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionView> get(@PathVariable long id) {
        return store.getTransaction(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public TransactionView create(@Valid @RequestBody TransactionRequest body) {
        return store.createTransaction(body);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionView> update(@PathVariable long id, @Valid @RequestBody TransactionRequest body) {
        return store.updateTransaction(id, body)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        return store.deleteTransaction(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }
}
