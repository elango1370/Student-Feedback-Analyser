import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

// ==================== UNIT I: OOP & JAVA BASICS ====================
// Demonstrates classes, objects, abstraction, encapsulation, inheritance, polymorphism
// Control structures (if-else, switch, loops), Input/Output using Scanner

// Base class to demonstrate inheritance and encapsulation
class Person {
    protected String name; // protected to allow subclass access

    public Person(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}

// Faculty extends Person to show inheritance
class Faculty extends Person {
    private int totalScore;
    private int feedbackCount;
    private final String id; // final to show immutability for this field

    // Constructor overloading (UNIT II)
    public Faculty(String id, String name) {
        super(name); // use of super keyword
        this.id = id;
        this.totalScore = 0;
        this.feedbackCount = 0;
    }

    // Method overloading example: addFeedback with/without explicit score
    public synchronized void addFeedback(int score) { // synchronized for thread-safety
        this.totalScore += score;
        this.feedbackCount++;
    }

    public void addFeedback(String comment) { // overloaded method
        int score = AnalyzerEngine.analyzeFeedback(comment);
        addFeedback(score);
    }

    public double getAverageScore() {
        if (feedbackCount == 0) return 0.0;
        return (double) totalScore / feedbackCount;
    }

    public String getId() {
        return id;
    }

    @Override
    public String toString() {
        return String.format("%s (%s) - Avg: %.2f", name, id, getAverageScore());
    }
}

// ==================== UNIT II: METHODS & STRING HANDLING ====================
// Demonstrates method/constructor overloading, this, static, final, StringBuilder usage

class AnalyzerEngine {
    private static final Map<String, Integer> keywordScores = new HashMap<>();

    static {
        keywordScores.put("excellent", 5);
        keywordScores.put("good", 4);
        keywordScores.put("average", 3);
        keywordScores.put("poor", 2);
        keywordScores.put("bad", 1);
    }

    // Analyze feedback: uses String methods and StringBuilder to normalize text
    public static int analyzeFeedback(String comment) {
        if (comment == null || comment.trim().isEmpty()) return 3; // neutral
        String normalized = comment.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ");
        String[] words = normalized.split("\\s+");
        int score = 0;
        for (String w : words) {
            Integer s = keywordScores.get(w);
            if (s != null) score += s;
        }
        return score > 0 ? score : 3;
    }
}

// ==================== UNIT III: INHERITANCE & POLYMORPHISM ====================
// Abstract class and interface examples
interface Persistable {
    void saveToStorage(Feedback fb) throws IOException;
}

abstract class ReportGenerator {
    public abstract void generateReport(Collection<Faculty> faculties) throws IOException;
}

class SimpleReportGenerator extends ReportGenerator {
    @Override
    public void generateReport(Collection<Faculty> faculties) {
        List<Faculty> list = new ArrayList<>(faculties);
        // Sort by average score descending to show Comparator usage
        list.sort(Comparator.comparingDouble(Faculty::getAverageScore).reversed());
        System.out.println("\n--- Faculty Report (Sorted by Avg Score) ---");
        for (Faculty f : list) {
            System.out.println(f);
        }
    }
}

// ==================== UNIT IV: EXCEPTION HANDLING, FILES & COLLECTIONS ====================
// Custom exception, file I/O for storage, collections usage

class InvalidInputException extends Exception {
    public InvalidInputException(String message) {
        super(message);
    }
}

class Feedback {
    private final String facultyId;
    private final String comment;
    private final Date timestamp;

    public Feedback(String facultyId, String comment) {
        this.facultyId = facultyId;
        this.comment = comment;
        this.timestamp = new Date();
    }

    public String getFacultyId() {
        return facultyId;
    }

    public String getComment() {
        return comment;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return String.format("[%tF %tT] %s -> %s", timestamp, timestamp, facultyId, comment);
    }
}

// Provides basic file-based storage (CSV) - demonstrates try-with-resources and I/O
class FeedbackStorage implements Persistable {
    private final File file;

    public FeedbackStorage(String filename) {
        this.file = new File(filename);
    }

    @Override
    public void saveToStorage(Feedback fb) throws IOException {
        synchronized (file) {
            try (FileWriter fw = new FileWriter(file, true);
                 BufferedWriter bw = new BufferedWriter(fw);
                 PrintWriter out = new PrintWriter(bw)) {
                // CSV line: facultyId|timestampMillis|escapedComment
                String escaped = fb.getComment().replace("|", " ");
                out.println(fb.getFacultyId() + "|" + fb.getTimestamp().getTime() + "|" + escaped);
            }
        }
    }

    public List<Feedback> loadAll() throws IOException {
        List<Feedback> list = new ArrayList<>();
        if (!file.exists()) return list;
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\|", 3);
                if (parts.length < 3) continue;
                String facId = parts[0];
                long t = Long.parseLong(parts[1]);
                String c = parts[2];
                Feedback fb = new Feedback(facId, c);
                // reflection: cannot set timestamp to original easily — this demo keeps new timestamp
                list.add(fb);
            }
        }
        return list;
    }
}

// ==================== UNIT V: THREADS, GENERICS & ADDITIONAL ====================
// Thread example: Background logger thread, Generics: GenericRepository

class ActionLogger implements Runnable {
    private final BlockingQueue<String> queue = new BlockingQueue<>();
    private final AtomicBoolean running = new AtomicBoolean(true);

