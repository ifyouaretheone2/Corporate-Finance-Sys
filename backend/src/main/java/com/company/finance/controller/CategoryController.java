package com.company.finance.controller;

import com.company.finance.dto.CategoryRequest;
import com.company.finance.model.Category;
import com.company.finance.service.FinanceStore;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final FinanceStore store;

    public CategoryController(FinanceStore store) {
        this.store = store;
    }

    @GetMapping
    public List<Category> list() {
        return store.listCategories();
    }

    @PostMapping
    public Category create(@Valid @RequestBody CategoryRequest body) {
        return store.createCategory(body);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        return store.deleteCategory(id)
                .map(c -> ResponseEntity.noContent().<Void>build())
                .orElse(ResponseEntity.notFound().build());
    }
}
