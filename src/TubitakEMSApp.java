import java.io.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// 1. ENUMLAR
enum StakeholderType { HOTEL, SPEAKER, JURY, LOGISTICS, VENUE }
enum ContactStatus { PENDING, CALLED, CONFIRMED, REJECTED }
enum TaskPriority { LOW, MEDIUM, HIGH, CRITICAL }
enum TaskStatus { TODO, IN_PROGRESS, DONE }

// 2. PAYDAŞ MODELİ
class Stakeholder {
    private String id;
    private String name;
    private String contactPerson;
    private String phone;
    private String iban;
    private double budget;
    private StakeholderType type;
    private ContactStatus status;

    public Stakeholder(String name, String contactPerson, String phone, String iban, double budget, StakeholderType type) {
        this.id = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.iban = iban;
        this.budget = budget;
        this.type = type;
        this.status = ContactStatus.PENDING;
    }

    public Stakeholder(String id, String name, String contactPerson, String phone, String iban, double budget, StakeholderType type, ContactStatus status) {
        this.id = id;
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.iban = iban;
        this.budget = budget;
        this.type = type;
        this.status = status;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getContactPerson() { return contactPerson; }
    public String getPhone() { return phone; }
    public String getIban() { return iban; }
    public double getBudget() { return budget; }
    public StakeholderType getType() { return type; }
    public ContactStatus getStatus() { return status; }
    public void setStatus(ContactStatus status) { this.status = status; }

    public String toCsvLine() {
        return String.join(";", id, name, contactPerson, phone, iban != null ? iban : "NONE", String.valueOf(budget), type.name(), status.name());
    }

    public static Stakeholder fromCsvLine(String line) {
        String[] parts = line.split(";");
        return new Stakeholder(parts[0], parts[1], parts[2], parts[3], parts[4].equals("NONE") ? null : parts[4],
                Double.parseDouble(parts[5]), StakeholderType.valueOf(parts[6]), ContactStatus.valueOf(parts[7]));
    }

    @Override
    public String toString() {
        return String.format("[%s] %-18s | Yetkili: %-12s | Tel: %-11s | IBAN: %-26s | Bütçe: %-9.2f TL | Tip: %-9s | Durum: %s",
                id, name, contactPerson, phone, (iban != null ? iban : "Yok"), budget, type, status);
    }
}

// 3. GÖREV MODELİ
class Task {
    private String id;
    private String title;
    private TaskPriority priority;
    private TaskStatus status;
    private String assignedStakeholderId;

    public Task(String title, TaskPriority priority, String assignedStakeholderId) {
        this.id = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.title = title;
        this.priority = priority;
        this.status = TaskStatus.TODO;
        this.assignedStakeholderId = assignedStakeholderId;
    }

    public Task(String id, String title, TaskPriority priority, TaskStatus status, String assignedStakeholderId) {
        this.id = id;
        this.title = title;
        this.priority = priority;
        this.status = status;
        this.assignedStakeholderId = assignedStakeholderId;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public TaskPriority getPriority() { return priority; }
    public TaskStatus getStatus() { return status; }
    public String getAssignedStakeholderId() { return assignedStakeholderId; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public void setAssignedStakeholderId(String assignedStakeholderId) { this.assignedStakeholderId = assignedStakeholderId; }

    public String toCsvLine() {
        return String.join(";", id, title, priority.name(), status.name(), assignedStakeholderId != null ? assignedStakeholderId : "NONE");
    }

    public static Task fromCsvLine(String line) {
        String[] parts = line.split(";");
        return new Task(parts[0], parts[1], TaskPriority.valueOf(parts[2]), TaskStatus.valueOf(parts[3]),
                parts[4].equals("NONE") ? null : parts[4]);
    }

    @Override
    public String toString() {
        return String.format("[%s] %-25s | Öncelik: %-8s | Durum: %-12s | Paydaş ID: %s",
                id, title, priority, status, (assignedStakeholderId != null ? assignedStakeholderId : "Atanmadı"));
    }
}

// 4. DOĞRULAMA YARDIMCISI
class ValidationHelper {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+90|0)?[0-9]{10}$");
    private static final Pattern IBAN_PATTERN = Pattern.compile("^TR[0-9]{24}$");

    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.replaceAll("\\s+", "")).matches();
    }

