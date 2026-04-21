package com.company.finance.service;

import com.company.finance.dto.BudgetRequest;
import com.company.finance.dto.BudgetView;
import com.company.finance.dto.CategoryRequest;
import com.company.finance.dto.SummaryDto;
import com.company.finance.dto.TransactionRequest;
import com.company.finance.dto.TransactionView;
import com.company.finance.model.Budget;
import com.company.finance.model.Category;
import com.company.finance.model.Transaction;
import com.company.finance.model.TransactionType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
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
    private final Map<String, Budget> budgets = new LinkedHashMap<>();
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
        budgets.values().removeIf(budget -> Objects.equals(id, budget.getCategoryId()));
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

    public List<BudgetView> createBudget(BudgetRequest req) {
        requireExpenseCategory(req.getCategoryId());
        YearMonth month = YearMonth.parse(req.getMonth());
        String existingBudgetId = findBudgetByCategoryAndMonth(req.getCategoryId(), month);
        if (existingBudgetId != null) {
            throw new IllegalArgumentException("该分类当月已存在预算");
        }

        Budget budget = new Budget();
        String id = "budget-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        budget.setId(id);
        budget.setCategoryId(req.getCategoryId());
        budget.setMonth(month);
        budget.setAmount(req.getAmount().setScale(2, RoundingMode.HALF_UP));
        budgets.put(id, budget);

        return listBudgets(month);
    }

    public Optional<BudgetView> updateBudget(String id, BudgetRequest req) {
        Budget existing = budgets.get(id);
        if (existing == null) {
            return Optional.empty();
        }

        requireExpenseCategory(req.getCategoryId());
        YearMonth month = YearMonth.parse(req.getMonth());

        String existingBudgetId = findBudgetByCategoryAndMonth(req.getCategoryId(), month);
        if (existingBudgetId != null && !existingBudgetId.equals(id)) {
            throw new IllegalArgumentException("该分类当月已存在其他预算");
        }

        existing.setCategoryId(req.getCategoryId());
        existing.setMonth(month);
        existing.setAmount(req.getAmount().setScale(2, RoundingMode.HALF_UP));

        return Optional.of(toBudgetView(existing));
    }

    public boolean deleteBudget(String id) {
        return budgets.remove(id) != null;
    }

    public List<BudgetView> listBudgets(YearMonth month) {
        YearMonth targetMonth = month != null ? month : YearMonth.now();
        LocalDate from = targetMonth.atDay(1);
        LocalDate to = targetMonth.atEndOfMonth();

        Map<String, BigDecimal> categoryExpenses = calculateCategoryExpenses(from, to);

        return budgets.values().stream()
                .filter(b -> b.getMonth().equals(targetMonth))
                .filter(b -> {
                    Category category = categories.get(b.getCategoryId());
                    return category == null || category.getAppliesTo() == TransactionType.EXPENSE;
                })
                .map(b -> toBudgetView(b, categoryExpenses))
                .sorted(Comparator.comparing(BudgetView::getCategoryName))
                .collect(Collectors.toList());
    }

    public List<BudgetView> getOverBudgetItems(YearMonth month) {
        return listBudgets(month).stream()
                .filter(BudgetView::isOverBudget)
                .collect(Collectors.toList());
    }

    private String findBudgetByCategoryAndMonth(String categoryId, YearMonth month) {
        for (Budget b : budgets.values()) {
            if (b.getCategoryId().equals(categoryId) && b.getMonth().equals(month)) {
                return b.getId();
            }
        }
        return null;
    }

    private void requireExpenseCategory(String categoryId) {
        Category c = categories.get(categoryId);
        if (c == null) {
            throw new IllegalArgumentException("分类不存在: " + categoryId);
        }
        if (c.getAppliesTo() != TransactionType.EXPENSE) {
            throw new IllegalArgumentException("只能为支出类分类设置预算");
        }
    }

    private Map<String, BigDecimal> calculateCategoryExpenses(LocalDate from, LocalDate to) {
        Map<String, BigDecimal> categoryExpenses = new LinkedHashMap<>();
        for (Transaction tx : transactions.values()) {
            if (tx.getType() != TransactionType.EXPENSE) {
                continue;
            }
            if (from != null && tx.getOccurredOn().isBefore(from)) {
                continue;
            }
            if (to != null && tx.getOccurredOn().isAfter(to)) {
                continue;
            }
            String categoryId = tx.getCategoryId();
            BigDecimal amount = tx.getAmount();
            categoryExpenses.put(categoryId, categoryExpenses.getOrDefault(categoryId, BigDecimal.ZERO).add(amount));
        }
        return categoryExpenses;
    }

    private BudgetView toBudgetView(Budget budget) {
        YearMonth month = budget.getMonth();
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        Map<String, BigDecimal> categoryExpenses = calculateCategoryExpenses(from, to);
        return toBudgetView(budget, categoryExpenses);
    }

    private BudgetView toBudgetView(Budget budget, Map<String, BigDecimal> categoryExpenses) {
        BudgetView view = new BudgetView();
        view.setId(budget.getId());
        view.setCategoryId(budget.getCategoryId());
        Category category = categories.get(budget.getCategoryId());
        view.setCategoryName(category == null ? "（已删除分类）" : category.getName());
        view.setMonth(budget.getMonth().toString());
        view.setBudgetAmount(budget.getAmount());

        BigDecimal actualAmount = categoryExpenses.getOrDefault(budget.getCategoryId(), BigDecimal.ZERO);
        view.setActualAmount(actualAmount);

        BigDecimal remainingAmount = budget.getAmount().subtract(actualAmount);
        view.setRemainingAmount(remainingAmount);

        if (budget.getAmount().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal executionRate = actualAmount.divide(budget.getAmount(), 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"));
            view.setExecutionRate(executionRate);
        } else {
            view.setExecutionRate(BigDecimal.ZERO);
        }

        boolean isOverBudget = actualAmount.compareTo(budget.getAmount()) > 0;
        view.setOverBudget(isOverBudget);
        view.setOverBudgetAmount(isOverBudget ? actualAmount.subtract(budget.getAmount()) : BigDecimal.ZERO);

        return view;
    }
}
