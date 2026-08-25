import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

// 1. ÖZEL İSTİSNA SINIFI
class InvalidInputException extends Exception {
    public InvalidInputException(String message) {
        super(message);
    }
}

// 2. ENUMLAR
enum StakeholderType { HOTEL, SPEAKER, JURY, LOGISTICS, VENUE }
enum ContactStatus { PENDING, CALLED, CONFIRMED, REJECTED }
enum TaskPriority { LOW, MEDIUM, HIGH, CRITICAL }
enum TaskStatus { TODO, IN_PROGRESS, DONE }

// 3. DOĞRULAMA (VALIDATION) MOTORU
class DataValidator {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^0[1-9][0-9]{9}$");

    public static void validateNotEmpty(String input, String fieldName) throws InvalidInputException {
        if (input == null || input.trim().isEmpty()) {
            throw new InvalidInputException(fieldName + " alanı boş bırakılamaz!");
        }
    }

    public static void validatePhone(String phone) throws InvalidInputException {
        validateNotEmpty(phone, "Telefon");
        String sanitized = phone.replaceAll("[\\s()-]", "");
        if (!PHONE_PATTERN.matcher(sanitized).matches()) {
            throw new InvalidInputException("Geçersiz telefon formatı! Başında 0 olacak şekilde 11 hane giriniz (Örn: 05321112233).");
        }
    }
}

// 4. İLETİŞİM GEÇMİŞİ / LOG MODELİ
class CommunicationLog {
    private String timestamp;
    private String note;

    public CommunicationLog(String note) {
        this.timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        this.note = note;
    }

    public CommunicationLog(String timestamp, String note) {
        this.timestamp = timestamp;
        this.note = note;
    }

    public String getTimestamp() { return timestamp; }
    public String getNote() { return note; }

    @Override
    public String toString() {
        return "[" + timestamp + "] " + note;
    }
}

// 5. PAYDAŞ MODELİ
class Stakeholder {
    private String id;
    private String name;
    private String contactPerson;
    private String phone;
    private StakeholderType type;
    private ContactStatus status;
    private List<CommunicationLog> logs;

    public Stakeholder(String name, String contactPerson, String phone, StakeholderType type) {
        this.id = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.type = type;
        this.status = ContactStatus.PENDING;
        this.logs = new ArrayList<>();
    }

    public Stakeholder(String id, String name, String contactPerson, String phone, StakeholderType type, ContactStatus status) {
        this.id = id;
        this.name = name;
        this.contactPerson = contactPerson;
        this.phone = phone;
        this.type = type;
        this.status = status;
        this.logs = new ArrayList<>();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getContactPerson() { return contactPerson; }
    public String getPhone() { return phone; }
    public StakeholderType getType() { return type; }
    public ContactStatus getStatus() { return status; }
    public void setStatus(ContactStatus status) { this.status = status; }
    public List<CommunicationLog> getLogs() { return logs; }

    public void addLog(String note) {
        this.logs.add(new CommunicationLog(note));
    }

    public String toCsvRow() {
        return String.join(";", id, name, contactPerson, phone, type.name(), status.name());
    }

    @Override
    public String toString() {
        return String.format("[%s] %-22s | Tür: %-9s | İlgili: %-15s | Tel: %-13s | Durum: %-10s | Log: %d",
                id, name, type, contactPerson, phone, status, logs.size());
    }
}

// 6. GÖREV MODELİ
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

// 7. OPERASYONEL İSTATİSTİK VE ANALİTİK MOTORU
class AnalyticsEngine {
    public static void displayDashboard(List<Stakeholder> stakeholders, List<OperationTask> tasks) {
        System.out.println("\n========================================================");
        System.out.println("          TÜBİTAK BİTO - OPERASYONEL ANALİZ RAPORU      ");
        System.out.println("========================================================");

        // Paydaş İstatistikleri
        long totalStakeholders = stakeholders.size();
        long confirmed = stakeholders.stream().filter(s -> s.getStatus() == ContactStatus.CONFIRMED).count();
        long called = stakeholders.stream().filter(s -> s.getStatus() == ContactStatus.CALLED).count();
        long pending = stakeholders.stream().filter(s -> s.getStatus() == ContactStatus.PENDING).count();
        long rejected = stakeholders.stream().filter(s -> s.getStatus() == ContactStatus.REJECTED).count();

        double confirmRate = totalStakeholders > 0 ? ((double) confirmed / totalStakeholders) * 100 : 0;

        System.out.printf("• Toplam Paydaş/Jüri: %d\n", totalStakeholders);
        System.out.printf("  [✓] Onaylanan: %d | [?] Aranan/Bekleyen: %d | [x] Red: %d\n", confirmed, (called + pending), rejected);
        System.out.printf("• Onay Oranı: %%%.1f %s\n", confirmRate, getProgressBar((int) confirmRate));

        // Görev İstatistikleri
        long totalTasks = tasks.size();
        long doneTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
        long inProgressTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
        double taskDoneRate = totalTasks > 0 ? ((double) doneTasks / totalTasks) * 100 : 0;

        System.out.println("--------------------------------------------------------");
        System.out.printf("• Toplam Görev Sayısı: %d\n", totalTasks);
        System.out.printf("  [Tamamlanan]: %d | [Devam Eden]: %d\n", doneTasks, inProgressTasks);
        System.out.printf("• Operasyon Tamamlanma: %%%.1f %s\n", taskDoneRate, getProgressBar((int) taskDoneRate));
        System.out.println("========================================================\n");
    }