    public static boolean isValidIban(String iban) {
        if (iban == null) return false;
        String clean = iban.replaceAll("\\s+", "").toUpperCase();
        return IBAN_PATTERN.matcher(clean).matches();
    }
}

// 5. DOSYA YÖNETİMİ VE RAPORLAMA KATMANI
class DataManager {
    private static final String STAKEHOLDER_FILE = "stakeholders.csv";
    private static final String TASK_FILE = "tasks.csv";
    private static final String REPORT_FILE = "event_summary_report.txt";

    public static void saveAll(List<Stakeholder> stakeholders, List<Task> tasks) {
        try (PrintWriter sw = new PrintWriter(new FileWriter(STAKEHOLDER_FILE));
             PrintWriter tw = new PrintWriter(new FileWriter(TASK_FILE))) {

            for (Stakeholder s : stakeholders) sw.println(s.toCsvLine());
            for (Task t : tasks) tw.println(t.toCsvLine());

            System.out.println("-> Veriler dosyalara kaydedildi.");
        } catch (IOException e) {
            System.err.println("Kayıt hatası: " + e.getMessage());
        }
    }

    public static void loadAll(List<Stakeholder> stakeholders, List<Task> tasks) {
        File sf = new File(STAKEHOLDER_FILE);
        File tf = new File(TASK_FILE);

        if (sf.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(sf))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (!line.trim().isEmpty()) stakeholders.add(Stakeholder.fromCsvLine(line.trim()));
                }
            } catch (Exception e) {
                System.err.println("Paydaş dosyası okunamadı: " + e.getMessage());
            }
        }

        if (tf.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(tf))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (!line.trim().isEmpty()) tasks.add(Task.fromCsvLine(line.trim()));
                }
            } catch (Exception e) {
                System.err.println("Görev dosyası okunamadı: " + e.getMessage());
            }
        }
    }

    public static void exportSummaryReport(List<Stakeholder> stakeholders, List<Task> tasks) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(REPORT_FILE))) {
            writer.println("==========================================");
            writer.println("   TUBITAK EMS - DETAYLI RAPOR ÇIKTISI    ");
            writer.println("==========================================");
            writer.println("Toplam Paydaş Sayısı : " + stakeholders.size());
            double totalBudget = stakeholders.stream().mapToDouble(Stakeholder::getBudget).sum();
            writer.printf("Toplam Ayrılan Bütçe : %.2f TL\n", totalBudget);

            long confirmedCount = stakeholders.stream().filter(s -> s.getStatus() == ContactStatus.CONFIRMED).count();
            writer.println("Onaylanan Paydaş Sayısı: " + confirmedCount);
            writer.println("------------------------------------------");
            writer.println("Toplam Görev Sayısı  : " + tasks.size());
            long doneTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
            long criticalTasks = tasks.stream().filter(t -> t.getPriority() == TaskPriority.CRITICAL).count();
            writer.println("Tamamlanan Görevler  : " + doneTasks);
            writer.println("Kritik Öncelikli Görevler: " + criticalTasks);
            writer.println("==========================================");
            writer.println("\nPAYDAŞ BAZLI GÖREV DAĞILIMI:");

            for (Stakeholder s : stakeholders) {
                writer.println("\n* Paydaş: " + s.getName() + " (" + s.getType() + ") - Durum: " + s.getStatus());
                List<Task> assigned = tasks.stream()
                        .filter(t -> s.getId().equals(t.getAssignedStakeholderId()))
                        .collect(Collectors.toList());
                if (assigned.isEmpty()) {
                    writer.println("  - Atanmış görev bulunmuyor.");
                } else {
                    for (Task t : assigned) {
                        writer.println("  - [" + t.getPriority() + "] " + t.getTitle() + " (" + t.getStatus() + ")");
                    }
                }
            }
            System.out.println("-> Detaylı rapor başarıyla dışa aktarıldı: " + REPORT_FILE);
        } catch (IOException e) {
            System.err.println("Rapor dışa aktarma hatası: " + e.getMessage());
        }
    }
}

