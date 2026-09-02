import java.io.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// 1. ÖZEL İSTİSNA SINIFLARI
class EntityNotFoundException extends Exception {
    public EntityNotFoundException(String message) { super(message); }
}

class ValidationException extends Exception {
    public ValidationException(String message) { super(message); }
}

// 2. ENUMLAR
enum StakeholderType { HOTEL, SPEAKER, JURY, LOGISTICS, VENUE }
enum ContactStatus { PENDING, CALLED, CONFIRMED, REJECTED }
enum TaskPriority {
    LOW(1), MEDIUM(2), HIGH(3), CRITICAL(4);
    private final int weight;
    TaskPriority(int weight) { this.weight = weight; }
    public int getWeight() { return weight; }
}
enum TaskStatus { TODO, IN_PROGRESS, DONE }

// 3. LOGLAMA VE BİLDİRİM SERVİSLERİ
class AuditLogger {
    private static final String LOG_FILE = "activity_logs.txt";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void log(String action) {
        String logEntry = String.format("[%s] %s", LocalDateTime.now().format(FORMATTER), action);
        try (PrintWriter pw = new PrintWriter(new FileWriter(LOG_FILE, true))) {
            pw.println(logEntry);
        } catch (IOException e) {
            System.err.println("Log yazılamadı: " + e.getMessage());
        }
    }
}

class NotificationService {
    public static void notifyCriticalTask(Task task) {
        if (task.getPriority() == TaskPriority.CRITICAL) {
            System.out.println("\n[BİLDİRİM - KRİTİK GÖREV]: '" + task.getTitle() + "' başlıklı kritik görev açıldı! Öncelikli takip gereklidir.");
            AuditLogger.log("Kritik görev uyarısı tetiklendi: " + task.getTitle());
        }
    }
}

// 4. PAYDAŞ MODELİ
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

// 5. GÖREV MODELİ
class Task {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private String id;
    private String title;
    private TaskPriority priority;
    private TaskStatus status;
    private LocalDate deadline;
    private String assignedStakeholderId;

    public Task(String title, TaskPriority priority, LocalDate deadline, String assignedStakeholderId) {
        this.id = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.title = title;
        this.priority = priority;
        this.status = TaskStatus.TODO;
        this.deadline = deadline;
        this.assignedStakeholderId = assignedStakeholderId;
    }

