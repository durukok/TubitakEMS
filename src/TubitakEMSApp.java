import java.io.*;
import java.util.*;

// 1. ENUM TANIMLARI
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
    private StakeholderType type;
    private ContactStatus status;

    public Stakeholder(String name, String contactPerson, String phone, StakeholderType type) {
        this.id = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.type = type;
        this.status = ContactStatus.PENDING;
    }

    // Dosyadan geri okurken kullanılan constructor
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

    public String toCsvRow() {
        return String.join(";", id, name, contactPerson, phone, type.name(), status.name());
    }

    @Override
    public String toString() {
        return String.format("[%s] %-20s | Tür: %-9s | İlgili: %-15s | Tel: %-13s | Durum: %s",
                id, name, type, contactPerson, phone, status);
    }
}

// 3. GÖREV MODELİ
class OperationTask {
    private String taskId;
    private String title;
    private String assignedTo;
    private TaskPriority priority;
    private TaskStatus status;

    public OperationTask(String title, String assignedTo, TaskPriority priority) {
        this.taskId = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.title = title;
        this.assignedTo = assignedTo;
        this.priority = priority;
        this.status = TaskStatus.TODO;
    }

    // Dosyadan okuma constructor'ı
    public OperationTask(String taskId, String title, String assignedTo, TaskPriority priority, TaskStatus status) {
        this.taskId = taskId;
        this.title = title;
        this.assignedTo = assignedTo;
        this.priority = priority;
        this.status = status;
    }

    public String getTaskId() { return taskId; }
    public String getTitle() { return title; }
    public String getAssignedTo() { return assignedTo; }
    public TaskPriority getPriority() { return priority; }
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }

    public String toCsvRow() {
        return String.join(";", taskId, title, assignedTo, priority.name(), status.name());
    }

    @Override
    public String toString() {
        return String.format("[%s] %-35s | Sorumlu: %-12s | Öncelik: %-8s | Durum: %s",
                taskId, title, assignedTo, priority, status);
    }
}

// 4. BÜTÇE HESAPLAMA MOTORU
class BudgetEngine {
    private static final double DAILY_MEAL_RATE = 400.0;
    private static final double FIXED_LOGISTICS = 25000.0;

    public static void printBudgetReport(int attendees, int days, double hotelPerNight) {
        double totalHotel = attendees * days * hotelPerNight;
        double totalCatering = attendees * days * DAILY_MEAL_RATE;
        double grandTotal = totalHotel + totalCatering + FIXED_LOGISTICS;

        System.out.println("\n----------------- MALİYET & BÜTÇE PROJEKSİYONU -----------------");
        System.out.printf("• Konaklama (%d Kişi x %d Gün x %,.2f TL): %,.2f TL\n", attendees, days, hotelPerNight, totalHotel);
        System.out.printf("• İaşe/İkram (%d Kişi x %d Gün x %,.2f TL): %,.2f TL\n", attendees, days, DAILY_MEAL_RATE, totalCatering);
        System.out.printf("• Sabit Lojistik / Baskı Gideri: %,.2f TL\n", FIXED_LOGISTICS);
        System.out.println("----------------------------------------------------------------");
        System.out.printf("TAHMİNİ TOPLAM BÜTÇE: %,.2f TL\n", grandTotal);
        System.out.println("----------------------------------------------------------------\n");
    }
}

// 5. DOSYA YÖNETİCİSİ (FILE STORAGE SERVICE)
class DataStorageManager {
    private static final String STAKEHOLDERS_FILE = "paydaslar.csv";
    private static final String TASKS_FILE = "gorevler.csv";

