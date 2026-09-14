import java.io.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// 1. ÖZEL İSTİSNA SINIFLARI
class EntityNotFoundException extends Exception {
    public EntityNotFoundException(String message) { super(message); }
}

class ValidationException extends Exception {
    public ValidationException(String message) { super(message); }
}

class AccessDeniedException extends Exception {
    public AccessDeniedException(String message) { super(message); }
}

// 2. ENUMLAR
enum Role { ADMIN, OPERATOR }
enum StakeholderType { HOTEL, SPEAKER, JURY, LOGISTICS, VENUE }
enum ContactStatus { PENDING, CALLED, CONFIRMED, REJECTED }
enum TaskPriority {
    LOW(1), MEDIUM(2), HIGH(3), CRITICAL(4);
    private final int weight;
    TaskPriority(int weight) { this.weight = weight; }
    public int getWeight() { return weight; }
}
enum TaskStatus { TODO, IN_PROGRESS, DONE }

// 3. STRATEGY PATTERN
interface CostStrategy {
    double applyDiscount(double baseCost);
    String getStrategyName();
}

class StandardCostStrategy implements CostStrategy {
    public double applyDiscount(double baseCost) { return baseCost; }
    public String getStrategyName() { return "Standart Fiyatlandırma"; }
}

class InstitutionalPartnerStrategy implements CostStrategy {
    public double applyDiscount(double baseCost) { return baseCost * 0.85; }
    public String getStrategyName() { return "Kurumsal Partner İndirimi (%15)"; }
}

class UrgentProcurementStrategy implements CostStrategy {
    public double applyDiscount(double baseCost) { return baseCost * 1.10; }
    public String getStrategyName() { return "Acil Tedarik Primi (+%10)"; }
}

// 4. MEMENTO PATTERN (SİSTEM DURUMU GERİ ALMA)
class SystemSnapshot {
    private final List<String> stakeholderCsvLines;
    private final List<String> taskCsvLines;
    private final LocalDateTime timestamp;

    public SystemSnapshot(List<Stakeholder> stakeholders, List<Task> tasks) {
        this.stakeholderCsvLines = stakeholders.stream().map(Stakeholder::toCsvLine).collect(Collectors.toList());
        this.taskCsvLines = tasks.stream().map(Task::toCsvLine).collect(Collectors.toList());
        this.timestamp = LocalDateTime.now();
    }

    public List<String> getStakeholderCsvLines() { return stakeholderCsvLines; }
    public List<String> getTaskCsvLines() { return taskCsvLines; }
    public LocalDateTime getTimestamp() { return timestamp; }
}

class SystemCaretaker {
    private final Deque<SystemSnapshot> history = new ArrayDeque<>();

    public void saveSnapshot(List<Stakeholder> stakeholders, List<Task> tasks) {
        history.push(new SystemSnapshot(stakeholders, tasks));
        if (history.size() > 5) {
            history.removeLast(); // Son 5 anlık görüntüyü tut
        }
    }

    public Optional<SystemSnapshot> undo() {
        if (history.isEmpty()) return Optional.empty();
        return Optional.of(history.pop());
    }

    public boolean hasSnapshots() {
        return !history.isEmpty();
    }
}

// 5. ÖN BELLEK KATMANI
class CacheManager {
    private static final Map<String, Object> cache = new HashMap<>();
    public static void put(String key, Object value) { cache.put(key, value); }
    public static Object get(String key) { return cache.get(key); }
    public static void clear() { cache.clear(); }
}

// 6. OBSERVER PATTERN
interface TaskEventListener {
    void onTaskCreated(Task task);
    void onTaskStatusChanged(Task task, TaskStatus oldStatus, TaskStatus newStatus);
}

class SystemNotificationListener implements TaskEventListener {
    @Override
    public void onTaskCreated(Task task) {
        if (task.getPriority() == TaskPriority.CRITICAL) {
            System.out.println("\n[EVENT ALERT]: Kritik görev oluşturuldu: " + task.getTitle());
        }
    }