    public Task(String id, String title, TaskPriority priority, TaskStatus status, LocalDate deadline, String assignedStakeholderId) {
        this.id = id;
        this.title = title;
        this.priority = priority;
        this.status = status;
        this.deadline = deadline;
        this.assignedStakeholderId = assignedStakeholderId;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public TaskPriority getPriority() { return priority; }
    public TaskStatus getStatus() { return status; }
    public LocalDate getDeadline() { return deadline; }
    public String getAssignedStakeholderId() { return assignedStakeholderId; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public void setAssignedStakeholderId(String assignedStakeholderId) { this.assignedStakeholderId = assignedStakeholderId; }

    public boolean isOverdue() {
        return status != TaskStatus.DONE && deadline != null && deadline.isBefore(LocalDate.now());
    }

    public String toCsvLine() {
        return String.join(";", id, title, priority.name(), status.name(),
                deadline != null ? deadline.format(FORMATTER) : "NONE",
                assignedStakeholderId != null ? assignedStakeholderId : "NONE");
    }

    public static Task fromCsvLine(String line) {
        String[] parts = line.split(";");
        LocalDate parsedDate = parts[4].equals("NONE") ? null : LocalDate.parse(parts[4], FORMATTER);
        return new Task(parts[0], parts[1], TaskPriority.valueOf(parts[2]), TaskStatus.valueOf(parts[3]),
                parsedDate, parts[5].equals("NONE") ? null : parts[5]);
    }

    @Override
    public String toString() {
        String overdueTag = isOverdue() ? " [!! GECİKTİ !!]" : "";
        String dateStr = deadline != null ? deadline.format(FORMATTER) : "Belirtilmedi";
        return String.format("[%s] %-24s | Öncelik: %-8s | Durum: %-11s | Son Tarih: %-10s | Paydaş ID: %-6s%s",
                id, title, priority, status, dateStr, (assignedStakeholderId != null ? assignedStakeholderId : "Yok"), overdueTag);
    }
}

// 6. GENERIC REPOSITORY
interface Repository<T> {
    void add(T item);
    List<T> getAll();
    Optional<T> findById(String id);
    void remove(T item);
}

class StakeholderRepository implements Repository<Stakeholder> {
    private final List<Stakeholder> list = new ArrayList<>();
    public void add(Stakeholder item) { list.add(item); }
    public List<Stakeholder> getAll() { return list; }
    public Optional<Stakeholder> findById(String id) {
        return list.stream().filter(s -> s.getId().equalsIgnoreCase(id)).findFirst();
    }
    public void remove(Stakeholder item) { list.remove(item); }
}

class TaskRepository implements Repository<Task> {
    private final List<Task> list = new ArrayList<>();
    public void add(Task item) { list.add(item); }
    public List<Task> getAll() { return list; }
    public Optional<Task> findById(String id) {
        return list.stream().filter(t -> t.getId().equalsIgnoreCase(id)).findFirst();
    }
    public void remove(Task item) { list.remove(item); }
}

// 7. DOĞRULAMA YARDIMCISI
class ValidationHelper {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+90|0)?[0-9]{10}$");
    private static final Pattern IBAN_PATTERN = Pattern.compile("^TR[0-9]{24}$");

    public static void validatePhone(String phone) throws ValidationException {
        if (phone == null || !PHONE_PATTERN.matcher(phone.replaceAll("\\s+", "")).matches()) {
            throw new ValidationException("Geçersiz telefon numarası formatı!");
        }
    }

    public static void validateIban(String iban) throws ValidationException {
        if (iban != null && !iban.equals("0") && !IBAN_PATTERN.matcher(iban.replaceAll("\\s+", "").toUpperCase()).matches()) {
            throw new ValidationException("Geçersiz TR IBAN formatı!");
        }
    }
}

// 8. VERİ VE RAPORLAMA KATMANI
class DataManager {
    private static final String STAKEHOLDER_FILE = "stakeholders.csv";
    private static final String TASK_FILE = "tasks.csv";
    private static final String REPORT_FILE = "event_summary_report.txt";

    public static void saveAll(List<Stakeholder> stakeholders, List<Task> tasks) {
        try (PrintWriter sw = new PrintWriter(new FileWriter(STAKEHOLDER_FILE));
             PrintWriter tw = new PrintWriter(new FileWriter(TASK_FILE))) {

            for (Stakeholder s : stakeholders) sw.println(s.toCsvLine());
            for (Task t : tasks) tw.println(t.toCsvLine());

            System.out.println("-> Veriler kaydedildi.");
            AuditLogger.log("Veriler dosyalara kaydedildi.");
        } catch (IOException e) {
            System.err.println("Kayıt hatası: " + e.getMessage());
        }
    }

