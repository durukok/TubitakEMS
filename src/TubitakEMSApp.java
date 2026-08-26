import java.io.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// ==========================================
// 1. ENUM TANIMLARI (SABİT VERİ TİPLERİ)
// ==========================================

/**
 * Etkinlik paydaşlarının kategorilerini belirten enum sabiti.
 */
enum StakeholderType {
    HOTEL, SPEAKER, JURY, LOGISTICS, VENUE
}

/**
 * Paydaş iletişim sürecinin güncel aşaması.
 */
enum ContactStatus {
    PENDING, CALLED, CONFIRMED, REJECTED
}

/**
 * Görevlerin önem ve aciliyet derecesi.
 */
enum TaskPriority {
    LOW, MEDIUM, HIGH, CRITICAL
}

/**
 * Görevin yaşam döngüsü durumları.
 */
enum TaskStatus {
    TODO, IN_PROGRESS, DONE
}

// ==========================================
// 2. MODEL KATMANI (DATA ENTITIES)
// ==========================================

/**
 * Organizasyonda yer alan harici kişi ve kurumları temsil eden model.
 */
class Stakeholder {
    private String id;
    private String name;
    private String contactPerson;
    private String phone;
    private StakeholderType type;
    private ContactStatus status;

    public Stakeholder(String name, String contactPerson, String phone, StakeholderType type) {
        // Benzersiz 6 haneli rastgele kimlik üretimi
        this.id = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.type = type;
        this.status = ContactStatus.PENDING;
    }

    public Stakeholder(String id, String name, String contactPerson, String phone, StakeholderType type, ContactStatus status) {
        this.id = id;
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.type = type;
        this.status = status;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getContactPerson() { return contactPerson; }
    public String getPhone() { return phone; }
    public StakeholderType getType() { return type; }
    public ContactStatus getStatus() { return status; }
    public void setStatus(ContactStatus status) { this.status = status; }

    @Override
    public String toString() {
        return String.format("[%s] %-20s | Yetkili: %-15s | Tel: %-12s | Tip: %-10s | Durum: %s",
                id, name, contactPerson, phone, type, status);
    }
}

/**
 * Etkinlik kapsamında tamamlanması gereken iş birimlerini temsil eden model.
 */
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

    public String getId() { return id; }
    public String getTitle() { return title; }
    public TaskPriority getPriority() { return priority; }
    public TaskStatus getStatus() { return status; }
    public String getAssignedStakeholderId() { return assignedStakeholderId; }
    public void setStatus(TaskStatus status) { this.status = status; }

    @Override
    public String toString() {
        return String.format("[%s] %-25s | Öncelik: %-8s | Durum: %-12s | Paydaş ID: %s",
                id, title, priority, status, assignedStakeholderId != null ? assignedStakeholderId : "Atanmadı");
    }
}

// ==========================================
// 3. YARDIMCI VE DOĞRULAMA KATMANI
// ==========================================

/**
 * Kullanıcı girişlerini doğrulamak için kullanılan yardımcı sınıf.
 */
class ValidationHelper {
    // Türkiye telefon numarası formatı kontrolü (+905xx veya 05xx veya 5xx)
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+90|0)?[0-9]{10}$");

    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.replaceAll("\\s+", "")).matches();
    }
}

// ==========================================
// 4. KONSOL UYGULAMA KATMANI (CLI)
// ==========================================

public class TubitakEMSApp {
    private static final List<Stakeholder> stakeholders = new ArrayList<>();
    private static final List<Task> tasks = new ArrayList<>();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        loadMockData();