    @Override
    public void onTaskStatusChanged(Task task, TaskStatus oldStatus, TaskStatus newStatus) {
        if (newStatus == TaskStatus.DONE) {
            System.out.println("\n[EVENT SUCCESS]: Görev tamamlandı: " + task.getTitle());
        }
    }
}

// 7. ASENKRON LOGLAMA
class AsyncNotificationService {
    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static final String LOG_FILE = "activity_logs.txt";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void logAsync(String action) {
        CompletableFuture.runAsync(() -> {
            String entry = String.format("[%s] [Thread: %s] %s",
                    LocalDateTime.now().format(FORMATTER), Thread.currentThread().getName(), action);
            try (PrintWriter pw = new PrintWriter(new FileWriter(LOG_FILE, true))) {
                pw.println(entry);
            } catch (IOException ignored) {}
        }, executor);
    }

    public static void shutdown() { executor.shutdown(); }
}

// 8. MODELLER
class Stakeholder {
    private String id;
    private String name;
    private String contactPerson;
    private String phone;
    private String email;
    private String iban;
    private double budget;
    private StakeholderType type;
    private ContactStatus status;
    private boolean isDeleted;

    public Stakeholder(String name, String contactPerson, String phone, String email, String iban, double budget, StakeholderType type) {
        this.id = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.email = email;
        this.iban = iban;
        this.budget = budget;
        this.type = type;
        this.status = ContactStatus.PENDING;
        this.isDeleted = false;
    }

