import java.io.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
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

// 3. OBSERVER DESENİ
interface TaskEventListener {
    void onTaskCreated(Task task);
    void onTaskStatusChanged(Task task, TaskStatus oldStatus, TaskStatus newStatus);
}

class SystemNotificationListener implements TaskEventListener {
    @Override
    public void onTaskCreated(Task task) {
        if (task.getPriority() == TaskPriority.CRITICAL) {
            System.out.println("\n[EVENT ALERT]: Yüksek öncelikli kritik görev oluşturuldu: " + task.getTitle());
        }
    }

    @Override
    public void onTaskStatusChanged(Task task, TaskStatus oldStatus, TaskStatus newStatus) {
        if (newStatus == TaskStatus.DONE) {
            System.out.println("\n[EVENT SUCCESS]: Görev başarıyla tamamlandı: " + task.getTitle());
        }
    }
}

// 4. ASENKRON LOGLAMA
class AsyncNotificationService {
    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static final String LOG_FILE = "activity_logs.txt";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void logAsync(String action) {
        CompletableFuture.runAsync(() -> {
            String logEntry = String.format("[%s] [Thread: %s] %s",
                    LocalDateTime.now().format(FORMATTER), Thread.currentThread().getName(), action);
            try (PrintWriter pw = new PrintWriter(new FileWriter(LOG_FILE, true))) {
                pw.println(logEntry);
            } catch (IOException e) {
                System.err.println("Asenkron log yazılamadı: " + e.getMessage());
            }
        }, executor);
    }

    public static void shutdown() {
        executor.shutdown();
    }
}

// 5. DTO (DATA TRANSFER OBJECTS)
class StakeholderDTO {
    private final String id;
    private final String name;
    private final String email;
    private final String type;
    private final double budget;

    public StakeholderDTO(Stakeholder s) {
        this.id = s.getId();
        this.name = s.getName();
        this.email = s.getEmail();
        this.type = s.getType().name();
        this.budget = s.getBudget();
    }

    @Override
    public String toString() {
        return String.format("[DTO] ID: %s | İsim: %-18s | E-posta: %-22s | Tip: %-10s | Bütçe: %.2f TL",
                id, name, email, type, budget);
    }
}

