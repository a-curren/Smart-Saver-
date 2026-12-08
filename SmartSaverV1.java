import java.util.ArrayList;
import java.time.LocalDate;
import java.io.*;

// ─────────────────────────────────────────
// MODEL: Expense
// Stores one expense record entered by user
// ─────────────────────────────────────────
class Expense {
    // Private fields — only accessible through getters and setters
    private String category;
    private double amount;
    private String note;
    private LocalDate date;

    // Constructor used when user logs a new expense with a custom date
    public Expense(String category, double amount, String note, LocalDate date) {
        this.category = category;
        this.amount   = amount;
        this.note     = note;
        this.date     = date;
    }

    // Getters
    public String    getCategory() { return category; }
    public double    getAmount()   { return amount; }
    public String    getNote()     { return note; }
    public LocalDate getDate()     { return date; }

    // Setters — used when editing an expense
    public void setCategory(String category) { this.category = category; }
    public void setAmount(double amount)     { this.amount   = amount; }
    public void setNote(String note)         { this.note     = note; }

    // Convert expense to a single CSV line for saving to file
    public String toCSV() {
        return category + "," + amount + "," + note.replace(",", ";") + "," + date;
    }

    // Read one CSV line from file and rebuild an Expense object
    public static Expense fromCSV(String line) {
        String[] parts = line.split(",", 4);
        return new Expense(parts[0], Double.parseDouble(parts[1]), parts[2], LocalDate.parse(parts[3]));
    }

    @Override
    public String toString() {
        return String.format("  [%s] $%.2f - %s (%s)", category, amount, note, date);
    }
}

// ─────────────────────────────────────────
// MODEL: Budget
// Stores one budget limit for one category
// ─────────────────────────────────────────
class Budget {
    private String category;
    private double limit;

    public Budget(String category, double limit) {
        this.category = category;
        this.limit    = limit;
    }

    public String getCategory() { return category; }
    public double getLimit()    { return limit; }
    public void   setLimit(double limit) { this.limit = limit; }

    // Convert budget to a single CSV line for saving to file
    public String toCSV() { return category + "," + limit; }

    // Read one CSV line and rebuild a Budget object
    public static Budget fromCSV(String line) {
        String[] parts = line.split(",", 2);
        return new Budget(parts[0], Double.parseDouble(parts[1]));
    }
}

// ─────────────────────────────────────────
// LIBRARY CLASS: FinanceTracker
// Contains all business logic for the program
// Uses only ArrayList — no HashMap or Map
// ─────────────────────────────────────────
class FinanceTracker {

    // ArrayList stores all expense objects logged by the user
    private ArrayList<Expense> expenses = new ArrayList<>();

    // ArrayList stores all budget objects set by the user
    private ArrayList<Budget> budgets = new ArrayList<>();

    private static final String EXPENSES_FILE = "expenses.csv";
    private static final String BUDGETS_FILE  = "budgets.csv";

    // ── Add Expense ──────────────────────
    public void addExpense(String category, double amount, String note, LocalDate date) {
        expenses.add(new Expense(category, amount, note, date));
        System.out.println("✔ Expense added.");
    }

    // ── Set Budget ───────────────────────
    // Loops through budgets ArrayList to check if category already exists
    // If found, update the limit. If not, add a new Budget object.
    public void setBudget(String category, double limit) {
        for (int i = 0; i < budgets.size(); i++) {
            if (budgets.get(i).getCategory().equalsIgnoreCase(category)) {
                budgets.get(i).setLimit(limit);
                System.out.printf("✔ Budget updated: %s = $%.2f%n", category, limit);
                return;
            }
        }
        budgets.add(new Budget(category, limit));
        System.out.printf("✔ Budget set: %s = $%.2f%n", category, limit);
    }

    // ── Edit Expense ─────────────────────
    public void editExpense(int index, String category, double amount, String note) {
        if (index < 0 || index >= expenses.size()) { System.out.println("Invalid selection."); return; }
        Expense e = expenses.get(index);
        e.setCategory(category);
        e.setAmount(amount);
        e.setNote(note);
        System.out.println("✔ Expense updated.");
    }

    // ── Delete Expense ───────────────────
    public void deleteExpense(int index) {
        if (index < 0 || index >= expenses.size()) { System.out.println("Invalid selection."); return; }
        Expense removed = expenses.remove(index);
        System.out.printf("✔ Deleted: %s $%.2f%n", removed.getCategory(), removed.getAmount());
    }

    // ── Total Spent (one category) ───────
    // Loops through expenses ArrayList and adds up amounts matching the category
    public double totalSpentInCategory(String category) {
        double total = 0;
        for (Expense e : expenses) {
            if (e.getCategory().equalsIgnoreCase(category)) {
                total += e.getAmount();
            }
        }
        return total;
    }