    public Stakeholder(String id, String name, String contactPerson, String phone, String email, String iban, double budget, StakeholderType type, ContactStatus status, boolean isDeleted) {
        this.id = id;
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.email = email;
        this.iban = iban;
        this.budget = budget;
        this.type = type;
        this.status = status;
        this.isDeleted = isDeleted;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getContactPerson() { return contactPerson; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getIban() { return iban; }
    public double getBudget() { return budget; }
    public StakeholderType getType() { return type; }
    public ContactStatus getStatus() { return status; }
    public boolean isDeleted() { return isDeleted; }

    public void setStatus(ContactStatus status) { this.status = status; }
    public void setDeleted(boolean deleted) { isDeleted = deleted; }

    public String toCsvLine() {
        return String.join(";", id, name, contactPerson, phone, email != null ? email : "NONE",
                iban != null ? iban : "NONE", String.valueOf(budget), type.name(), status.name(), String.valueOf(isDeleted));
    }

    public static Stakeholder fromCsvLine(String line) {
        String[] parts = line.split(";");
        boolean deleted = parts.length > 9 && Boolean.parseBoolean(parts[9]);
        return new Stakeholder(parts[0], parts[1], parts[2], parts[3],
                parts[4].equals("NONE") ? null : parts[4],
                parts[5].equals("NONE") ? null : parts[5],
                Double.parseDouble(parts[6]), StakeholderType.valueOf(parts[7]), ContactStatus.valueOf(parts[8]), deleted);
    }

    @Override
    public String toString() {
        String tag = isDeleted ? " [PASİF]" : "";
        return String.format("[%s] %-16s | Yetkili: %-10s | Tel: %-11s | Mail: %-18s | Bütçe: %-8.2f TL | %-9s | %s%s",
                id, name, contactPerson, phone, (email != null ? email : "Yok"), budget, type, status, tag);
    }
}

class Task {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private String id;
    private String title;
    private TaskPriority priority;
    private TaskStatus status;
    private LocalDate deadline;
    private double estimatedCost;
    private String assignedStakeholderId;

    private Task(Builder builder) {
        this.id = builder.id != null ? builder.id : UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.title = builder.title;
        this.priority = builder.priority;
        this.status = builder.status != null ? builder.status : TaskStatus.TODO;
        this.deadline = builder.deadline;
        this.estimatedCost = builder.estimatedCost;
        this.assignedStakeholderId = builder.assignedStakeholderId;
    }

    public static class Builder {
        private String id;
        private final String title;
        private TaskPriority priority = TaskPriority.MEDIUM;
        private TaskStatus status = TaskStatus.TODO;
        private LocalDate deadline;
        private double estimatedCost = 0.0;
        private String assignedStakeholderId;

        public Builder(String title) { this.title = title; }
        public Builder id(String id) { this.id = id; return this; }
        public Builder priority(TaskPriority priority) { this.priority = priority; return this; }
        public Builder status(TaskStatus status) { this.status = status; return this; }
        public Builder deadline(LocalDate deadline) { this.deadline = deadline; return this; }
        public Builder estimatedCost(double cost) { this.estimatedCost = cost; return this; }
        public Builder assignedStakeholderId(String id) { this.assignedStakeholderId = id; return this; }
        public Task build() { return new Task(this); }
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public TaskPriority getPriority() { return priority; }
    public TaskStatus getStatus() { return status; }
    public LocalDate getDeadline() { return deadline; }
    public double getEstimatedCost() { return estimatedCost; }
    public String getAssignedStakeholderId() { return assignedStakeholderId; }
    public void setStatus(TaskStatus status) { this.status = status; }

    public boolean isOverdue() {
        return status != TaskStatus.DONE && deadline != null && deadline.isBefore(LocalDate.now());
    }

    public boolean isImminentRisk() {
        if (status == TaskStatus.DONE || deadline == null) return false;
        long days = ChronoUnit.DAYS.between(LocalDate.now(), deadline);
        return days >= 0 && days <= 2 && priority == TaskPriority.CRITICAL;
    }

    public String toCsvLine() {
        return String.join(";", id, title, priority.name(), status.name(),
                deadline != null ? deadline.format(FORMATTER) : "NONE",
                String.valueOf(estimatedCost),
                assignedStakeholderId != null ? assignedStakeholderId : "NONE");
    }

    public static Task fromCsvLine(String line) {
        String[] parts = line.split(";");
        LocalDate parsedDate = parts[4].equals("NONE") ? null : LocalDate.parse(parts[4], FORMATTER);
        double cost = parts.length > 5 && !parts[5].equals("NONE") ? Double.parseDouble(parts[5]) : 0.0;
        String stakeholder = parts.length > 6 ? (parts[6].equals("NONE") ? null : parts[6]) : null;

        return new Task.Builder(parts[1])
                .id(parts[0])
                .priority(TaskPriority.valueOf(parts[2]))
                .status(TaskStatus.valueOf(parts[3]))
                .deadline(parsedDate)
                .estimatedCost(cost)
                .assignedStakeholderId(stakeholder)
                .build();
    }

    @Override
    public String toString() {
        String tag = isOverdue() ? " [!! GECİKTİ !!]" : (isImminentRisk() ? " [! ACİL RİSK !]" : "");
        String dateStr = deadline != null ? deadline.format(FORMATTER) : "Belirtilmedi";
        return String.format("[%s] %-20s | %-8s | %-10s | %-8.2f TL | Son: %-10s | Paydaş: %-6s%s",
                id, title, priority, status, estimatedCost, dateStr, (assignedStakeholderId != null ? assignedStakeholderId : "Yok"), tag);
    }
}

// 9. REPOSITORY
interface Repository<T> {
    void add(T item);
    List<T> getAll();
    Optional<T> findById(String id);
    void remove(T item);
    void clearAll();
}

class StakeholderRepository implements Repository<Stakeholder> {
    private final List<Stakeholder> list = new ArrayList<>();
    public void add(Stakeholder item) { list.add(item); CacheManager.clear(); }
    public List<Stakeholder> getAll() { return list; }
    public List<Stakeholder> getActive() {
        return list.stream().filter(s -> !s.isDeleted()).collect(Collectors.toList());
    }
    public Optional<Stakeholder> findById(String id) {
        return list.stream().filter(s -> s.getId().equalsIgnoreCase(id)).findFirst();
    }
    public void remove(Stakeholder item) { list.remove(item); CacheManager.clear(); }
    public void clearAll() { list.clear(); CacheManager.clear(); }
}

class TaskRepository implements Repository<Task> {
    private final List<Task> list = new ArrayList<>();
    public void add(Task item) { list.add(item); CacheManager.clear(); }
    public List<Task> getAll() { return list; }
    public Optional<Task> findById(String id) {
        return list.stream().filter(t -> t.getId().equalsIgnoreCase(id)).findFirst();
    }
    public void remove(Task item) { list.remove(item); CacheManager.clear(); }
    public void clearAll() { list.clear(); CacheManager.clear(); }
}

// 10. DOĞRULAMA
class ValidationHelper {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+90|0)?[0-9]{10}$");
    private static final Pattern IBAN_PATTERN = Pattern.compile("^TR[0-9]{24}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");

    public static void validatePhone(String phone) throws ValidationException {
        if (phone == null || !PHONE_PATTERN.matcher(phone.replaceAll("\\s+", "")).matches()) {
            throw new ValidationException("Geçersiz telefon formatı!");
        }
    }

    public static void validateEmail(String email) throws ValidationException {
        if (email != null && !email.equals("0") && !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new ValidationException("Geçersiz e-posta formatı!");
        }
    }

    public static void validateIban(String iban) throws ValidationException {
        if (iban != null && !iban.equals("0") && !IBAN_PATTERN.matcher(iban.replaceAll("\\s+", "").toUpperCase()).matches()) {
            throw new ValidationException("Geçersiz TR IBAN formatı!");
        }
    }
}

// 11. KALICILIK VE ARŞİVLEME KATMANI
class DataManager {
    private static final String STAKEHOLDER_FILE = "stakeholders.csv";
    private static final String TASK_FILE = "tasks.csv";

    public static synchronized void saveAll(List<Stakeholder> stakeholders, List<Task> tasks) {
        try (PrintWriter sw = new PrintWriter(new FileWriter(STAKEHOLDER_FILE));
             PrintWriter tw = new PrintWriter(new FileWriter(TASK_FILE))) {

            for (Stakeholder s : stakeholders) sw.println(s.toCsvLine());
            for (Task t : tasks) tw.println(t.toCsvLine());

            System.out.println("-> Veriler diske kaydedildi.");
            AsyncNotificationService.logAsync("Veriler dosyalara kaydedildi.");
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
            } catch (Exception ignored) {}
        }

        if (tf.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(tf))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (!line.trim().isEmpty()) tRepo.add(Task.fromCsvLine(line.trim()));
                }
            } catch (Exception ignored) {}
        }
    }

    public static void createVersionedArchive(List<Stakeholder> stakeholders, List<Task> tasks) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String archiveFileName = "archive_backup_" + timestamp + ".csv";

        try (PrintWriter pw = new PrintWriter(new FileWriter(archiveFileName))) {
            pw.println("# STAKEHOLDERS");
            for (Stakeholder s : stakeholders) pw.println(s.toCsvLine());
            pw.println("# TASKS");
            for (Task t : tasks) pw.println(t.toCsvLine());

            System.out.println("-> Zaman damgalı arşiv başarıyla oluşturuldu: " + archiveFileName);
            AsyncNotificationService.logAsync("Sistem arşivi oluşturuldu: " + archiveFileName);
        } catch (IOException e) {
            System.err.println("Arşivleme hatası: " + e.getMessage());
        }
    }
}

