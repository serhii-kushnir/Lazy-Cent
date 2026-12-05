package org.lazycent.controller;

import lombok.RequiredArgsConstructor;
import org.lazycent.model.*;
import org.lazycent.model.dto.CategoryExpenseItem;
import org.lazycent.model.dto.RecentTransactionDto;
import org.lazycent.repository.DayBudgetRepository;
import org.lazycent.service.BudgetPlanningService;
import org.lazycent.service.BudgetService;
import org.lazycent.service.FamilyService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class HomeController extends BaseController {

    private static final int RECENT_TRANSACTION_LIMIT = 6;
    private static final int RECENT_DAY_LIMIT = 3;
    private static final int TOP_CATEGORY_LIMIT = 3;

    private final BudgetService budgetService;
    private final FamilyService familyService;
    private final BudgetPlanningService budgetPlanningService;
    private final DayBudgetRepository dayBudgetRepository;

    @GetMapping("/home")
    public String home(Authentication authentication, Model model) {
        User user = getCurrentUser(authentication);
        if (user == null) return "redirect:/login";

        LocalDate today = LocalDate.now();

        // === Підсумки ===
        TotalBudget todaySummary = budgetService.getTodaySummary(user);
        TotalBudget weekSummary  = budgetService.getWeekSummary(user);
        TotalBudget monthSummary = budgetService.getMonthSummary(user);

        Double currentBalance = dayBudgetRepository.findFirstByOwnerOrderByDateDesc(user)
                .map(DayBudget::getRemainingBalance)
                .orElse(0.0);
        model.addAttribute("currentBalance", currentBalance);
        model.addAttribute("today", today);
        model.addAttribute("todaySummary", todaySummary);
        model.addAttribute("weekSummary", weekSummary);
        model.addAttribute("monthSummary", monthSummary);

        // === Сім'я ===
        // === Сім'я ===
        Family family = familyService.getFamily(user);
        if (family != null) {
            model.addAttribute("family", family);
            model.addAttribute("familyMembersCount", familyService.getFamilyMembers(user).size());

            // Додаємо список заявок, якщо користувач є власником
            if (familyService.isOwner(user)) {
                List<FamilyJoinRequest> pendingRequests = familyService.getPendingRequests(user);
                model.addAttribute("pendingRequests", pendingRequests);
            }
        }

        // === Демо-банер ===
        long dayBudgetCount = dayBudgetRepository.countByOwner(user);
        model.addAttribute("showDemoBanner", dayBudgetCount == 0);

        // === Бюджет на місяць ===
        BudgetPlan plan = budgetPlanningService.getBudgetPlan(user, today.getMonthValue(), today.getYear());
        model.addAttribute("budgetPlan", plan);
        int daysInMonth = today.lengthOfMonth();
        int daysRemaining = daysInMonth - today.getDayOfMonth();
        model.addAttribute("budgetDaysRemaining", daysRemaining);
        if (plan != null && plan.getTotalBudget() != null && plan.getTotalBudget() > 0) {
            double spent = monthSummary.getTotalExpenses() != null ? monthSummary.getTotalExpenses() : 0.0;
            double remaining = plan.getTotalBudget() - spent;
            double percent = spent / plan.getTotalBudget() * 100.0;
            model.addAttribute("budgetSpent", spent);
            model.addAttribute("budgetRemaining", remaining);
            model.addAttribute("budgetPercent", percent);
            model.addAttribute("budgetPercentCapped", Math.min(percent, 100.0));
        }

        // === Останні транзакції (6) ===
        model.addAttribute("recentTransactions", getRecentTransactions(user));

        // === Топ категорій (витрати + доходи) + їхні суми ===
        List<CategoryExpenseItem> topCategories = getTopCategories(monthSummary);
        List<CategoryExpenseItem> topIncomeCategories = getTopIncomeCategories(monthSummary);
        model.addAttribute("topCategories", topCategories);
        model.addAttribute("topIncomeCategories", topIncomeCategories);
        model.addAttribute("topExpensesTotal", topCategories.stream()
                .filter(c -> c.amount() != null)
                .mapToDouble(CategoryExpenseItem::amount)
                .sum());
        model.addAttribute("topIncomesTotal", topIncomeCategories.stream()
                .filter(c -> c.amount() != null)
                .mapToDouble(CategoryExpenseItem::amount)
                .sum());

        return "home";
    }

    // ==================== HELPERS ====================

    private List<RecentTransactionDto> getRecentTransactions(User user) {
        List<LocalDate> recentDates = dayBudgetRepository
                .findRecentDates(user, PageRequest.of(0, RECENT_DAY_LIMIT));
        if (recentDates.isEmpty()) return List.of();

        List<DayBudget> recentDays = dayBudgetRepository
                .findByOwnerAndDateInOrderByDateAsc(user, recentDates);
        if (recentDays.isEmpty()) return List.of();

        List<RecentTransactionDto> all = getTransactionsForDays(recentDays);

        all.sort(Comparator
                .comparing(RecentTransactionDto::date).reversed()
                .thenComparing(t -> t.time() != null ? t.time() : LocalTime.MIN,
                        Comparator.reverseOrder()));

        return all.size() > RECENT_TRANSACTION_LIMIT
                ? all.subList(0, RECENT_TRANSACTION_LIMIT)
                : all;
    }

    private List<RecentTransactionDto> getTransactionsForDays(List<DayBudget> days) {
        List<RecentTransactionDto> all = new ArrayList<>();
        for (DayBudget d : days) {
            for (Expense e : d.getExpenses()) {
                all.add(new RecentTransactionDto(
                        e.getId(), d.getDate(), e.getTime(),
                        e.getDescription(),
                        e.getCategory() != null ? e.getCategory().getName() : "—",
                        e.getAmount() != null ? e.getAmount() : 0.0,
                        true));
            }
            for (Income i : d.getIncomes()) {
                all.add(new RecentTransactionDto(
                        i.getId(), d.getDate(), i.getTime(),
                        i.getDescription(),
                        i.getCategory() != null ? i.getCategory().getName() : "—",
                        i.getAmount() != null ? i.getAmount() : 0.0,
                        false));
            }
        }

        return all;
    }

    private List<CategoryExpenseItem> getTopCategories(TotalBudget monthSummary) {
        if (monthSummary == null || monthSummary.getExpensesByCategory() == null
                || monthSummary.getExpensesByCategory().isEmpty()) {
            return List.of();
        }
        Map<Category, Double> byCategory = monthSummary.getExpensesByCategory();
        double total = byCategory.values().stream()
                .mapToDouble(v -> v != null ? v : 0.0).sum();
        if (total <= 0) return List.of();

        return byCategory.entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue() > 0)
                .sorted(Map.Entry.<Category, Double>comparingByValue().reversed())
                .limit(TOP_CATEGORY_LIMIT)
                .map(e -> new CategoryExpenseItem(
                        e.getKey().getName(),
                        e.getValue(),
                        e.getValue() / total * 100.0))
                .toList();
    }

    private List<CategoryExpenseItem> getTopIncomeCategories(TotalBudget monthSummary) {
        if (monthSummary == null || monthSummary.getIncomesByCategory() == null
                || monthSummary.getIncomesByCategory().isEmpty()) {
            return List.of();
        }
        Map<Category, Double> byCategory = monthSummary.getIncomesByCategory();
        double total = byCategory.values().stream()
                .mapToDouble(v -> v != null ? v : 0.0).sum();
        if (total <= 0) return List.of();

        return byCategory.entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue() > 0)
                .sorted(Map.Entry.<Category, Double>comparingByValue().reversed())
                .limit(TOP_CATEGORY_LIMIT)
                .map(e -> new CategoryExpenseItem(
                        e.getKey().getName(),
                        e.getValue(),
                        e.getValue() / total * 100.0))
                .toList();
    }
}