    // ── Total Spent (all categories) ─────
    public double totalSpent() {
        double total = 0;
        for (Expense e : expenses) total += e.getAmount();
        return total;
    }

    // ── Find Budget for a Category ───────
    // Loops through budgets ArrayList to find a matching category
    private Budget findBudget(String category) {
        for (Budget b : budgets) {
            if (b.getCategory().equalsIgnoreCase(category)) return b;
        }
        return null;
    }

    // ── View All Expenses ────────────────
    public void viewExpenses() {
        if (expenses.isEmpty()) { System.out.println("  No expenses logged yet."); return; }
        System.out.println("\n── All Expenses ──");
        for (int i = 0; i < expenses.size(); i++) {
            System.out.printf("  #%d %s%n", i + 1, expenses.get(i).toString().trim());
        }
        System.out.printf("  TOTAL SPENT: $%.2f%n", totalSpent());
    }

    // ── View Spending by Category ────────
    // Builds a unique category list using ArrayList, then totals each one
    public void viewByCategory() {
        if (expenses.isEmpty()) { System.out.println("  No expenses logged yet."); return; }

        // Build a list of unique category names from expenses
        ArrayList<String> categories = new ArrayList<>();
        for (Expense e : expenses) {
            boolean found = false;
            for (String c : categories) {
                if (c.equalsIgnoreCase(e.getCategory())) { found = true; break; }
            }
            if (!found) categories.add(e.getCategory());
        }

        System.out.println("\n── Spending by Category ──");
        for (String cat : categories) {
            double spent = totalSpentInCategory(cat);
            System.out.printf("  %-15s $%.2f", capitalize(cat), spent);
            Budget b = findBudget(cat);
            if (b != null) {
                double remaining = b.getLimit() - spent;
                if (remaining < 0)
                    System.out.printf("  ⚠ OVER BUDGET by $%.2f (limit: $%.2f)", Math.abs(remaining), b.getLimit());
                else
                    System.out.printf("  ✔ $%.2f remaining (limit: $%.2f)", remaining, b.getLimit());
            }
            System.out.println();
        }
    }

    // ── View Budget Status ───────────────
    public void viewBudgets() {
        if (budgets.isEmpty()) { System.out.println("  No budgets set yet."); return; }
        System.out.println("\n── Budget Status ──");
        for (Budget b : budgets) {
            double spent     = totalSpentInCategory(b.getCategory());
            double remaining = b.getLimit() - spent;
            double pct       = (spent / b.getLimit()) * 100;
            System.out.printf("  %-15s Budget: $%.2f | Spent: $%.2f | %.0f%% used",
                b.getCategory(), b.getLimit(), spent, pct);
            if (remaining < 0) System.out.printf("  ⚠ OVER by $%.2f", Math.abs(remaining));
            else System.out.printf("  ✔ $%.2f left", remaining);
            System.out.println();
        }
    }

    // ── Monthly Summary ──────────────────
    public void viewSummary() {
        System.out.println("\n── Monthly Summary ──");
        System.out.printf("  Total Spent:    $%.2f%n", totalSpent());
        System.out.printf("  Total Expenses: %d transaction(s)%n", expenses.size());
        System.out.printf("  Budgets Set:    %d categor%s%n",
            budgets.size(), budgets.size() == 1 ? "y" : "ies");

        int overCount = 0;
        for (Budget b : budgets) {
            if (totalSpentInCategory(b.getCategory()) > b.getLimit()) overCount++;
        }
        if (overCount > 0)
            System.out.printf("  ⚠ Over budget in %d categor%s!%n", overCount, overCount == 1 ? "y" : "ies");
        else if (!budgets.isEmpty())
            System.out.println("  ✔ All categories within budget.");
    }