    private static String getProgressBar(int percentage) {
        int bars = percentage / 10;
        return "[" + "█".repeat(Math.max(0, bars)) + "░".repeat(Math.max(0, 10 - bars)) + "]";
    }
}

// 8. BÜTÇE MOTORU
class BudgetEngine {
    private static final double DAILY_MEAL_RATE = 400.0;
    private static final double FIXED_LOGISTICS = 25000.0;

    public static double calculateGrandTotal(int attendees, int days, double hotelPerNight) {
        return (attendees * days * hotelPerNight) + (attendees * days * DAILY_MEAL_RATE) + FIXED_LOGISTICS;
    }

    public static void printBudgetReport(int attendees, int days, double hotelPerNight) {
        double totalHotel = attendees * days * hotelPerNight;
        double totalCatering = attendees * days * DAILY_MEAL_RATE;
        double grandTotal = calculateGrandTotal(attendees, days, hotelPerNight);

        System.out.println("\n----------------- MALİYET & BÜTÇE PROJEKSİYONU -----------------");
        System.out.printf("• Konaklama (%d Kişi x %d Gün x %,.2f TL): %,.2f TL\n", attendees, days, hotelPerNight, totalHotel);
        System.out.printf("• İaşe/İkram (%d Kişi x %d Gün x %,.2f TL): %,.2f TL\n", attendees, days, DAILY_MEAL_RATE, totalCatering);
        System.out.printf("• Sabit Lojistik / Baskı Gideri: %,.2f TL\n", FIXED_LOGISTICS);
        System.out.println("----------------------------------------------------------------");
        System.out.printf("TAHMİNİ TOPLAM BÜTÇE: %,.2f TL\n", grandTotal);
        System.out.println("----------------------------------------------------------------\n");
    }
}

// 9. HTML RAPOR DIŞA AKTARICI (EXECUTIVE EXPORT)
class HtmlReportExporter {
    public static void exportHtmlReport(List<Stakeholder> stakeholders, List<OperationTask> tasks) {
        String fileName = "tubitak_etkinlik_raporu.html";
        try (PrintWriter pw = new PrintWriter(new FileWriter(fileName))) {
            pw.println("<!DOCTYPE html><html lang='tr'><head><meta charset='UTF-8'><title>TÜBİTAK BİTO Raporu</title>");
            pw.println("<style>body{font-family:Arial,sans-serif;margin:30px;background:#f8f9fa;} h1,h2{color:#1a365d;} table{width:100%;border-collapse:collapse;margin-bottom:25px;background:#fff;} th,td{border:1px solid #cbd5e0;padding:10px;text-align:left;} th{background:#2b6cb0;color:#fff;} tr:nth-child(even){background:#edf2f7;}</style></head><body>");
            pw.println("<h1>🏛️ TÜBİTAK BİTO - Etkinlik Yönetim Sistemi Raporu</h1>");
            pw.println("<p><b>Oluşturulma Tarihi:</b> " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")) + "</p>");

            // Paydaş Tablosu
            pw.println("<h2>1. Paydaş & Jüri İletişim Listesi</h2><table><tr><th>ID</th><th>Kurum / Kişi</th><th>İlgili</th><th>Telefon</th><th>Tür</th><th>Durum</th></tr>");
            for (Stakeholder s : stakeholders) {
                pw.printf("<tr><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td></tr>\n",
                        s.getId(), s.getName(), s.getContactPerson(), s.getPhone(), s.getType(), s.getStatus());
            }
            pw.println("</table>");

            // Görev Tablosu
            pw.println("<h2>2. Operasyonel Kanban Görevleri</h2><table><tr><th>Görev ID</th><th>Başlık</th><th>Sorumlu</th><th>Öncelik</th><th>Durum</th></tr>");
            for (OperationTask t : tasks) {
                pw.printf("<tr><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td></tr>\n",
                        t.getTaskId(), t.getTitle(), t.getAssignedTo(), t.getPriority(), t.getStatus());
            }
            pw.println("</table></body></html>");

            System.out.println("✓ HTML Raporu başarıyla oluşturuldu: " + fileName + " (Tarayıcınızda çift tıklayarak açabilirsiniz)");
        } catch (IOException e) {
            System.out.println("HTML rapor hatası: " + e.getMessage());
        }
    }
}

// 10. DOSYA DEPOLAMA SERVİSİ
class DataStorageManager {
    private static final String STAKEHOLDERS_FILE = "paydaslar.csv";
    private static final String TASKS_FILE = "gorevler.csv";