// 12. ANA UYGULAMA (CLI)
public class TubitakEMSApp {
    private static final StakeholderRepository stakeholderRepo = new StakeholderRepository();
    private static final TaskRepository taskRepo = new TaskRepository();
    private static final SystemCaretaker caretaker = new SystemCaretaker();
    private static final List<TaskEventListener> listeners = new ArrayList<>();
    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static Role currentRole = Role.ADMIN;

    public static void main(String[] args) {
        listeners.add(new SystemNotificationListener());
        DataManager.loadAll(stakeholderRepo, taskRepo);

        if (stakeholderRepo.getAll().isEmpty() && taskRepo.getAll().isEmpty()) {
            loadMockData();
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\n[KAPANMA]: Veriler yedekleniyor...");
            DataManager.saveAll(stakeholderRepo.getAll(), taskRepo.getAll());
            AsyncNotificationService.shutdown();
        }));

        startApplicationLoop();
    }

    private static void startApplicationLoop() {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            try {
                running = handleMenuChoice(choice);
            } catch (AccessDeniedException | EntityNotFoundException | ValidationException e) {
                System.out.println("[Hata]: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("[Sistem Hatası]: " + e.getMessage());
            }
        }
        System.out.println("Sistem güvenle kapatıldı.");
    }

    private static void printMenu() {
        System.out.println("\n==========================================");
        System.out.println("   TUBITAK EVENT MANAGEMENT SYSTEM (EMS)  ");
        System.out.println("   Aktif Rol: [" + currentRole + "]");
        System.out.println("==========================================");
        System.out.println("1.  Aktif Paydaşları Listele");
        System.out.println("2.  Yeni Paydaş Ekle");
        System.out.println("3.  Paydaş Durumu Güncelle (Snapshot Alınır)");
        System.out.println("4.  Görevleri Listele");
        System.out.println("5.  Yeni Görev Ekle (Builder)");
        System.out.println("6.  Görev Durumu Güncelle (Snapshot Alınır)");
        System.out.println("7.  Ön Bellekli Bütçe Özeti (Cache)");
        System.out.println("8.  Operasyonel Risk ve Darboğaz Analizi");
        System.out.println("9.  Maliyet Hesaplama Stratejileri (Strategy)");
        System.out.println("10. Sistemi Bir Önceki Duruma Geri Al (Undo / Memento)");
        System.out.println("11. Veri Bütünlüğü ve Tutarlılık Denetimi");
        System.out.println("12. Zaman Damgalı Arşiv Dosyası Oluştur");
        System.out.println("13. Rol Değiştir (ADMIN / OPERATOR)");
        System.out.println("14. Manuel Kaydet");
        System.out.println("0.  Çıkış");
        System.out.print("Seçiminiz: ");
    }

    private static boolean handleMenuChoice(String choice) throws Exception {
        if (choice.equals("1")) listActiveStakeholders();
        else if (choice.equals("2")) addStakeholder();
        else if (choice.equals("3")) updateStakeholderStatus();
        else if (choice.equals("4")) listTasks();
        else if (choice.equals("5")) addTaskWithBuilder();
        else if (choice.equals("6")) updateTaskStatus();
        else if (choice.equals("7")) showCachedFinancialSummary();
        else if (choice.equals("8")) runRiskAnalysis();
        else if (choice.equals("9")) calculateWithStrategies();
        else if (choice.equals("10")) rollbackState();
        else if (choice.equals("11")) verifyDataIntegrity();
        else if (choice.equals("12")) DataManager.createVersionedArchive(stakeholderRepo.getAll(), taskRepo.getAll());
        else if (choice.equals("13")) switchUserRole();
        else if (choice.equals("14")) DataManager.saveAll(stakeholderRepo.getAll(), taskRepo.getAll());
        else if (choice.equals("0")) return false;
        else System.out.println("Geçersiz seçim!");
        return true;
    }

    private static void switchUserRole() {
        currentRole = (currentRole == Role.ADMIN) ? Role.OPERATOR : Role.ADMIN;
        System.out.println("Aktif rol: " + currentRole);
        AsyncNotificationService.logAsync("Rol değiştirildi: " + currentRole);
    }

    private static void listActiveStakeholders() {
        System.out.println("\n--- AKTİF PAYDAŞLAR ---");
        List<Stakeholder> list = stakeholderRepo.getActive();
        if (list.isEmpty()) {
            System.out.println("Kayıtlı aktif paydaş yok.");
            return;
        }
        list.forEach(System.out::println);
    }

    private static void addStakeholder() throws ValidationException {
        caretaker.saveSnapshot(stakeholderRepo.getAll(), taskRepo.getAll());

        System.out.println("\n--- YENİ PAYDAŞ EKLE ---");
        System.out.print("Kurum Adı: ");
        String name = scanner.nextLine().trim();

        System.out.print("İletişim Kişisi: ");
        String contactPerson = scanner.nextLine().trim();

        System.out.print("Telefon: ");
        String phone = scanner.nextLine().trim();
        ValidationHelper.validatePhone(phone);

        System.out.print("E-posta (Yoksa 0): ");
        String email = scanner.nextLine().trim();
        ValidationHelper.validateEmail(email);
        if (email.equals("0")) email = null;

        System.out.print("TR IBAN (Yoksa 0): ");
        String iban = scanner.nextLine().trim().toUpperCase().replaceAll("\\s+", "");
        ValidationHelper.validateIban(iban);
        if (iban.equals("0")) iban = null;

        System.out.print("Bütçe (TL): ");
        double budget = Double.parseDouble(scanner.nextLine().trim());

        System.out.println("Tür: " + Arrays.toString(StakeholderType.values()));
        System.out.print("Seçim: ");
        StakeholderType type = StakeholderType.valueOf(scanner.nextLine().trim().toUpperCase());

        Stakeholder s = new Stakeholder(name, contactPerson, phone, email, iban, budget, type);
        stakeholderRepo.add(s);
        AsyncNotificationService.logAsync("Yeni paydaş: " + s.getName() + " [ID: " + s.getId() + "]");
        System.out.println("Paydaş eklendi! ID: " + s.getId());
    }

    private static void updateStakeholderStatus() throws EntityNotFoundException {
        listActiveStakeholders();
        System.out.print("\nPaydaş ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Stakeholder target = stakeholderRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Paydaş bulunamadı: " + id));

        caretaker.saveSnapshot(stakeholderRepo.getAll(), taskRepo.getAll());

        System.out.println("Yeni Durum: " + Arrays.toString(ContactStatus.values()));
        System.out.print("Seçim: ");
        ContactStatus newStatus = ContactStatus.valueOf(scanner.nextLine().trim().toUpperCase());
        target.setStatus(newStatus);
        CacheManager.clear();
        AsyncNotificationService.logAsync("Paydaş durumu: " + target.getName() + " -> " + newStatus);
        System.out.println("Durum güncellendi.");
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

    private static void addTaskWithBuilder() {
        caretaker.saveSnapshot(stakeholderRepo.getAll(), taskRepo.getAll());

        System.out.println("\n--- YENİ GÖREV EKLE (BUILDER) ---");
        System.out.print("Başlık: ");
        String title = scanner.nextLine().trim();

        System.out.println("Öncelik: " + Arrays.toString(TaskPriority.values()));
        System.out.print("Seçim: ");
        TaskPriority priority = TaskPriority.valueOf(scanner.nextLine().trim().toUpperCase());

        System.out.print("Maliyet (TL): ");
        double cost = Double.parseDouble(scanner.nextLine().trim());

        System.out.print("Son Tarih (YYYY-AA-GG, yoksa boş): ");
        String dateInput = scanner.nextLine().trim();
        LocalDate deadline = null;
        if (!dateInput.isEmpty()) {
            try {
                deadline = LocalDate.parse(dateInput, DATE_FORMAT);
            } catch (DateTimeParseException ignored) {}
        }

        System.out.print("Atanacak Paydaş ID (Yoksa boş): ");
        String inputId = scanner.nextLine().trim().toUpperCase();
        String assignedId = null;
        if (!inputId.isEmpty() && stakeholderRepo.findById(inputId).isPresent()) {
            assignedId = inputId;
        }

        Task task = new Task.Builder(title)
                .priority(priority)
                .estimatedCost(cost)
                .deadline(deadline)
                .assignedStakeholderId(assignedId)
                .build();

        taskRepo.add(task);
        listeners.forEach(l -> l.onTaskCreated(task));
        AsyncNotificationService.logAsync("Görev eklendi: " + task.getTitle());
        System.out.println("Görev eklendi! ID: " + task.getId());
    }

    private static void updateTaskStatus() throws EntityNotFoundException {
        System.out.print("\nDurumu güncellenecek Görev ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Task target = taskRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Görev bulunamadı: " + id));

        caretaker.saveSnapshot(stakeholderRepo.getAll(), taskRepo.getAll());

        System.out.println("Yeni Durum: " + Arrays.toString(TaskStatus.values()));
        System.out.print("Seçim: ");
        TaskStatus newStatus = TaskStatus.valueOf(scanner.nextLine().trim().toUpperCase());
        TaskStatus oldStatus = target.getStatus();
        target.setStatus(newStatus);

        CacheManager.clear();
        listeners.forEach(l -> l.onTaskStatusChanged(target, oldStatus, newStatus));
        AsyncNotificationService.logAsync("Görev güncellendi: " + target.getTitle() + " -> " + newStatus);
        System.out.println("Görev durumu güncellendi.");
    }

    private static void rollbackState() throws AccessDeniedException {
        if (currentRole != Role.ADMIN) {
            throw new AccessDeniedException("Yalnızca ADMIN kullanıcılar geri alma işlemi gerçekleştirebilir!");
        }

        Optional<SystemSnapshot> snapshotOpt = caretaker.undo();
        if (snapshotOpt.isEmpty()) {
            System.out.println("Geri alınacak kayıtlı bir sistem anlık görüntüsü bulunamadı.");
            return;
        }

        SystemSnapshot snap = snapshotOpt.get();
        stakeholderRepo.clearAll();
        taskRepo.clearAll();

        for (String line : snap.getStakeholderCsvLines()) {
            stakeholderRepo.add(Stakeholder.fromCsvLine(line));
        }
        for (String line : snap.getTaskCsvLines()) {
            taskRepo.add(Task.fromCsvLine(line));
        }

        System.out.println("-> Sistem başarıyla geri alındı! (Snapshot Zamanı: " + snap.getTimestamp().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + ")");
        AsyncNotificationService.logAsync("Sistem durumu Memento ile geri alındı.");
    }

    private static void verifyDataIntegrity() {
        System.out.println("\n==========================================");
        System.out.println("     VERİ BÜTÜNLÜĞÜ VE TUTARLILIK DENETİMİ");
        System.out.println("==========================================");

        Set<String> stakeholderIds = stakeholderRepo.getAll().stream().map(Stakeholder::getId).collect(Collectors.toSet());
        List<Task> orphanedTasks = taskRepo.getAll().stream()
                .filter(t -> t.getAssignedStakeholderId() != null && !stakeholderIds.contains(t.getAssignedStakeholderId()))
                .collect(Collectors.toList());

        long activeWithNoBudget = stakeholderRepo.getActive().stream().filter(s -> s.getBudget() <= 0).count();

        System.out.println("1. Yetim / Bağlantısız Görev Sayısı (Orphaned): " + orphanedTasks.size());
        orphanedTasks.forEach(t -> System.out.println("   - [HATA] Görev ID: " + t.getId() + " tanımsız Paydaş ID referansına sahip: " + t.getAssignedStakeholderId()));

        System.out.println("2. Bütçesi Tanımsız Aktif Paydaş Sayısı: " + activeWithNoBudget);

        if (orphanedTasks.isEmpty() && activeWithNoBudget == 0) {
            System.out.println("\nSonuç: Bütünlük denetimi başarılı. Herhangi bir referans uyumsuzluğu tespit edilmedi.");
        } else {
            System.out.println("\nSonuç: Sistemde veri tutarsızlıkları mevcut. İlgili kayıtları kontrol ediniz.");
        }
        System.out.println("==========================================");
    }

    private static void showCachedFinancialSummary() {
        System.out.println("\n==========================================");
        System.out.println("   ÖN BELLEKLİ FİNANS VE BÜTÇE RAPORU     ");
        System.out.println("==========================================");

        Double cachedTotal = (Double) CacheManager.get("TOTAL_BUDGET");
        if (cachedTotal == null) {
            System.out.println("[Cache Miss]: Veri hesaplanıyor...");
            cachedTotal = stakeholderRepo.getActive().stream()
                    .mapToDouble(Stakeholder::getBudget)
                    .sum();
            CacheManager.put("TOTAL_BUDGET", cachedTotal);
        } else {
            System.out.println("[Cache Hit]: Veri RAM üzerinden hızlıca getirildi.");
        }

        System.out.printf("Toplam Aktif Bütçe : %.2f TL\n", cachedTotal);
        System.out.println("==========================================");
    }

    private static void runRiskAnalysis() {
        System.out.println("\n==========================================");
        System.out.println("     OPERASYONEL RİSK VE DARBOĞAZ ANALİZİ ");
        System.out.println("==========================================");

        List<Task> imminentRisks = taskRepo.getAll().stream()
                .filter(Task::isImminentRisk)
                .collect(Collectors.toList());

        System.out.println("1. 48 Saat İçinde Teslim Edilmesi Gereken Kritik Görevler: " + imminentRisks.size());
        imminentRisks.forEach(t -> System.out.println("   - [ACİL] " + t.getTitle() + " (Son Tarih: " + t.getDeadline() + ")"));

        System.out.println("\n2. Bütçe Sınırına Yaklaşan / Aşan Paydaşlar (%80 Üzeri):");
        for (Stakeholder s : stakeholderRepo.getActive()) {
            double totalCost = taskRepo.getAll().stream()
                    .filter(t -> s.getId().equals(t.getAssignedStakeholderId()))
                    .mapToDouble(Task::getEstimatedCost)
                    .sum();

            if (s.getBudget() > 0 && (totalCost / s.getBudget()) >= 0.8) {
                System.out.printf("   - [BÜTÇE UYARISI] %s: Bütçe: %.2f TL | Harcanan: %.2f TL (%%% .1f)\n",
                        s.getName(), s.getBudget(), totalCost, (totalCost / s.getBudget()) * 100);
            }
        }
        System.out.println("==========================================");
    }

    private static void calculateWithStrategies() {
        System.out.println("\n==========================================");
        System.out.println("   STRATEGY PATTERN: MALİYET SİMÜLASYONU  ");
        System.out.println("==========================================");

        double totalBaseCost = taskRepo.getAll().stream().mapToDouble(Task::getEstimatedCost).sum();
        System.out.printf("Toplam Ham Görev Maliyeti: %.2f TL\n\n", totalBaseCost);

        List<CostStrategy> strategies = Arrays.asList(
                new StandardCostStrategy(),
                new InstitutionalPartnerStrategy(),
                new UrgentProcurementStrategy()
        );

        for (CostStrategy strat : strategies) {
            double simulated = strat.applyDiscount(totalBaseCost);
            System.out.printf("Strateji: %-32s -> Tutar: %10.2f TL\n", strat.getStrategyName(), simulated);
        }
        System.out.println("==========================================");
    }

    private static void loadMockData() {
        Stakeholder s1 = new Stakeholder("Grand Otel", "Ahmet Bey", "05551112233", "bilgi@grandotel.com", "TR120006200000012345678901", 45000.0, StakeholderType.HOTEL);
        Stakeholder s2 = new Stakeholder("Lojistik A.Ş.", "Can Bey", "05333334455", "operasyon@lojistik.com", "TR560006200000011223344556", 18500.0, StakeholderType.LOGISTICS);
        stakeholderRepo.add(s1);
        stakeholderRepo.add(s2);

        Task t1 = new Task.Builder("Konuşmacı Otel Rezervasyonu")
                .priority(TaskPriority.CRITICAL)
                .deadline(LocalDate.now().plusDays(1))
                .estimatedCost(38000.0)
                .assignedStakeholderId(s1.getId())
                .build();

        Task t2 = new Task.Builder("VIP Ulaşım Protokolü")
                .priority(TaskPriority.HIGH)
                .deadline(LocalDate.now().plusDays(2))
                .estimatedCost(12000.0)
                .assignedStakeholderId(s2.getId())
                .build();

        taskRepo.add(t1);
        taskRepo.add(t2);
    }
}