    // ── Spending Trends ──────────────────
    // Groups expenses by month using ArrayList of month keys (YYYY-MM strings)
    public void viewSpendingTrends() {
        if (expenses.isEmpty()) { System.out.println("  No expenses logged yet."); return; }

        // Build unique sorted month keys using ArrayList
        ArrayList<String> monthKeys = new ArrayList<>();
        for (Expense e : expenses) {
            String key = e.getDate().getYear() + "-" + String.format("%02d", e.getDate().getMonthValue());
            boolean found = false;
            for (String k : monthKeys) { if (k.equals(key)) { found = true; break; } }
            if (!found) monthKeys.add(key);
        }
        // Sort month keys chronologically (simple string sort works for YYYY-MM format)
        monthKeys.sort(null);

        System.out.println("\n── Spending Trends by Month ──");

        for (int i = 0; i < monthKeys.size(); i++) {
            String key = monthKeys.get(i);
            LocalDate d = LocalDate.parse(key + "-01");
            String label = d.getMonth().name().substring(0, 3) + " " + d.getYear();

            // Total for this month
            double total = 0;
            for (Expense e : expenses) {
                String eKey = e.getDate().getYear() + "-" + String.format("%02d", e.getDate().getMonthValue());
                if (eKey.equals(key)) total += e.getAmount();
            }

            System.out.printf("%n  %s — Total: $%.2f", label, total);

            // Compare to previous month
            if (i > 0) {
                String prevKey = monthKeys.get(i - 1);
                double prevTotal = 0;
                for (Expense e : expenses) {
                    String eKey = e.getDate().getYear() + "-" + String.format("%02d", e.getDate().getMonthValue());
                    if (eKey.equals(prevKey)) prevTotal += e.getAmount();
                }
                double diff = total - prevTotal;
                if (diff > 0) System.out.printf("  ▲ Up $%.2f from last month", diff);
                else if (diff < 0) System.out.printf("  ▼ Down $%.2f from last month", Math.abs(diff));
                else System.out.print("  → Same as last month");
            }
            System.out.println();

            // Find top spending category this month
            ArrayList<String> cats = new ArrayList<>();
            for (Expense e : expenses) {
                String eKey = e.getDate().getYear() + "-" + String.format("%02d", e.getDate().getMonthValue());
                if (!eKey.equals(key)) continue;
                boolean found = false;
                for (String c : cats) { if (c.equalsIgnoreCase(e.getCategory())) { found = true; break; } }
                if (!found) cats.add(e.getCategory());
            }
            String topCat = "";
            double topAmt = 0;
            for (String cat : cats) {
                double catTotal = 0;
                for (Expense e : expenses) {
                    String eKey = e.getDate().getYear() + "-" + String.format("%02d", e.getDate().getMonthValue());
                    if (eKey.equals(key) && e.getCategory().equalsIgnoreCase(cat)) catTotal += e.getAmount();
                }
                if (catTotal > topAmt) { topAmt = catTotal; topCat = cat; }
            }
            if (!topCat.isEmpty())
                System.out.printf("     Top category: %s ($%.2f)%n", capitalize(topCat), topAmt);

            // Simple bar chart — each block = $10
            System.out.print("     ");
            int bars = (int)(total / 10);
            for (int b = 0; b < Math.min(bars, 40); b++) System.out.print("█");
            System.out.println();
        }

        // Overall trend
        if (monthKeys.size() >= 2) {
            double first = 0, last = 0;
            String firstKey = monthKeys.get(0);
            String lastKey  = monthKeys.get(monthKeys.size() - 1);
            for (Expense e : expenses) {
                String eKey = e.getDate().getYear() + "-" + String.format("%02d", e.getDate().getMonthValue());
                if (eKey.equals(firstKey)) first += e.getAmount();
                if (eKey.equals(lastKey))  last  += e.getAmount();
            }
            System.out.println("\n  Overall trend: " + (last > first ? "⬆ Spending increasing" :
                last < first ? "⬇ Spending decreasing" : "➡ Spending stable"));
        }
    }

    // ── Save Data ────────────────────────
    public void saveData() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(EXPENSES_FILE))) {
            for (Expense e : expenses) pw.println(e.toCSV());
            System.out.println("✔ Expenses saved to " + EXPENSES_FILE);
        } catch (IOException ex) {
            System.out.println("✘ Error saving expenses: " + ex.getMessage());
        }

        try (PrintWriter pw = new PrintWriter(new FileWriter(BUDGETS_FILE))) {
            for (Budget b : budgets) pw.println(b.toCSV());
            System.out.println("✔ Budgets saved to " + BUDGETS_FILE);
        } catch (IOException ex) {
            System.out.println("✘ Error saving budgets: " + ex.getMessage());
        }
    }

    // ── Load Data ────────────────────────
    public void loadData() {
        File ef = new File(EXPENSES_FILE);
        if (ef.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(ef))) {
                String line;
                expenses.clear();
                while ((line = br.readLine()) != null && !line.isBlank())
                    expenses.add(Expense.fromCSV(line));
                System.out.println("✔ Loaded " + expenses.size() + " expense(s).");
            } catch (IOException ex) {
                System.out.println("✘ Error loading expenses: " + ex.getMessage());
            }
        }

        File bf = new File(BUDGETS_FILE);
        if (bf.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(bf))) {
                String line;
                budgets.clear();
                while ((line = br.readLine()) != null && !line.isBlank())
                    budgets.add(Budget.fromCSV(line));
                System.out.println("✔ Loaded " + budgets.size() + " budget(s).");
            } catch (IOException ex) {
                System.out.println("✘ Error loading budgets: " + ex.getMessage());
            }
        }
    }

    public int expenseCount() { return expenses.size(); }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}