    public static void saveData(List<Stakeholder> stakeholders, List<OperationTask> tasks) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(STAKEHOLDERS_FILE))) {
            for (Stakeholder s : stakeholders) pw.println(s.toCsvRow());
        } catch (IOException e) {
            System.out.println("Paydaş kaydetme hatası: " + e.getMessage());
        }

        try (PrintWriter pw = new PrintWriter(new FileWriter(TASKS_FILE))) {
            for (OperationTask t : tasks) pw.println(t.toCsvRow());
        } catch (IOException e) {
            System.out.println("Görev kaydetme hatası: " + e.getMessage());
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

// 11. ANA UYGULAMA (CLI PORTAL)
public class TubitakEMSApp {
    private static final List<Stakeholder> stakeholders = new ArrayList<>();
    private static final List<OperationTask> tasks = new ArrayList<>();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        DataStorageManager.loadData(stakeholders, tasks);

        if (stakeholders.isEmpty() && tasks.isEmpty()) {
            seedInitialData();
            DataStorageManager.saveData(stakeholders, tasks);
        }

        while (true) {
            System.out.println("\n========================================================");
            System.out.println("     TÜBİTAK BİTO - ETKİNLİK YÖNETİM PORTALI (EMS) v2.0 ");
            System.out.println("========================================================");
            System.out.println("1. Paydaş Rehberini Listele");
            System.out.println("2. Yeni Paydaş Ekle (Doğrulama Korumalı)");
            System.out.println("3. Paydaş Arama ve Filtreleme");
            System.out.println("4. Paydaş Durumu Güncelle & İletişim Logu Ekle");
            System.out.println("5. Operasyon Görev Listesini (Kanban) Görüntüle");
            System.out.println("6. Yeni Görev Ata");
            System.out.println("7. Görev Durumu Güncelle (In Progress / Done)");
            System.out.println("8. Canlı Operasyonel İstatistik Paneli (Dashboard)");
            System.out.println("9. Etkinlik Bütçesi Hesapla");
            System.out.println("10. Yönetici HTML Raporu Oluştur (Export HTML)");
            System.out.println("0. Kaydet ve Çıkış");
            System.out.print("İşlem Seçiniz: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> listStakeholders(stakeholders);
                case "2" -> addStakeholderMenu();
                case "3" -> searchFilterMenu();
                case "4" -> updateStakeholderStatusAndLog();
                case "5" -> listTasks();
                case "6" -> addTaskMenu();
                case "7" -> updateTaskStatus();
                case "8" -> AnalyticsEngine.displayDashboard(stakeholders, tasks);
                case "9" -> calculateBudgetMenu();
                case "10" -> HtmlReportExporter.exportHtmlReport(stakeholders, tasks);
                case "0" -> {
                    DataStorageManager.saveData(stakeholders, tasks);
                    System.out.println("Tüm veriler kaydedildi. İyi çalışmalar!");
                    return;
                }
                default -> System.out.println("Geçersiz seçim!");
            }
        }
    }

    private static void listStakeholders(List<Stakeholder> list) {
        System.out.println("\n--- PAYDAŞ LİSTESİ ---");
        if (list.isEmpty()) {
            System.out.println("Kayıt bulunamadı.");
            return;
        }
        list.forEach(System.out::println);
    }

    private static void addStakeholderMenu() {
        try {
            System.out.print("Kurum / Kişi Adı: ");
            String name = scanner.nextLine();
            DataValidator.validateNotEmpty(name, "Kurum/Kişi Adı");

            System.out.print("İrtibat Kişisi: ");
            String person = scanner.nextLine();
            DataValidator.validateNotEmpty(person, "İrtibat Kişisi");

            System.out.print("Telefon (Örn: 05321234567): ");
            String phone = scanner.nextLine();
            DataValidator.validatePhone(phone);

            System.out.println("Tür (1-HOTEL, 2-SPEAKER, 3-JURY, 4-LOGISTICS, 5-VENUE): ");
            int typeChoice = Integer.parseInt(scanner.nextLine().trim());
            if (typeChoice < 1 || typeChoice > 5) throw new InvalidInputException("Geçersiz tür seçimi!");
            StakeholderType type = StakeholderType.values()[typeChoice - 1];

            stakeholders.add(new Stakeholder(name, person, phone, type));
            DataStorageManager.saveData(stakeholders, tasks);
            System.out.println("✓ Paydaş başarıyla doğrulandı ve eklendi.");
        } catch (InvalidInputException e) {
            System.out.println("HATA: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("HATA: Sayısal seçim girmelisiniz!");
        }
    }

    private static void searchFilterMenu() {
        System.out.println("\n--- ARAMA VE FİLTRELEME ---");
        System.out.println("1. İsme Göre Ara");
        System.out.println("2. Türe Göre Filtrele");
        System.out.println("3. Duruma Göre Filtrele");
        System.out.print("Seçim: ");
        String sub = scanner.nextLine().trim();

        List<Stakeholder> res = new ArrayList<>();
        switch (sub) {
            case "1" -> {
                System.out.print("Aranacak kelime: ");
                String q = scanner.nextLine().trim().toLowerCase();
                for (Stakeholder s : stakeholders) {
                    if (s.getName().toLowerCase().contains(q) || s.getContactPerson().toLowerCase().contains(q)) res.add(s);
                }
            }
            case "2" -> {
                System.out.println("Tür (1-HOTEL, 2-SPEAKER, 3-JURY, 4-LOGISTICS, 5-VENUE): ");
                try {
                    int idx = Integer.parseInt(scanner.nextLine().trim()) - 1;
                    StakeholderType t = StakeholderType.values()[idx];
                    for (Stakeholder s : stakeholders) if (s.getType() == t) res.add(s);
                } catch (Exception e) { System.out.println("Geçersiz tür!"); return; }
            }
            case "3" -> {
                System.out.println("Durum (1-PENDING, 2-CALLED, 3-CONFIRMED, 4-REJECTED): ");
                try {
                    int sidx = Integer.parseInt(scanner.nextLine().trim()) - 1;
                    ContactStatus st = ContactStatus.values()[sidx];
                    for (Stakeholder s : stakeholders) if (s.getStatus() == st) res.add(s);
                } catch (Exception e) { System.out.println("Geçersiz durum!"); return; }
            }
            default -> { System.out.println("Geçersiz arama!"); return; }
        }
        listStakeholders(res);
    }

    private static void updateStakeholderStatusAndLog() {
        listStakeholders(stakeholders);
        System.out.print("Güncellenecek Paydaş ID: ");
        String id = scanner.nextLine().trim();

        for (Stakeholder s : stakeholders) {
            if (s.getId().equalsIgnoreCase(id)) {
                System.out.println("Yeni Durum (1-PENDING, 2-CALLED, 3-CONFIRMED, 4-REJECTED): ");
                try {
                    int stChoice = Integer.parseInt(scanner.nextLine().trim());
                    s.setStatus(ContactStatus.values()[stChoice - 1]);

                    System.out.print("Görüşme Notu / Log Girin (Boş geçilebilir): ");
                    String note = scanner.nextLine().trim();
                    if (!note.isEmpty()) {
                        s.addLog(note);
                    }

                    DataStorageManager.saveData(stakeholders, tasks);
                    System.out.println("✓ Durum ve iletişim geçmişi güncellendi.");
                } catch (Exception e) {
                    System.out.println("Hata: Geçersiz seçim!");
                }
                return;
            }
        }
        System.out.println("ID bulunamadı.");
    }

    private static void listTasks() {
        System.out.println("\n--- OPERASYON GÖREV LİSTESİ (KANBAN) ---");
        if (tasks.isEmpty()) {
            System.out.println("Görev bulunamadı.");
            return;
        }
        tasks.forEach(System.out::println);
    }

    private static void addTaskMenu() {
        try {
            System.out.print("Görev Başlığı: ");
            String title = scanner.nextLine();
            DataValidator.validateNotEmpty(title, "Görev Başlığı");

            System.out.print("Atanan Kişi / Birim: ");
            String assignedTo = scanner.nextLine();
            DataValidator.validateNotEmpty(assignedTo, "Atanan Kişi");

            System.out.println("Öncelik (1-LOW, 2-MEDIUM, 3-HIGH, 4-CRITICAL): ");
            int pChoice = Integer.parseInt(scanner.nextLine().trim());
            TaskPriority priority = TaskPriority.values()[pChoice - 1];

            tasks.add(new OperationTask(title, assignedTo, priority));
            DataStorageManager.saveData(stakeholders, tasks);
            System.out.println("✓ Görev başarıyla eklendi.");
        } catch (InvalidInputException e) {
            System.out.println("HATA: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("HATA: Girdi formatı hatalı!");
        }
    }

    private static void updateTaskStatus() {
        listTasks();
        System.out.print("Güncellenecek Görev ID: ");
        String id = scanner.nextLine().trim();

        for (OperationTask t : tasks) {
            if (t.getTaskId().equalsIgnoreCase(id)) {
                System.out.println("Yeni Durum (1-TODO, 2-IN_PROGRESS, 3-DONE): ");
                try {
                    int choice = Integer.parseInt(scanner.nextLine().trim());
                    t.setStatus(TaskStatus.values()[choice - 1]);
                    DataStorageManager.saveData(stakeholders, tasks);
                    System.out.println("✓ Görev durumu güncellendi.");
                } catch (Exception e) {
                    System.out.println("Hata: Geçersiz durum seçimi!");
                }
                return;
            }
        }
        System.out.println("Görev bulunamadı.");
    }

    private static void calculateBudgetMenu() {
        try {
            System.out.print("Tahmini Katılımcı Sayısı: ");
            int attendees = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Etkinlik Gün Sayısı: ");
            int days = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Otel Gecelik Oda Fiyatı (TL): ");
            double rate = Double.parseDouble(scanner.nextLine().trim());

            BudgetEngine.printBudgetReport(attendees, days, rate);
        } catch (Exception e) {
            System.out.println("HATA: Lütfen geçerli sayısal değerler girin!");
        }
    }

    private static void seedInitialData() {
        Stakeholder h1 = new Stakeholder("Bilkent Otel & Konferans", "Zeynep Hanım", "03122920000", StakeholderType.HOTEL);
        h1.setStatus(ContactStatus.CONFIRMED);
        h1.addLog("Oda kontenjanı ve kahvaltı dahil fiyat teyit edildi.");
        stakeholders.add(h1);

        Stakeholder j1 = new Stakeholder("Prof. Dr. Kaya Demir", "Kendisi", "05332220000", StakeholderType.JURY);
        j1.setStatus(ContactStatus.CALLED);
        j1.addLog("Telefonla arandı, jüri davetiyesi e-posta ile iletildi.");
        stakeholders.add(j1);

        OperationTask t1 = new OperationTask("2204 Yarışması Jüri Rezervasyonları", "Duru K.", TaskPriority.HIGH);
        t1.setStatus(TaskStatus.IN_PROGRESS);
        tasks.add(t1);

        OperationTask t2 = new OperationTask("Etkinlik Yaka Kartı Basımı", "Operasyon", TaskPriority.MEDIUM);
        tasks.add(t2);
    }
}