        while (true) {
            System.out.println("\n=== TUBITAK EVENT MANAGEMENT SYSTEM (EMS) ===");
            System.out.println("1. Paydaşları Listele");
            System.out.println("2. Yeni Paydaş Ekle");
            System.out.println("3. Paydaş Durumu Güncelle");
            System.out.println("4. Görevleri Listele");
            System.out.println("5. Yeni Görev Ekle");
            System.out.println("6. Görev Durumu Güncelle");
            System.out.println("7. Önceliğe Göre Görev Filtrele");
            System.out.println("0. Çıkış");
            System.out.print("Seçiminiz: ");

            String input = scanner.nextLine().trim();

            switch (input) {
                case "1":
                    listStakeholders();
                    break;
                case "2":
                    addStakeholder();
                    break;
                case "3":
                    updateStakeholderStatus();
                    break;
                case "4":
                    listTasks();
                    break;
                case "5":
                    addTask();
                    break;
                case "6":
                    updateTaskStatus();
                    break;
                case "7":
                    filterTasksByPriority();
                    break;
                case "0":
                    System.out.println("Sistemden çıkılıyor...");
                    return;
                default:
                    System.out.println("Geçersiz seçim! Lütfen menüdeki rakamlardan birini girin.");
            }
        }
    }

    // --- PAYDAŞ İŞLEMLERİ ---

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
            System.out.println("Hata: Geçersiz telefon formatı! Lütfen tekrar giriniz.");
        }

        System.out.println("Tür Seçin: " + Arrays.toString(StakeholderType.values()));
        System.out.print("Tür: ");
        StakeholderType type;
        try {
            type = StakeholderType.valueOf(scanner.nextLine().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            System.out.println("Geçersiz tür seçildi, varsayılan olarak VENUE atandı.");
            type = StakeholderType.VENUE;
        }

        Stakeholder s = new Stakeholder(name, contactPerson, phone, type);
        stakeholders.add(s);
        System.out.println("Paydaş başarıyla eklendi! ID: " + s.getId());
    }

    private static void updateStakeholderStatus() {
        listStakeholders();
        System.out.print("\nDurumu güncellenecek Paydaş ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Optional<Stakeholder> target = stakeholders.stream()
                .filter(s -> s.getId().equals(id))
                .findFirst();

        if (target.isEmpty()) {
            System.out.println("Hata: Belirtilen ID'ye sahip paydaş bulunamadı.");
            return;
        }

        System.out.println("Yeni Durum: " + Arrays.toString(ContactStatus.values()));
        System.out.print("Seçim: ");
        try {
            ContactStatus status = ContactStatus.valueOf(scanner.nextLine().trim().toUpperCase());
            target.get().setStatus(status);
            System.out.println("Paydaş durumu başarıyla güncellendi.");
        } catch (IllegalArgumentException e) {
            System.out.println("Hata: Geçersiz durum seçimi!");
        }
    }

    // --- GÖREV İŞLEMLERİ ---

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

        System.out.println("Öncelik Seçin: " + Arrays.toString(TaskPriority.values()));
        System.out.print("Öncelik: ");
        TaskPriority priority;
        try {
            priority = TaskPriority.valueOf(scanner.nextLine().trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            System.out.println("Geçersiz öncelik, varsayılan olarak MEDIUM atandı.");
            priority = TaskPriority.MEDIUM;
        }

        System.out.print("Atanacak Paydaş ID (Yoksa boş bırakın): ");
        String inputId = scanner.nextLine().trim().toUpperCase();

        String assignedId = null;
        if (!inputId.isEmpty()) {
            boolean exists = stakeholders.stream().anyMatch(s -> s.getId().equals(inputId));
            if (exists) {
                assignedId = inputId;
            } else {
                System.out.println("Uyarı: Belirtilen Paydaş ID bulunamadığı için görev paydaşsız oluşturuldu.");
            }
        }

        Task task = new Task(title, priority, assignedId);
        tasks.add(task); // DÜZELTİLDİ: Görev listeye eklendi
        System.out.println("Görev başarıyla eklendi! ID: " + task.getId());
    }

    private static void updateTaskStatus() {
        listTasks();
        System.out.print("\nDurumu güncellenecek Görev ID: ");
        String id = scanner.nextLine().trim().toUpperCase();

        Optional<Task> target = tasks.stream()
                .filter(t -> t.getId().equals(id))
                .findFirst();

        if (target.isEmpty()) {
            System.out.println("Hata: Belirtilen ID'ye sahip görev bulunamadı.");
            return;
        }

        System.out.println("Yeni Durum: " + Arrays.toString(TaskStatus.values()));
        System.out.print("Seçim: ");
        try {
            TaskStatus status = TaskStatus.valueOf(scanner.nextLine().trim().toUpperCase());
            target.get().setStatus(status);
            System.out.println("Görev durumu başarıyla güncellendi.");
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
            System.out.println("Hata: Geçersiz öncelik türü!");
        }
    }

    // --- TEST VERİLERİ ---

    private static void loadMockData() {
        Stakeholder hotel = new Stakeholder("Grand Otel", "Ahmet Bey", "05551112233", StakeholderType.HOTEL);
        Stakeholder venue = new Stakeholder("Ana Konferans Salonu", "Mehmet Bey", "05442223344", StakeholderType.VENUE);

        stakeholders.add(hotel);
        stakeholders.add(venue);

        tasks.add(new Task("Konuşmacı Otel Rezervasyonu", TaskPriority.CRITICAL, hotel.getId()));
        tasks.add(new Task("Ses Sistemi Kontrolü", TaskPriority.HIGH, venue.getId()));
    }
}