// ─────────────────────────────────────────
// PROGRAM CLASS: PersonalFinanceManager
// Main class — runs the menu and handles all user input
// ─────────────────────────────────────────
public class SmartSaverV1 {

    static Scanner scanner = new Scanner(System.in);
    static FinanceTracker tracker = new FinanceTracker();

    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════╗");
        System.out.println("║   Smart Saver - Finance Manager  ║");
        System.out.println("╚══════════════════════════════════╝");

        System.out.println("\nLoading saved data...");
        tracker.loadData();

        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1"  -> addExpense();
                case "2"  -> setBudget();
                case "3"  -> tracker.viewExpenses();
                case "4"  -> tracker.viewByCategory();
                case "5"  -> tracker.viewBudgets();
                case "6"  -> tracker.viewSummary();
                case "7"  -> tracker.viewSpendingTrends();
                case "8"  -> editExpense();
                case "9"  -> deleteExpense();
                case "10" -> tracker.saveData();
                case "11" -> {
                    tracker.saveData();
                    System.out.println("Goodbye! Keep saving smart! 👋");
                    running = false;
                }
                default -> System.out.println("Invalid option. Please try again.");
            }
        }
    }

    static void printMenu() {
        System.out.println("\n─── MENU ───────────────────────────");
        System.out.println("  1.  Log an Expense");
        System.out.println("  2.  Set a Budget");
        System.out.println("  3.  View All Expenses");
        System.out.println("  4.  View Spending by Category");
        System.out.println("  5.  View Budget Status");
        System.out.println("  6.  Monthly Summary");
        System.out.println("  7.  Spending Trends");
        System.out.println("  8.  Edit an Expense");
        System.out.println("  9.  Delete an Expense");
        System.out.println("  10. Save Data");
        System.out.println("  11. Exit");
        System.out.print("Choose: ");
    }

    static void addExpense() {
        System.out.print("Category (e.g. Food, Rent, Transport): ");
        String category = scanner.nextLine().trim();
        System.out.print("Amount: $");
        double amount;
        try { amount = Double.parseDouble(scanner.nextLine().trim()); }
        catch (NumberFormatException e) { System.out.println("Invalid amount."); return; }
        System.out.print("Note (optional): ");
        String note = scanner.nextLine().trim();
        if (note.isEmpty()) note = "No note";
        System.out.print("Date (YYYY-MM-DD, or press Enter for today): ");
        String dateInput = scanner.nextLine().trim();
        LocalDate date;
        if (dateInput.isEmpty()) {
            date = LocalDate.now();
        } else {
            try { date = LocalDate.parse(dateInput); }
            catch (Exception e) {
                System.out.println("Invalid date format — using today's date.");
                date = LocalDate.now();
            }
        }
        tracker.addExpense(category, amount, note, date);
    }

    static void setBudget() {
        System.out.print("Category to budget: ");
        String category = scanner.nextLine().trim();
        System.out.print("Monthly limit: $");
        double limit;
        try { limit = Double.parseDouble(scanner.nextLine().trim()); }
        catch (NumberFormatException e) { System.out.println("Invalid amount."); return; }
        tracker.setBudget(category, limit);
    }

    static void editExpense() {
        tracker.viewExpenses();
        if (tracker.expenseCount() == 0) return;
        System.out.print("Enter expense # to edit: ");
        int index;
        try { index = Integer.parseInt(scanner.nextLine().trim()) - 1; }
        catch (NumberFormatException e) { System.out.println("Invalid number."); return; }
        System.out.print("New category: ");
        String category = scanner.nextLine().trim();
        System.out.print("New amount: $");
        double amount;
        try { amount = Double.parseDouble(scanner.nextLine().trim()); }
        catch (NumberFormatException e) { System.out.println("Invalid amount."); return; }
        System.out.print("New note: ");
        String note = scanner.nextLine().trim();
        if (note.isEmpty()) note = "No note";
        tracker.editExpense(index, category, amount, note);
    }

    static void deleteExpense() {
        tracker.viewExpenses();
        if (tracker.expenseCount() == 0) return;
        System.out.print("Enter expense # to delete: ");
        int index;
        try { index = Integer.parseInt(scanner.nextLine().trim()) - 1; }
        catch (NumberFormatException e) { System.out.println("Invalid number."); return; }
        tracker.deleteExpense(index);
    }
}
