import java.util.List;
import java.util.Objects;
import java.util.Scanner;
import java.util.function.Predicate;

public class MaintenanceApp {

    private final CustomerStore store;

    public MaintenanceApp() {
        this.store = new CustomerStore();
    }

    public static void main(String[] args) {
        new MaintenanceApp().run();
    }

    public void run() {
        try (Scanner sc = new Scanner(System.in)) {
            while (true) {
                System.out.println("""
=== Maintenance Shop ===
1) Load customers from file
2) Save customers to file
3) List Customers
4) Add Customer
5) Search Customer by Phone
6) Update Customer
7) Remove Customer
0) Exit
Select: """);

                String choice = readMenuChoice(sc);
                switch (choice) {
                    case "1" -> handleLoad(sc);
                    case "2" -> handleSave(sc);
                    case "3" -> handleList();
                    case "4" -> handleAdd(sc);
                    case "5" -> handleSearch(sc);
                    case "6" -> handleUpdate(sc);
                    case "7" -> handleRemove(sc);
                    case "0" -> { System.out.println("Goodbye."); return; }
                }
            }
        }
    }

    // Handlers

    private void handleLoad(Scanner sc) {
        String path = ask(sc, "Enter file path to load");
        String status = store.loadFromCsv(path);
        System.out.println(status);
    }

    private void handleSave(Scanner sc) {
        String path = ask(sc, "Enter file path to save");
        String status = store.saveToCsv(path);
        System.out.println(status);
    }

    private void handleList() {
        List<Customer> list = store.listAll();
        if (list.isEmpty()) {
            System.out.println("(No customers)");
            return;
        }
        System.out.println(String.format("%-15s | %-20s | %-30s | %s", "Phone", "Name", "Address", "Email"));
        System.out.println("-".repeat(80));
        for (Customer c : list) {
            System.out.println(c);
        }
    }

    private void handleSearch(Scanner sc) {
        String phone = askPhone(sc, "Phone");
        Customer c = store.find(phone);
        if (c == null) {
            System.out.println("Not found.");
        } else {
            System.out.println("Found:\n" + c);
        }
    }

    private void handleAdd(Scanner sc) {
        String phone = askUntilValid(sc, "Phone ",
                store::isValidPhone, "Invalid phone (need at least 10 digits).");
        String name = askUntilValid(sc, "Name", this::isNonEmpty, "Name cannot be empty.");


        if (store.exists(phone)) {
            System.out.println("A customer with that phone already exists.");
            return;
        }

        // CHANGED: enforce required address via store::isValidAddress
        String address = askUntilValid(
                sc,
                "Address (required)",
                store::isValidAddress,
                "Address is required."
        );

        // Email
        String email = askOptionalEmail(sc, "Email (optional, '-' to clear)");

        Customer c = new Customer(phone, name, address, email);
        boolean ok = store.insert(c);
        System.out.println(ok ? "Customer added." : "Could not add (duplicate or invalid).");
    }

    private void handleUpdate(Scanner sc) {
        String phone = askPhone(sc, "Phone");
        Customer current = store.find(phone);
        if (current == null) {
            System.out.println("Not found.");
            return;
        }
        System.out.println("Leave blank to keep current value.");

        // Name
        System.out.print("New name [" + (current.getName() == null ? "" : current.getName()) + "]: ");
        String name = sc.nextLine().trim();
        if (!name.isEmpty()) {
            // FIX: use local non-empty validator
            while (!isNonEmpty(name)) {
                System.out.println("Invalid. Try again or leave blank to keep current.");
                System.out.print("New name [" + (current.getName() == null ? "" : current.getName()) + "]: ");
                name = sc.nextLine().trim();
                if (name.isEmpty()) break;
            }
            if (!name.isEmpty()) current.setName(name);
        }

        // Address
        System.out.print("New address [" + (current.getAddress() == null ? "" : current.getAddress()) + "]: ");
        String addr = sc.nextLine().trim();
        if (!addr.isEmpty()) {
            while (!store.isValidAddress(addr)) {
                System.out.println("Invalid address. Try again (1–100 chars, no '|') or leave blank to keep current.");
                System.out.print("New address [" + (current.getAddress() == null ? "" : current.getAddress()) + "]: ");
                addr = sc.nextLine().trim();
                if (addr.isEmpty()) break;
            }
            if (!addr.isEmpty()) current.setAddress(addr);
        }

        // Email
        String email = askUpdateEmail(sc, "New email (blank=keep, '-'=null)", current.getEmail());
        if (!Objects.equals(email, current.getEmail())) {
            current.setEmail(email);
        }

        boolean ok = store.update(current);
        System.out.println(ok ? "Updated." : "Update failed.");
    }

    private void handleRemove(Scanner sc) {
        String phone = askPhone(sc, "Phone");
        if (!confirm(sc, "Are you sure you want to delete this customer?")) {
            System.out.println("Cancelled.");
            return;
        }
        boolean ok = store.delete(phone);
        System.out.println(ok ? "Removed." : "Not found.");
    }

    //helpers

    private String readMenuChoice(Scanner sc) {
        while (true) {
            String s = sc.nextLine().trim();
            if (s.matches("^[0-7]$")) return s;
            System.out.print("Choose 0-7: ");
        }
    }

    private boolean confirm(Scanner sc, String msg) {
        System.out.print(msg + " (y/n): ");
        while (true) {
            String s = sc.nextLine().trim().toLowerCase();
            if (s.equals("y") || s.equals("yes")) return true;
            if (s.equals("n") || s.equals("no")) return false;
            System.out.print("Please enter y or n: ");
        }
    }

    private String ask(Scanner sc, String label) {
        System.out.print(label + ": ");
        return sc.nextLine().trim();
    }

    private String askPhone(Scanner sc, String label) {
        return askUntilValid(sc, label, store::isValidPhone, "Invalid phone format.");
    }

    private String askUntilValid(Scanner sc, String label, Predicate<String> validatorFn, String error) {
        while (true) {
            System.out.print(label + ": ");
            String s = sc.nextLine().trim();
            if (validatorFn.test(s)) return s;
            System.out.println(error + " Try again.");
        }
    }

    // Local helper
    private boolean isNonEmpty(String s) {
        return s != null && !s.trim().isEmpty();
    }

    // Email helpers
    private String askOptionalEmail(Scanner sc, String label) {
        while (true) {
            System.out.print(label + ": ");
            String s = sc.nextLine().trim();
            if (s.isEmpty() || s.equals("-")) return null;
            if (store.isValidEmail(s)) return s;
            System.out.println("Invalid email. Try again, leave blank for none, or '-' to clear.");
        }
    }

    private String askUpdateEmail(Scanner sc, String label, String current) {
        System.out.print(label + " [" + (current == null ? "" : current) + "]: ");
        String s = sc.nextLine().trim();
        if (s.isEmpty()) return current;
        if (s.equals("-")) return null;
        while (!store.isValidEmail(s)) {
            System.out.println("Invalid. Try again, blank to keep, or '-' to clear.");
            System.out.print(label + " [" + (current == null ? "" : current) + "]: ");
            s = sc.nextLine().trim();
            if (s.isEmpty()) return current;
            if (s.equals("-")) return null;
        }
        return s;
    }
}
