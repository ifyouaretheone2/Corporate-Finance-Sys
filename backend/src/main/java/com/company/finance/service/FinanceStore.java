package com.company.finance.service;

import com.company.finance.dto.CategoryRequest;
import com.company.finance.dto.SummaryDto;
import com.company.finance.dto.TransactionRequest;
import com.company.finance.dto.TransactionView;
import com.company.finance.model.Category;
import com.company.finance.model.Transaction;
import com.company.finance.model.TransactionType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class FinanceStore {

    private final Map<String, Category> categories = new LinkedHashMap<>();
    private final Map<Long, Transaction> transactions = new LinkedHashMap<>();
    private final AtomicLong idSeq = new AtomicLong(1);

    public FinanceStore() {
        seed();
    }

    private void seed() {
        putCategory("cat-inc-sales", "销售收入", TransactionType.INCOME);
        putCategory("cat-inc-other", "其他收入", TransactionType.INCOME);
        putCategory("cat-exp-office", "办公费用", TransactionType.EXPENSE);
        putCategory("cat-exp-salary", "人力成本", TransactionType.EXPENSE);
        putCategory("cat-exp-tax", "税费", TransactionType.EXPENSE);

        LocalDate today = LocalDate.now();
        createInternal(buildTx(TransactionType.INCOME, bd("48000"), "cat-inc-sales", today.minusDays(5), "客户 A 项目回款", ""));
        createInternal(buildTx(TransactionType.EXPENSE, bd("3200"), "cat-exp-office", today.minusDays(3), "办公用品采购", ""));
        createInternal(buildTx(TransactionType.EXPENSE, bd("28000"), "cat-exp-salary", today.minusDays(1), "月度薪资发放", ""));
    }

    private static Transaction buildTx(TransactionType type, BigDecimal amount, String categoryId,
                                       LocalDate date, String title, String remark) {
        Transaction t = new Transaction();
        t.setType(type);
        t.setAmount(amount);
        t.setCategoryId(categoryId);
        t.setOccurredOn(date);
        t.setTitle(title);
        t.setRemark(remark);
        return t;
    }

    private static BigDecimal bd(String v) {
        return new BigDecimal(v).setScale(2, RoundingMode.HALF_UP);
    }

    private void putCategory(String id, String name, TransactionType appliesTo) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        c.setAppliesTo(appliesTo);
        categories.put(id, c);
    }

    public List<Category> listCategories() {
        return new ArrayList<>(categories.values());
    }

    public Category createCategory(CategoryRequest req) {
        String id = "cat-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        Category c = new Category();
        c.setId(id);
        c.setName(req.getName().trim());
        c.setAppliesTo(req.getAppliesTo());
        categories.put(id, c);
        return c;
    }

    public Optional<Category> deleteCategory(String id) {
        Category removed = categories.remove(id);
        if (removed == null) {
            return Optional.empty();
        }
        transactions.values().removeIf(tx -> Objects.equals(id, tx.getCategoryId()));
        return Optional.of(removed);
    }

    public List<TransactionView> listTransactions(TransactionType type, LocalDate from, LocalDate to, String categoryId) {
        return transactions.values().stream()
                .filter(tx -> type == null || tx.getType() == type)
                .filter(tx -> from == null || !tx.getOccurredOn().isBefore(from))
                .filter(tx -> to == null || !tx.getOccurredOn().isAfter(to))
                .filter(tx -> categoryId == null || categoryId.isBlank() || Objects.equals(categoryId, tx.getCategoryId()))
                .sorted(Comparator.comparing(Transaction::getOccurredOn).reversed()
                        .thenComparing(Transaction::getId, Comparator.reverseOrder()))
                .map(this::toView)
                .collect(Collectors.toList());
    }

    public Optional<TransactionView> getTransaction(long id) {
        return Optional.ofNullable(transactions.get(id)).map(this::toView);
    }

    public TransactionView createTransaction(TransactionRequest req) {
        requireCategory(req.getCategoryId(), req.getType());
        Transaction t = new Transaction();
        t.setType(req.getType());
        t.setAmount(req.getAmount().setScale(2, RoundingMode.HALF_UP));
        t.setCategoryId(req.getCategoryId());
        t.setOccurredOn(req.getOccurredOn());
        t.setTitle(req.getTitle().trim());
        t.setRemark(req.getRemark() == null ? "" : req.getRemark().trim());
        createInternal(t);
        return toView(t);
    }

    private void createInternal(Transaction t) {
        t.setId(idSeq.getAndIncrement());
        transactions.put(t.getId(), t);
    }

    public Optional<TransactionView> updateTransaction(long id, TransactionRequest req) {
        Transaction existing = transactions.get(id);
        if (existing == null) {
            return Optional.empty();
        }
        requireCategory(req.getCategoryId(), req.getType());
        existing.setType(req.getType());
        existing.setAmount(req.getAmount().setScale(2, RoundingMode.HALF_UP));
        existing.setCategoryId(req.getCategoryId());
        existing.setOccurredOn(req.getOccurredOn());
        existing.setTitle(req.getTitle().trim());
        existing.setRemark(req.getRemark() == null ? "" : req.getRemark().trim());
        return Optional.of(toView(existing));
    }

    public boolean deleteTransaction(long id) {
        return transactions.remove(id) != null;
    }

    public SummaryDto summary(LocalDate from, LocalDate to) {
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (Transaction tx : transactions.values()) {
            if (from != null && tx.getOccurredOn().isBefore(from)) {
                continue;
            }
            if (to != null && tx.getOccurredOn().isAfter(to)) {
                continue;
            }
            if (tx.getType() == TransactionType.INCOME) {
                income = income.add(tx.getAmount());
            } else {
                expense = expense.add(tx.getAmount());
            }
        }
        income = income.setScale(2, RoundingMode.HALF_UP);
        expense = expense.setScale(2, RoundingMode.HALF_UP);
        BigDecimal balance = income.subtract(expense).setScale(2, RoundingMode.HALF_UP);
        return new SummaryDto(income, expense, balance);
    }

    private void requireCategory(String categoryId, TransactionType type) {
        Category c = categories.get(categoryId);
        if (c == null) {
            throw new IllegalArgumentException("分类不存在: " + categoryId);
        }
        if (c.getAppliesTo() != type) {
            throw new IllegalArgumentException("分类与收支类型不匹配");
        }
    }

    private TransactionView toView(Transaction t) {
        TransactionView v = new TransactionView();
        v.setId(t.getId());
        v.setType(t.getType());
        v.setAmount(t.getAmount());
        v.setCategoryId(t.getCategoryId());
        Category c = categories.get(t.getCategoryId());
        v.setCategoryName(c == null ? "（已删除分类）" : c.getName());
        v.setOccurredOn(t.getOccurredOn());
        v.setTitle(t.getTitle());
        v.setRemark(t.getRemark());
        return v;
    }
}