    public static void loadAll(StakeholderRepository sRepo, TaskRepository tRepo) {
        File sf = new File(STAKEHOLDER_FILE);
        File tf = new File(TASK_FILE);

        if (sf.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(sf))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (!line.trim().isEmpty()) sRepo.add(Stakeholder.fromCsvLine(line.trim()));
                }
            } catch (Exception e) {
                System.err.println("Paydaş dosyası okunamadı: " + e.getMessage());
            }
        }

        if (tf.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(tf))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (!line.trim().isEmpty()) tRepo.add(Task.fromCsvLine(line.trim()));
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
            writer.println("Rapor Tarihi         : " + LocalDate.now());
            writer.println("Toplam Paydaş Sayısı : " + stakeholders.size());
            double totalBudget = stakeholders.stream().mapToDouble(Stakeholder::getBudget).sum();
            writer.printf("Toplam Ayrılan Bütçe : %.2f TL\n", totalBudget);

            long confirmedCount = stakeholders.stream().filter(s -> s.getStatus() == ContactStatus.CONFIRMED).count();
            writer.println("Onaylanan Paydaşlar  : " + confirmedCount);
            writer.println("------------------------------------------");
            writer.println("Toplam Görev Sayısı  : " + tasks.size());
            long doneTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
            long overdueTasks = tasks.stream().filter(Task::isOverdue).count();
            writer.println("Tamamlanan Görevler  : " + doneTasks);
            writer.println("Geciken Görev Sayısı : " + overdueTasks);
            writer.println("==========================================");

            System.out.println("-> Rapor başarıyla oluşturuldu: " + REPORT_FILE);
            AuditLogger.log("Operasyon raporu oluşturuldu.");
        } catch (IOException e) {
            System.err.println("Rapor hatası: " + e.getMessage());
        }
    }
}

// 9. ANA UYGULAMA (CLI)
public class TubitakEMSApp {
    private static final StakeholderRepository stakeholderRepo = new StakeholderRepository();
    private static final TaskRepository taskRepo = new TaskRepository();
    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static void main(String[] args) {
        DataManager.loadAll(stakeholderRepo, taskRepo);

        if (stakeholderRepo.getAll().isEmpty() && taskRepo.getAll().isEmpty()) {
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
            System.out.println("8.  Geciken Görevleri Listele (Overdue)");
            System.out.println("9.  Görevleri Öncelik ve Tarihe Göre Sırala");
            System.out.println("10. Kategori Bazlı Bütçe Dağılımını İncele");
            System.out.println("11. Metne Göre Görev Ara");
            System.out.println("12. Rapor Çıkar (.txt)");
            System.out.println("13. Verileri Kaydet");
            System.out.println("0.  Çıkış ve Kaydet");
            System.out.print("Seçiminiz: ");

            String input = scanner.nextLine().trim();

            try {
                switch (input) {
                    case "1": listStakeholders(); break;
                    case "2": addStakeholder(); break;
                    case "3": updateStakeholderStatus(); break;
                    case "4": deleteStakeholder(); break;
                    case "5": listTasks(); break;
                    case "6": addTask(); break;
                    case "7": updateTaskStatus(); break;
                    case "8": listOverdueTasks(); break;
                    case "9": listSortedTasks(); break;
                    case "10": showBudgetBreakdownByCategory(); break;
                    case "11": searchTasks(); break;
                    case "12": DataManager.exportSummaryReport(stakeholderRepo.getAll(), taskRepo.getAll()); break;
                    case "13": DataManager.saveAll(stakeholderRepo.getAll(), taskRepo.getAll()); break;
                    case "0":
                        DataManager.saveAll(stakeholderRepo.getAll(), taskRepo.getAll());
                        System.out.println("Sistem kapatıldı.");
                        return;
                    default:
                        System.out.println("Geçersiz seçim!");
                }
            } catch (EntityNotFoundException | ValidationException e) {
                System.out.println("[Hata]: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("[Sistem Hatası]: " + e.getMessage());
            }
        }
    }

    private static void listStakeholders() {
        System.out.println("\n--- TÜM PAYDAŞLAR ---");
        List<Stakeholder> list = stakeholderRepo.getAll();
        if (list.isEmpty()) {
            System.out.println("Kayıtlı paydaş yok.");
            return;
        }
        list.forEach(System.out::println);
    }

    private static void addStakeholder() throws ValidationException {
        System.out.println("\n--- YENİ PAYDAŞ EKLE ---");
        System.out.print("Kurum / Paydaş Adı: ");
        String name = scanner.nextLine().trim();

        System.out.print("İletişim Kişisi: ");
        String contactPerson = scanner.nextLine().trim();

        System.out.print("Telefon: ");
        String phone = scanner.nextLine().trim();
        ValidationHelper.validatePhone(phone);

        System.out.print("TR IBAN (Yoksa 0): ");
        String iban = scanner.nextLine().trim().toUpperCase().replaceAll("\\s+", "");
        ValidationHelper.validateIban(iban);
        if (iban.equals("0")) iban = null;

        System.out.print("Bütçe (TL): ");
        double budget = Double.parseDouble(scanner.nextLine().trim());

        System.out.println("Tür: " + Arrays.toString(StakeholderType.values()));
        System.out.print("Seçim: ");
        StakeholderType type = StakeholderType.valueOf(scanner.nextLine().trim().toUpperCase());

        Stakeholder s = new Stakeholder(name, contactPerson, phone, iban, budget, type);
        stakeholderRepo.add(s);
        AuditLogger.log("Yeni paydaş eklendi: " + s.getName() + " [ID: " + s.getId() + "]");
        System.out.println("Paydaş eklendi! ID: " + s.getId());
    }

    private static void updateStakeholderStatus() throws EntityNotFoundException {
        listStakeholders();
        System.out.print("\nPaydaş ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Stakeholder target = stakeholderRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Paydaş bulunamadı: " + id));

        System.out.println("Yeni Durum: " + Arrays.toString(ContactStatus.values()));
        System.out.print("Seçim: ");
        ContactStatus newStatus = ContactStatus.valueOf(scanner.nextLine().trim().toUpperCase());
        target.setStatus(newStatus);
        AuditLogger.log("Paydaş durumu güncellendi: " + target.getName() + " -> " + newStatus);
        System.out.println("Durum güncellendi.");
    }