    public static void saveData(List<Stakeholder> stakeholders, List<OperationTask> tasks) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(STAKEHOLDERS_FILE))) {
            for (Stakeholder s : stakeholders) {
                pw.println(s.toCsvRow());
            }
        } catch (IOException e) {
            System.out.println("Paydaşlar kaydedilirken hata: " + e.getMessage());
        }

        try (PrintWriter pw = new PrintWriter(new FileWriter(TASKS_FILE))) {
            for (OperationTask t : tasks) {
                pw.println(t.toCsvRow());
            }
        } catch (IOException e) {
            System.out.println("Görevler kaydedilirken hata: " + e.getMessage());
        }
    }

    public static void loadData(List<Stakeholder> stakeholders, List<OperationTask> tasks) {
        File sFile = new File(STAKEHOLDERS_FILE);
        if (sFile.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(sFile))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] p = line.split(";");
                    if (p.length == 6) {
                        stakeholders.add(new Stakeholder(p[0], p[1], p[2], p[3],
                                StakeholderType.valueOf(p[4]), ContactStatus.valueOf(p[5])));
                    }
                }
            } catch (Exception ignored) {}
        }

        File tFile = new File(TASKS_FILE);
        if (tFile.exists()) {
            try (BufferedReader br = new BufferedReader(new FileReader(tFile))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] p = line.split(";");
                    if (p.length == 5) {
                        tasks.add(new OperationTask(p[0], p[1], p[2],
                                TaskPriority.valueOf(p[3]), TaskStatus.valueOf(p[4])));
                    }
                }
            } catch (Exception ignored) {}
        }
    }
}

// 6. ANA PROGRAM
public class TubitakEMSApp {
    private static final List<Stakeholder> stakeholders = new ArrayList<>();
    private static final List<OperationTask> tasks = new ArrayList<>();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        DataStorageManager.loadData(stakeholders, tasks);

        // İlk çalıştırmada dosya yoksa örnek veri ekle
        if (stakeholders.isEmpty() && tasks.isEmpty()) {
            seedInitialData();
            DataStorageManager.saveData(stakeholders, tasks);
        }