// 6. MODELLER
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
    }

    public Stakeholder(String id, String name, String contactPerson, String phone, String email, String iban, double budget, StakeholderType type, ContactStatus status) {
        this.id = id;
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.email = email;
        this.iban = iban;
        this.budget = budget;
        this.type = type;
        this.status = status;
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
    public void setStatus(ContactStatus status) { this.status = status; }

    public String toCsvLine() {
        return String.join(";", id, name, contactPerson, phone, email != null ? email : "NONE",
                iban != null ? iban : "NONE", String.valueOf(budget), type.name(), status.name());
    }

    public static Stakeholder fromCsvLine(String line) {
        String[] parts = line.split(";");
        return new Stakeholder(parts[0], parts[1], parts[2], parts[3],
                parts[4].equals("NONE") ? null : parts[4],
                parts[5].equals("NONE") ? null : parts[5],
                Double.parseDouble(parts[6]), StakeholderType.valueOf(parts[7]), ContactStatus.valueOf(parts[8]));
    }

    @Override
    public String toString() {
        return String.format("[%s] %-16s | Yetkili: %-10s | Tel: %-11s | Mail: %-18s | IBAN: %-26s | Bütçe: %-8.2f TL | Tip: %-9s | Durum: %s",
                id, name, contactPerson, phone, (email != null ? email : "Yok"), (iban != null ? iban : "Yok"), budget, type, status);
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

    public Task(String title, TaskPriority priority, LocalDate deadline, double estimatedCost, String assignedStakeholderId) {
        this.id = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.title = title;
        this.priority = priority;
        this.status = TaskStatus.TODO;
        this.deadline = deadline;
        this.estimatedCost = estimatedCost;
        this.assignedStakeholderId = assignedStakeholderId;
    }

    public Task(String id, String title, TaskPriority priority, TaskStatus status, LocalDate deadline, double estimatedCost, String assignedStakeholderId) {
        this.id = id;
        this.title = title;
        this.priority = priority;
        this.status = status;
        this.deadline = deadline;
        this.estimatedCost = estimatedCost;
        this.assignedStakeholderId = assignedStakeholderId;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public TaskPriority getPriority() { return priority; }
    public TaskStatus getStatus() { return status; }
    public LocalDate getDeadline() { return deadline; }
    public double getEstimatedCost() { return estimatedCost; }
    public String getAssignedStakeholderId() { return assignedStakeholderId; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public void setAssignedStakeholderId(String assignedStakeholderId) { this.assignedStakeholderId = assignedStakeholderId; }

    public boolean isOverdue() {
        return status != TaskStatus.DONE && deadline != null && deadline.isBefore(LocalDate.now());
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
        return new Task(parts[0], parts[1], TaskPriority.valueOf(parts[2]), TaskStatus.valueOf(parts[3]),
                parsedDate, cost, stakeholder);
    }

    @Override
    public String toString() {
        String overdueTag = isOverdue() ? " [!! GECİKTİ !!]" : "";
        String dateStr = deadline != null ? deadline.format(FORMATTER) : "Belirtilmedi";
        return String.format("[%s] %-22s | Öncelik: %-8s | Durum: %-11s | Maliyet: %-8.2f TL | Son Tarih: %-10s | Paydaş ID: %-6s%s",
                id, title, priority, status, estimatedCost, dateStr, (assignedStakeholderId != null ? assignedStakeholderId : "Yok"), overdueTag);
    }
}

// 7. REPOSITORIES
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

// 8. DOĞRULAMA
class ValidationHelper {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+90|0)?[0-9]{10}$");
    private static final Pattern IBAN_PATTERN = Pattern.compile("^TR[0-9]{24}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");

    public static void validatePhone(String phone) throws ValidationException {
        if (phone == null || !PHONE_PATTERN.matcher(phone.replaceAll("\\s+", "")).matches()) {
            throw new ValidationException("Geçersiz telefon numarası formatı!");
        }
    }

    public static void validateEmail(String email) throws ValidationException {
        if (email != null && !email.equals("0") && !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new ValidationException("Geçersiz e-posta adresi formatı!");
        }
    }

    public static void validateIban(String iban) throws ValidationException {
        if (iban != null && !iban.equals("0") && !IBAN_PATTERN.matcher(iban.replaceAll("\\s+", "").toUpperCase()).matches()) {
            throw new ValidationException("Geçersiz TR IBAN formatı!");
        }
    }
}

// 9. VERİ KALICILIK KATMANI
class DataManager {
    private static final String STAKEHOLDER_FILE = "stakeholders.csv";
    private static final String TASK_FILE = "tasks.csv";

    public static synchronized void saveAll(List<Stakeholder> stakeholders, List<Task> tasks) {
        try (PrintWriter sw = new PrintWriter(new FileWriter(STAKEHOLDER_FILE));
             PrintWriter tw = new PrintWriter(new FileWriter(TASK_FILE))) {

            for (Stakeholder s : stakeholders) sw.println(s.toCsvLine());
            for (Task t : tasks) tw.println(t.toCsvLine());

            System.out.println("-> Veriler diske kaydedildi.");
            AsyncNotificationService.logAsync("Tüm veriler CSV dosyalarına kaydedildi.");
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
}

// 10. ANA UYGULAMA (CLI)
public class TubitakEMSApp {
    private static final StakeholderRepository stakeholderRepo = new StakeholderRepository();
    private static final TaskRepository taskRepo = new TaskRepository();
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
            System.out.println("\n[SİSTEM KAPANMA]: Veriler yedekleniyor...");
            DataManager.saveAll(stakeholderRepo.getAll(), taskRepo.getAll());
            AsyncNotificationService.shutdown();
        }));

        while (true) {
            System.out.println("\n==========================================");
            System.out.println("   TUBITAK EVENT MANAGEMENT SYSTEM (EMS)  ");
            System.out.println("   Aktif Rol: [" + currentRole + "]");
            System.out.println("==========================================");
            System.out.println("1.  Paydaşları Listele");
            System.out.println("2.  Yeni Paydaş Ekle (E-posta ve IBAN Doğrulamalı)");
            System.out.println("3.  Paydaş Durumu Güncelle");
            System.out.println("4.  Paydaş Sil (Sadece ADMIN)");
            System.out.println("5.  Görevleri Listele");
            System.out.println("6.  Yeni Görev Ekle");
            System.out.println("7.  Görev Durumu Güncelle");
            System.out.println("8.  Toplu Görev Durumu Güncelle (Batch Update)");
            System.out.println("9.  Paydaş DTO Özet Görünümü");
            System.out.println("10. Rol Değiştir (ADMIN / OPERATOR)");
            System.out.println("11. Verileri Kaydet");
            System.out.println("0.  Çıkış");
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
                    case "8": batchUpdateTaskStatus(); break;
                    case "9": showStakeholderDTOs(); break;
                    case "10": switchUserRole(); break;
                    case "11": DataManager.saveAll(stakeholderRepo.getAll(), taskRepo.getAll()); break;
                    case "0":
                        System.out.println("Çıkılıyor...");
                        return;
                    default:
                        System.out.println("Geçersiz seçim!");
                }
            } catch (AccessDeniedException | EntityNotFoundException | ValidationException e) {
                System.out.println("[Hata]: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("[Sistem Hatası]: " + e.getMessage());
            }
        }
    }

    private static void switchUserRole() {
        currentRole = (currentRole == Role.ADMIN) ? Role.OPERATOR : Role.ADMIN;
        System.out.println("Aktif rol değiştirildi: " + currentRole);
        AsyncNotificationService.logAsync("Kullanıcı rolü değiştirildi: " + currentRole);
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
        AsyncNotificationService.logAsync("Yeni paydaş eklendi: " + s.getName() + " [ID: " + s.getId() + "]");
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
        AsyncNotificationService.logAsync("Paydaş durumu güncellendi: " + target.getName() + " -> " + newStatus);
        System.out.println("Durum güncellendi.");
    }

    private static void deleteStakeholder() throws AccessDeniedException, EntityNotFoundException {
        if (currentRole != Role.ADMIN) {
            throw new AccessDeniedException("Bu işlem yalnızca ADMIN yetkisiyle yapılabilir!");
        }

        listStakeholders();
        System.out.print("\nSilinecek Paydaş ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Stakeholder target = stakeholderRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Paydaş bulunamadı: " + id));

        stakeholderRepo.remove(target);
        taskRepo.getAll().stream()
                .filter(t -> id.equals(t.getAssignedStakeholderId()))
                .forEach(t -> t.setAssignedStakeholderId(null));

        AsyncNotificationService.logAsync("ADMIN paydaş sildi [ID: " + id + "]");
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

        Task task = new Task(title, priority, deadline, cost, assignedId);
        taskRepo.add(task);

        listeners.forEach(l -> l.onTaskCreated(task));
        AsyncNotificationService.logAsync("Görev eklendi: " + task.getTitle());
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
        TaskStatus oldStatus = target.getStatus();
        target.setStatus(newStatus);

        listeners.forEach(l -> l.onTaskStatusChanged(target, oldStatus, newStatus));
        AsyncNotificationService.logAsync("Görev güncellendi: " + target.getTitle() + " -> " + newStatus);
        System.out.println("Görev durumu güncellendi.");
    }

    private static void batchUpdateTaskStatus() {
        System.out.println("\n--- TOPLU GÖREV DURUMU GÜNCELLEME ---");
        System.out.print("Tüm görevleri hangi duruma getirmek istiyorsunuz? (TODO, IN_PROGRESS, DONE): ");
        try {
            TaskStatus targetStatus = TaskStatus.valueOf(scanner.nextLine().trim().toUpperCase());
            System.out.print("Hangi paydaşın görevleri etkilensin? (Tüm görevler için ALL): ");
            String filterId = scanner.nextLine().trim().toUpperCase();

            List<Task> affected = taskRepo.getAll().stream()
                    .filter(t -> filterId.equals("ALL") || filterId.equalsIgnoreCase(t.getAssignedStakeholderId()))
                    .collect(Collectors.toList());

            affected.forEach(t -> t.setStatus(targetStatus));
            System.out.println(affected.size() + " adet görevin durumu başarıyla '" + targetStatus + "' olarak güncellendi.");
            AsyncNotificationService.logAsync("Toplu görev güncellemesi yapıldı. Etkilenen kayıt: " + affected.size());
        } catch (IllegalArgumentException e) {
            System.out.println("Geçersiz görev durumu!");
        }
    }

    private static void showStakeholderDTOs() {
        System.out.println("\n==========================================");
        System.out.println("      PAYDAŞ DTO (DATA TRANSFER) LİSTESİ  ");
        System.out.println("==========================================");
        List<StakeholderDTO> dtos = stakeholderRepo.getAll().stream()
                .map(StakeholderDTO::new)
                .collect(Collectors.toList());

        if (dtos.isEmpty()) {
            System.out.println("Kayıtlı veri bulunamadı.");
        } else {
            dtos.forEach(System.out::println);
        }
        System.out.println("==========================================");
    }

    private static void loadMockData() {
        Stakeholder s1 = new Stakeholder("Grand Otel", "Ahmet Bey", "05551112233", "bilgi@grandotel.com", "TR120006200000012345678901", 45000.0, StakeholderType.HOTEL);
        Stakeholder s2 = new Stakeholder("Lojistik A.Ş.", "Can Bey", "05333334455", "operasyon@lojistik.com", "TR560006200000011223344556", 18500.0, StakeholderType.LOGISTICS);
        stakeholderRepo.add(s1);
        stakeholderRepo.add(s2);
        taskRepo.add(new Task("Konuşmacı Otel Rezervasyonu", TaskPriority.CRITICAL, LocalDate.now().minusDays(1), 32000.0, s1.getId()));
        taskRepo.add(new Task("VIP Ulaşım Protokolü", TaskPriority.HIGH, LocalDate.now().plusDays(2), 21000.0, s2.getId()));
    }
}