// 6. ANA PROGRAM
public class TubitakEMSApp {
    private static final List<Stakeholder> stakeholders = new ArrayList<>();
    private static final List<Task> tasks = new ArrayList<>();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        DataManager.loadAll(stakeholders, tasks);

        if (stakeholders.isEmpty() && tasks.isEmpty()) {
            loadMockData();
        }

        while (true) {
            System.out.println("\n==========================================");
            System.out.println("   TUBITAK EVENT MANAGEMENT SYSTEM (EMS)  ");
            System.out.println("==========================================");
            System.out.println("1.  Paydaşları Listele");
            System.out.println("2.  Yeni Paydaş Ekle");
            System.out.println("3.  Paydaş Durumu Güncelle");
            System.out.println("4.  Paydaş Sil (Cascade Unassign)");
            System.out.println("5.  Görevleri Listele");
            System.out.println("6.  Yeni Görev Ekle");
            System.out.println("7.  Görev Durumu Güncelle");
            System.out.println("8.  Önceliğe Göre Görev Filtrele");
            System.out.println("9.  Paydaşa Göre Görevleri Listele");
            System.out.println("10. Sistem Analitik Raporu");
            System.out.println("11. Raporu Dosyaya Aktar (.txt)");
            System.out.println("12. Verileri Kaydet");
            System.out.println("0.  Çıkış ve Kaydet");
            System.out.print("Seçiminiz: ");

            String input = scanner.nextLine().trim();

            switch (input) {
                case "1": listStakeholders(); break;
                case "2": addStakeholder(); break;
                case "3": updateStakeholderStatus(); break;
                case "4": deleteStakeholder(); break;
                case "5": listTasks(); break;
                case "6": addTask(); break;
                case "7": updateTaskStatus(); break;
                case "8": filterTasksByPriority(); break;
                case "9": listTasksByStakeholder(); break;
                case "10": generateAnalyticsReport(); break;
                case "11": DataManager.exportSummaryReport(stakeholders, tasks); break;
                case "12": DataManager.saveAll(stakeholders, tasks); break;
                case "0":
                    DataManager.saveAll(stakeholders, tasks);
                    System.out.println("Sistem kapatıldı.");
                    return;
                default:
                    System.out.println("Geçersiz seçim! Lütfen tekrar deneyin.");
            }
        }
    }

    private static void listStakeholders() {
        System.out.println("\n--- TÜM PAYDAŞLAR ---");
        if (stakeholders.isEmpty()) {
            System.out.println("Kayıtlı paydaş bulunamadı.");
            return;
        }
        stakeholders.forEach(System.out::println);
    }

    private static void addStakeholder() {
        System.out.println("\n--- YENİ PAYDAŞ EKLE ---");
        System.out.print("Kurum / Paydaş Adı: ");
        String name = scanner.nextLine().trim();

        System.out.print("İletişim Kişisi: ");
        String contactPerson = scanner.nextLine().trim();

        String phone;
        while (true) {
            System.out.print("Telefon (Örn: 05xxxxxxxxx): ");
            phone = scanner.nextLine().trim();
            if (ValidationHelper.isValidPhone(phone)) break;
            System.out.println("Hata: Geçersiz telefon formatı!");
        }

        String iban;
        while (true) {
            System.out.print("TR IBAN No (TR ile başlayan 26 karakter, yoksa 0): ");
            iban = scanner.nextLine().trim().toUpperCase().replaceAll("\\s+", "");
            if (iban.equals("0")) {
                iban = null;
                break;
            }
            if (ValidationHelper.isValidIban(iban)) break;
            System.out.println("Hata: Geçersiz IBAN formatı!");
        }

        double budget = 0;
        while (true) {
            System.out.print("Ayrılan Bütçe (TL): ");
            try {
                budget = Double.parseDouble(scanner.nextLine().trim());
                if (budget >= 0) break;
            } catch (NumberFormatException ignored) {}
            System.out.println("Hata: Geçerli bir bütçe tutarı giriniz.");
        }

        System.out.println("Tür Seçin: " + Arrays.toString(StakeholderType.values()));
        System.out.print("Tür: ");
        StakeholderType type;
        try {
            type = StakeholderType.valueOf(scanner.nextLine().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            type = StakeholderType.VENUE;
        }

        Stakeholder s = new Stakeholder(name, contactPerson, phone, iban, budget, type);
        stakeholders.add(s);
        System.out.println("Paydaş başarıyla eklendi! ID: " + s.getId());
    }

    private static void updateStakeholderStatus() {
        listStakeholders();
        System.out.print("\nDurumu güncellenecek Paydaş ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Optional<Stakeholder> target = stakeholders.stream().filter(s -> s.getId().equals(id)).findFirst();
        if (target.isEmpty()) {
            System.out.println("Paydaş bulunamadı.");
            return;
        }

        System.out.println("Yeni Durum: " + Arrays.toString(ContactStatus.values()));
        System.out.print("Seçim: ");
        try {
            ContactStatus status = ContactStatus.valueOf(scanner.nextLine().trim().toUpperCase());
            target.get().setStatus(status);
            System.out.println("Durum güncellendi.");
        } catch (IllegalArgumentException e) {
            System.out.println("Hata: Geçersiz durum seçimi!");
        }
    }

    private static void deleteStakeholder() {
        listStakeholders();
        System.out.print("\nSilinecek Paydaş ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Optional<Stakeholder> target = stakeholders.stream().filter(s -> s.getId().equals(id)).findFirst();
        if (target.isEmpty()) {
            System.out.println("Paydaş bulunamadı.");
            return;
        }

        stakeholders.remove(target.get());
        // Cascade: Bu paydaşa atanmış görevlerin atamasını kaldır
        tasks.stream()
                .filter(t -> id.equals(t.getAssignedStakeholderId()))
                .forEach(t -> t.setAssignedStakeholderId(null));

        System.out.println("Paydaş silindi ve ilişkili görevlerin ataması kaldırıldı.");
    }

    private static void listTasks() {
        System.out.println("\n--- TÜM GÖREVLER ---");
        if (tasks.isEmpty()) {
            System.out.println("Kayıtlı görev bulunamadı.");
            return;
        }
        tasks.forEach(System.out::println);
    }

    private static void addTask() {
        System.out.println("\n--- YENİ GÖREV EKLE ---");
        System.out.print("Görev Başlığı: ");
        String title = scanner.nextLine().trim();

        System.out.println("Öncelik: " + Arrays.toString(TaskPriority.values()));
        System.out.print("Seçim: ");
        TaskPriority priority;
        try {
            priority = TaskPriority.valueOf(scanner.nextLine().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            priority = TaskPriority.MEDIUM;
        }

        System.out.print("Atanacak Paydaş ID (Yoksa boş bırakın): ");
        String inputId = scanner.nextLine().trim().toUpperCase();
        String assignedId = null;
        if (!inputId.isEmpty() && stakeholders.stream().anyMatch(s -> s.getId().equals(inputId))) {
            assignedId = inputId;
        }

        Task task = new Task(title, priority, assignedId);
        tasks.add(task);
        System.out.println("Görev eklendi! ID: " + task.getId());
    }

    private static void updateTaskStatus() {
        listTasks();
        System.out.print("\nDurumu güncellenecek Görev ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Optional<Task> target = tasks.stream().filter(t -> t.getId().equals(id)).findFirst();
        if (target.isEmpty()) {
            System.out.println("Görev bulunamadı.");
            return;
        }

        System.out.println("Yeni Durum: " + Arrays.toString(TaskStatus.values()));
        System.out.print("Seçim: ");
        try {
            TaskStatus status = TaskStatus.valueOf(scanner.nextLine().trim().toUpperCase());
            target.get().setStatus(status);
            System.out.println("Görev durumu güncellendi.");
        } catch (IllegalArgumentException e) {
            System.out.println("Hata: Geçersiz durum seçimi!");
        }
    }

    private static void filterTasksByPriority() {
        System.out.println("Filtrelenecek Öncelik: " + Arrays.toString(TaskPriority.values()));
        System.out.print("Seçim: ");
        try {
            TaskPriority priority = TaskPriority.valueOf(scanner.nextLine().trim().toUpperCase());
            List<Task> filtered = tasks.stream()
                    .filter(t -> t.getPriority() == priority)
                    .collect(Collectors.toList());

            System.out.println("\n--- " + priority + " ÖNCELİKLİ GÖREVLER ---");
            if (filtered.isEmpty()) {
                System.out.println("Bu öncelikte görev bulunmuyor.");
            } else {
                filtered.forEach(System.out::println);
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Geçersiz öncelik türü!");
        }
    }

    private static void listTasksByStakeholder() {
        listStakeholders();
        System.out.print("\nGörevleri görüntülenecek Paydaş ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        List<Task> stakeholderTasks = tasks.stream()
                .filter(t -> id.equals(t.getAssignedStakeholderId()))
                .collect(Collectors.toList());

        System.out.println("\n--- PAYDAŞA AİT GÖREVLER (ID: " + id + ") ---");
        if (stakeholderTasks.isEmpty()) {
            System.out.println("Bu paydaşa atanmış görev bulunmuyor.");
        } else {
            stakeholderTasks.forEach(System.out::println);
        }
    }

    private static void generateAnalyticsReport() {
        System.out.println("\n==========================================");
        System.out.println("          SİSTEM RAPORU & ANALİTİK        ");
        System.out.println("==========================================");
        System.out.println("Toplam Paydaş Sayısı : " + stakeholders.size());

        double totalBudget = stakeholders.stream().mapToDouble(Stakeholder::getBudget).sum();
        System.out.printf("Toplam Ayrılan Bütçe : %.2f TL\n", totalBudget);

        long confirmedCount = stakeholders.stream().filter(s -> s.getStatus() == ContactStatus.CONFIRMED).count();
        System.out.println("Onaylanan Paydaşlar  : " + confirmedCount);

        System.out.println("------------------------------------------");
        System.out.println("Toplam Görev Sayısı  : " + tasks.size());
        long doneTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
        long criticalTasks = tasks.stream().filter(t -> t.getPriority() == TaskPriority.CRITICAL).count();
        System.out.println("Tamamlanan Görevler  : " + doneTasks);
        System.out.println("Kritik Öncelikli Görevler: " + criticalTasks);
        System.out.println("==========================================");
    }

    private static void loadMockData() {
        stakeholders.add(new Stakeholder("Grand Otel", "Ahmet Bey", "05551112233", "TR120006200000012345678901", 45000.0, StakeholderType.HOTEL));
        stakeholders.add(new Stakeholder("Ana Konferans Salonu", "Mehmet Bey", "05442223344", "TR340006200000098765432101", 30000.0, StakeholderType.VENUE));
        tasks.add(new Task("Konuşmacı Otel Rezervasyonu", TaskPriority.CRITICAL, stakeholders.get(0).getId()));
        tasks.add(new Task("Ses Sistemi Kontrolü", TaskPriority.HIGH, stakeholders.get(1).getId()));
    }
}