        while (true) {
            System.out.println("\n========================================================");
            System.out.println("     TÜBİTAK BİTO - ETKİNLİK YÖNETİM PORTALI (EMS)      ");
            System.out.println("========================================================");
            System.out.println("1. Paydaş / İletişim Rehberini Listele");
            System.out.println("2. Yeni Paydaş (Otel, Jüri, Konuşmacı) Ekle");
            System.out.println("3. Paydaş Durumu Güncelle (Arandı / Onaylandı)");
            System.out.println("4. Operasyon Görev Listesini (Kanban) Görüntüle");
            System.out.println("5. Yeni Görev Ata");
            System.out.println("6. Görev Durumu Güncelle (In Progress / Done)");
            System.out.println("7. Etkinlik Bütçesi Hesapla");
            System.out.println("8. Verileri Diske Kaydet");
            System.out.println("0. Kaydet ve Çıkış");
            System.out.print("İşlem Seçiniz: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> listStakeholders();
                case "2" -> addStakeholderMenu();
                case "3" -> updateStakeholderStatus();
                case "4" -> listTasks();
                case "5" -> addTaskMenu();
                case "6" -> updateTaskStatus();
                case "7" -> calculateBudgetMenu();
                case "8" -> {
                    DataStorageManager.saveData(stakeholders, tasks);
                    System.out.println("Veriler başarıyla dosyalara (paydaslar.csv, gorevler.csv) kaydedildi.");
                }
                case "0" -> {
                    DataStorageManager.saveData(stakeholders, tasks);
                    System.out.println("Veriler kaydedildi. Sistem kapatılıyor...");
                    return;
                }
                default -> System.out.println("Geçersiz seçim!");
            }
        }
    }

    private static void listStakeholders() {
        System.out.println("\n--- TÜBİTAK BİTO PAYDAŞ REHBERİ ---");
        if (stakeholders.isEmpty()) {
            System.out.println("Kayıt bulunamadı.");
            return;
        }
        stakeholders.forEach(System.out::println);
    }

    private static void addStakeholderMenu() {
        System.out.print("Kurum / Kişi Adı: ");
        String name = scanner.nextLine();
        System.out.print("İrtibat Kişisi: ");
        String person = scanner.nextLine();
        System.out.print("Telefon: ");
        String phone = scanner.nextLine();

        System.out.println("Tür Seçin (1-HOTEL, 2-SPEAKER, 3-JURY, 4-LOGISTICS, 5-VENUE): ");
        int typeChoice = Integer.parseInt(scanner.nextLine());
        StakeholderType type = StakeholderType.values()[Math.max(0, Math.min(typeChoice - 1, 4))];

        stakeholders.add(new Stakeholder(name, person, phone, type));
        DataStorageManager.saveData(stakeholders, tasks);
        System.out.println("Paydaş başarıyla eklendi ve kaydedildi.");
    }

    private static void updateStakeholderStatus() {
        listStakeholders();
        System.out.print("Güncellenecek ID'yi girin: ");
        String id = scanner.nextLine().trim();

        for (Stakeholder s : stakeholders) {
            if (s.getId().equalsIgnoreCase(id)) {
                System.out.println("Yeni Durum (1-PENDING, 2-CALLED, 3-CONFIRMED, 4-REJECTED): ");
                int stChoice = Integer.parseInt(scanner.nextLine());
                s.setStatus(ContactStatus.values()[Math.max(0, Math.min(stChoice - 1, 3))]);
                DataStorageManager.saveData(stakeholders, tasks);
                System.out.println("Durum güncellendi.");
                return;
            }
        }
        System.out.println("ID bulunamadı.");
    }

    private static void listTasks() {
        System.out.println("\n--- OPERASYON GÖREV TAKİBİ (KANBAN) ---");
        if (tasks.isEmpty()) {
            System.out.println("Görev bulunamadı.");
            return;
        }
        tasks.forEach(System.out::println);
    }

    private static void addTaskMenu() {
        System.out.print("Görev Başlığı: ");
        String title = scanner.nextLine();
        System.out.print("Atanan Kişi / Birim: ");
        String assignedTo = scanner.nextLine();

        System.out.println("Öncelik (1-LOW, 2-MEDIUM, 3-HIGH, 4-CRITICAL): ");
        int pChoice = Integer.parseInt(scanner.nextLine());
        TaskPriority priority = TaskPriority.values()[Math.max(0, Math.min(pChoice - 1, 3))];

        tasks.add(new OperationTask(title, assignedTo, priority));
        DataStorageManager.saveData(stakeholders, tasks);
        System.out.println("Görev eklendi ve kaydedildi.");
    }

    private static void updateTaskStatus() {
        listTasks();
        System.out.print("Güncellenecek Görev ID: ");
        String id = scanner.nextLine().trim();

        for (OperationTask t : tasks) {
            if (t.getTaskId().equalsIgnoreCase(id)) {
                System.out.println("Yeni Durum (1-TODO, 2-IN_PROGRESS, 3-DONE): ");
                int choice = Integer.parseInt(scanner.nextLine());
                t.setStatus(TaskStatus.values()[Math.max(0, Math.min(choice - 1, 2))]);
                DataStorageManager.saveData(stakeholders, tasks);
                System.out.println("Görev güncellendi.");
                return;
            }
        }
        System.out.println("Görev bulunamadı.");
    }

    private static void calculateBudgetMenu() {
        System.out.print("Tahmini Katılımcı Sayısı: ");
        int attendees = Integer.parseInt(scanner.nextLine());
        System.out.print("Etkinlik Gün Sayısı: ");
        int days = Integer.parseInt(scanner.nextLine());
        System.out.print("Otel Gecelik Oda Fiyatı (TL): ");
        double rate = Double.parseDouble(scanner.nextLine());

        BudgetEngine.printBudgetReport(attendees, days, rate);
    }

    private static void seedInitialData() {
        Stakeholder h1 = new Stakeholder("Bilkent Otel & Konferans", "Zeynep Hanım", "0312 292 00 00", StakeholderType.HOTEL);
        h1.setStatus(ContactStatus.CONFIRMED);
        stakeholders.add(h1);

        Stakeholder j1 = new Stakeholder("Prof. Dr. Kaya Demir", "Kendisi", "0533 222 00 00", StakeholderType.JURY);
        j1.setStatus(ContactStatus.CALLED);
        stakeholders.add(j1);

        OperationTask t1 = new OperationTask("2204 Yarışması Jüri Otel Rezervasyonları", "Duru K.", TaskPriority.HIGH);
        t1.setStatus(TaskStatus.IN_PROGRESS);
        tasks.add(t1);

        OperationTask t2 = new OperationTask("Etkinlik Yaka Kartı ve Program Basımı", "Operasyon", TaskPriority.MEDIUM);
        tasks.add(t2);
    }
}