    // Simple in-memory blocking queue implementation nested for demo purposes
    static class BlockingQueue<T> {
        private final LinkedList<T> list = new LinkedList<>();

        public synchronized void put(T item) {
            list.addLast(item);
            notifyAll();
        }

        public synchronized T take() throws InterruptedException {
            while (list.isEmpty()) wait();
            return list.removeFirst();
        }
    }

    public void log(String message) {
        queue.put(message);
    }

    public void stop() {
        running.set(false);
        queue.put("_POISON_");
    }

    @Override
    public void run() {
        while (running.get()) {
            try {
                String msg = queue.take();
                if ("_POISON_".equals(msg)) break;
                // In real app write to file; here print with timestamp
                System.out.println("[LOG] " + new Date() + " - " + msg);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        System.out.println("Logger stopped.");
    }
}

// Generic repository to demonstrate Generics, Collections and synchronization
class GenericRepository<T> {
    private final Map<String, T> map = new HashMap<>();

    public synchronized void put(String id, T item) {
        map.put(id, item);
    }

    public synchronized T get(String id) {
        return map.get(id);
    }

    public synchronized Collection<T> all() {
        return new ArrayList<>(map.values());
    }

    public synchronized boolean contains(String id) {
        return map.containsKey(id);
    }
}

// ==================== PUBLIC MAIN APPLICATION ====================
public class CompleteFacultyFeedbackSystem {
    private static final Scanner sc = new Scanner(System.in);
    private static final GenericRepository<Faculty> facultyRepo = new GenericRepository<>();
    private static final List<Feedback> feedbackList = new ArrayList<>();
    private static final FeedbackStorage storage = new FeedbackStorage("feedback_store.csv");
    private static final ActionLogger logger = new ActionLogger();
    private static Thread loggerThread;

    // Helper to print menu
    private static void showMenu() {
        System.out.println("\n=== Faculty Feedback System ===");
        System.out.println("1. Add Faculty");
        System.out.println("2. Add Feedback");
        System.out.println("3. View Feedbacks");
        System.out.println("4. Generate Report");
        System.out.println("5. Save & Exit");
        System.out.print("Choose: ");
    }

    // Validate ID with exception example
    private static void validateId(String id) throws InvalidInputException {
        if (id == null || id.trim().length() < 2) throw new InvalidInputException("ID too short");
    }

    private static void addFaculty() {
        try {
            System.out.print("Enter Faculty ID: ");
            String id = sc.nextLine().trim();
            validateId(id);
            System.out.print("Enter Faculty Name: ");
            String name = sc.nextLine().trim();
            if (facultyRepo.contains(id)) {
                System.out.println("Faculty already exists.");
                return;
            }
            Faculty f = new Faculty(id, name);
            facultyRepo.put(id, f);
            logger.log("Added faculty: " + id + " - " + name);
            System.out.println("Faculty added.");
        } catch (InvalidInputException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void addFeedback() {
        try {
            System.out.print("Enter Faculty ID to feedback: ");
            String id = sc.nextLine().trim();
            if (!facultyRepo.contains(id)) {
                System.out.println("No such faculty. Add the faculty first.");
                return;
            }
            System.out.print("Enter comment: ");
            String comment = sc.nextLine().trim();
            Feedback fb = new Feedback(id, comment);
            feedbackList.add(fb);
            facultyRepo.get(id).addFeedback(comment); // shows polymorphism (overloaded method used)
            storage.saveToStorage(fb); // may throw IOException
            logger.log("Feedback for " + id + " -> " + comment);
            System.out.println("Feedback added.");
        } catch (IOException e) {
            System.out.println("I/O Error saving feedback: " + e.getMessage());
        }
    }

    private static void viewFeedbacks() {
        if (feedbackList.isEmpty()) {
            System.out.println("No feedbacks recorded yet.");
            return;
        }
        System.out.println("--- All Feedbacks ---");
        for (Feedback fb : feedbackList) {
            System.out.println(fb);
        }
    }

    private static void generateReport() {
        ReportGenerator rg = new SimpleReportGenerator();
        try {
            rg.generateReport(facultyRepo.all());
        } catch (IOException e) {
            System.out.println("Report generation failed: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        // Start logger thread
        loggerThread = new Thread(logger, "ActionLogger");
        loggerThread.start();

        // Load stored feedbacks (best-effort)
        try {
            List<Feedback> loaded = storage.loadAll();
            feedbackList.addAll(loaded);
            for (Feedback fb : loaded) {
                // If faculty exists, update score; otherwise create a placeholder faculty
                if (!facultyRepo.contains(fb.getFacultyId())) {
                    Faculty p = new Faculty(fb.getFacultyId(), "Unknown");
                    facultyRepo.put(p.getId(), p);
                }
                facultyRepo.get(fb.getFacultyId()).addFeedback(fb.getComment());
            }
        } catch (IOException e) {
            System.out.println("Could not load stored feedbacks: " + e.getMessage());
        }

        boolean exit = false;
        while (!exit) {
            showMenu();
            String choice = sc.nextLine().trim();
            switch (choice) {
                case "1": addFaculty(); break;
                case "2": addFeedback(); break;
                case "3": viewFeedbacks(); break;
                case "4": generateReport(); break;
                case "5":
                    logger.log("Shutting down system.");
                    exit = true; break;
                default:
                    System.out.println("Invalid option. Try again.");
            }
        }

        // stop logger
        logger.stop();
        try {
            loggerThread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("Goodbye.");
    }
}