    private static void deleteStakeholder() throws EntityNotFoundException {
        listStakeholders();
        System.out.print("\nSilinecek Paydaş ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Stakeholder target = stakeholderRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Paydaş bulunamadı: " + id));

        stakeholderRepo.remove(target);
        taskRepo.getAll().stream()
                .filter(t -> id.equals(t.getAssignedStakeholderId()))
                .forEach(t -> t.setAssignedStakeholderId(null));

        AuditLogger.log("Paydaş silindi [ID: " + id + "]");
        System.out.println("Paydaş silindi ve görev bağları temizlendi.");
    }

    private static void listTasks() {
        System.out.println("\n--- TÜM GÖREVLER ---");
        List<Task> list = taskRepo.getAll();
        if (list.isEmpty()) {
            System.out.println("Kayıtlı görev yok.");
            return;
        }
        list.forEach(System.out::println);
    }

    private static void addTask() {
        System.out.println("\n--- YENİ GÖREV EKLE ---");
        System.out.print("Başlık: ");
        String title = scanner.nextLine().trim();

        System.out.println("Öncelik: " + Arrays.toString(TaskPriority.values()));
        System.out.print("Seçim: ");
        TaskPriority priority = TaskPriority.valueOf(scanner.nextLine().trim().toUpperCase());

        System.out.print("Son Teslim Tarihi (YYYY-AA-GG, yoksa boş bırakın): ");
        String dateInput = scanner.nextLine().trim();
        LocalDate deadline = null;
        if (!dateInput.isEmpty()) {
            try {
                deadline = LocalDate.parse(dateInput, DATE_FORMAT);
            } catch (DateTimeParseException e) {
                System.out.println("Geçersiz tarih formatı!");
            }
        }

        System.out.print("Atanacak Paydaş ID (Yoksa boş bırakın): ");
        String inputId = scanner.nextLine().trim().toUpperCase();
        String assignedId = null;
        if (!inputId.isEmpty() && stakeholderRepo.findById(inputId).isPresent()) {
            assignedId = inputId;
        }

        Task task = new Task(title, priority, deadline, assignedId);
        taskRepo.add(task);
        NotificationService.notifyCriticalTask(task);
        AuditLogger.log("Yeni görev eklendi: " + task.getTitle() + " [Öncelik: " + priority + "]");
        System.out.println("Görev eklendi! ID: " + task.getId());
    }

    private static void updateTaskStatus() throws EntityNotFoundException {
        listTasks();
        System.out.print("\nGörev ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Task target = taskRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Görev bulunamadı: " + id));

        System.out.println("Yeni Durum: " + Arrays.toString(TaskStatus.values()));
        System.out.print("Seçim: ");
        TaskStatus newStatus = TaskStatus.valueOf(scanner.nextLine().trim().toUpperCase());
        target.setStatus(newStatus);
        AuditLogger.log("Görev durumu güncellendi: " + target.getTitle() + " -> " + newStatus);
        System.out.println("Görev durumu güncellendi.");
    }

    private static void listOverdueTasks() {
        System.out.println("\n--- GECİKEN GÖREVLER (OVERDUE) ---");
        List<Task> overdue = taskRepo.getAll().stream().filter(Task::isOverdue).collect(Collectors.toList());
        if (overdue.isEmpty()) {
            System.out.println("Geciken herhangi bir görev bulunmuyor.");
        } else {
            overdue.forEach(System.out::println);
        }
    }

    private static void listSortedTasks() {
        System.out.println("\n--- ÖNCELİK VE TARİHE GÖRE SIRALI GÖREVLER ---");
        List<Task> sorted = taskRepo.getAll().stream()
                .sorted(Comparator.comparing((Task t) -> t.getPriority().getWeight(), Comparator.reverseOrder())
                        .thenComparing(t -> t.getDeadline() != null ? t.getDeadline() : LocalDate.MAX))
                .collect(Collectors.toList());

        if (sorted.isEmpty()) {
            System.out.println("Kayıtlı görev bulunmuyor.");
        } else {
            sorted.forEach(System.out::println);
        }
    }

    private static void showBudgetBreakdownByCategory() {
        System.out.println("\n==========================================");
        System.out.println("     KATEGORİ BAZLI BÜTÇE DAĞILIMI        ");
        System.out.println("==========================================");

        Map<StakeholderType, Double> breakdown = stakeholderRepo.getAll().stream()
                .collect(Collectors.groupingBy(
                        Stakeholder::getType,
                        Collectors.summingDouble(Stakeholder::getBudget)
                ));

        if (breakdown.isEmpty()) {
            System.out.println("Kayıtlı veri bulunmuyor.");
            return;
        }

        breakdown.forEach((type, sum) ->
                System.out.printf("Kategori: %-12s | Toplam Bütçe: %10.2f TL\n", type, sum)
        );
        System.out.println("==========================================");
    }

    private static void searchTasks() {
        System.out.print("\nAranacak Kelime / Başlık: ");
        String keyword = scanner.nextLine().trim().toLowerCase();

        List<Task> results = taskRepo.getAll().stream()
                .filter(t -> t.getTitle().toLowerCase().contains(keyword))
                .collect(Collectors.toList());

        System.out.println("\n--- ARAMA SONUÇLARI ---");
        if (results.isEmpty()) {
            System.out.println("Eşleşen görev bulunamadı.");
        } else {
            results.forEach(System.out::println);
        }
    }

    private static void loadMockData() {
        Stakeholder s1 = new Stakeholder("Grand Otel", "Ahmet Bey", "05551112233", "TR120006200000012345678901", 45000.0, StakeholderType.HOTEL);
        Stakeholder s2 = new Stakeholder("Lojistik A.Ş.", "Can Bey", "05333334455", "TR560006200000011223344556", 18500.0, StakeholderType.LOGISTICS);
        stakeholderRepo.add(s1);
        stakeholderRepo.add(s2);
        taskRepo.add(new Task("Konuşmacı Otel Rezervasyonu", TaskPriority.CRITICAL, LocalDate.now().minusDays(1), s1.getId()));
        taskRepo.add(new Task("Transfer Araçları Koordinasyonu", TaskPriority.HIGH, LocalDate.now().plusDays(2), s2.getId()));
    }
}