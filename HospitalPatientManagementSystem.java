import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

public class HospitalPatientManagementSystem {

    // ==========================================
    // 1. Domain Model: Patient
    // ==========================================
    static class Patient {
        private final int patientID;
        private String fullName;
        private String department;
        private String diagnosis;
        private final List<String> scheduledCare; // Appointments or treatments

        public Patient(int patientID, String fullName, String department, String diagnosis) {
            this.patientID = patientID;
            this.fullName = fullName;
            this.department = department;
            this.diagnosis = diagnosis;
            this.scheduledCare = new ArrayList<>();
        }

        public int getPatientID() { return patientID; }
        public String getFullName() { return fullName; }
        public String getDepartment() { return department; }
        public String getDiagnosis() { return diagnosis; }
        public List<String> getScheduledCare() { return scheduledCare; }

        public void setFullName(String fullName) { this.fullName = fullName; }
        public void setDepartment(String department) { this.department = department; }
        public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }

        public boolean scheduleCare(String item) {
            if (!scheduledCare.contains(item)) {
                scheduledCare.add(item);
                return true;
            }
            return false;
        }

        public boolean cancelCare(String item) {
            return scheduledCare.remove(item);
        }

        @Override
        public String toString() {
            return String.format("ID: %d | Name: %s | Dept: %s | Diagnosis: %s | Care: %s",
                    patientID, fullName, department, diagnosis, scheduledCare);
        }
    }

    // ==========================================
    // 2. Repository Interface
    // ==========================================
    interface PatientRepository {
        boolean insert(Patient patient);
        Patient search(int patientID);
        boolean delete(int patientID);
        int size();
        void clear();
    }

    // ==========================================
    // 3. Alternative A: Binary Search Tree (BSTRepository)
    // ==========================================
    static class BSTRepository implements PatientRepository {
        private static class TreeNode {
            final int key;
            Patient value;
            TreeNode left;
            TreeNode right;

            TreeNode(int key, Patient value) {
                this.key = key;
                this.value = value;
            }
        }

        private TreeNode root;
        private int count;
        private boolean lastOperationSucceeded;

        public BSTRepository() {
            this.root = null;
            this.count = 0;
        }

        @Override
        public boolean insert(Patient patient) {
            if (patient == null) return false;
            lastOperationSucceeded = false;
            root = insertRec(root, patient.getPatientID(), patient);
            if (lastOperationSucceeded) {
                count++;
            }
            return lastOperationSucceeded;
        }

        private TreeNode insertRec(TreeNode node, int key, Patient patient) {
            if (node == null) {
                lastOperationSucceeded = true;
                return new TreeNode(key, patient);
            }
            if (key < node.key) {
                node.left = insertRec(node.left, key, patient);
            } else if (key > node.key) {
                node.right = insertRec(node.right, key, patient);
            } else {
                // Duplicate patientID rejected
                lastOperationSucceeded = false;
            }
            return node;
        }

        @Override
        public Patient search(int patientID) {
            TreeNode curr = root;
            while (curr != null) {
                if (patientID < curr.key) {
                    curr = curr.left;
                } else if (patientID > curr.key) {
                    curr = curr.right;
                } else {
                    return curr.value;
                }
            }
            return null;
        }

        @Override
        public boolean delete(int patientID) {
            lastOperationSucceeded = false;
            root = deleteRec(root, patientID);
            if (lastOperationSucceeded) {
                count--;
            }
            return lastOperationSucceeded;
        }

        private TreeNode deleteRec(TreeNode node, int key) {
            if (node == null) {
                return null;
            }
            if (key < node.key) {
                node.left = deleteRec(node.left, key);
            } else if (key > node.key) {
                node.right = deleteRec(node.right, key);
            } else {
                lastOperationSucceeded = true;

                // Case 1: No child or only right child
                if (node.left == null) {
                    return node.right;
                }
                // Case 2: Only left child
                if (node.right == null) {
                    return node.left;
                }
                // Case 3: Two children -> replace with inorder successor (smallest in right subtree)
                TreeNode successor = findMin(node.right);
                TreeNode replacement = new TreeNode(successor.key, successor.value);
                replacement.left = node.left;
                replacement.right = deleteSuccessor(node.right, successor.key);
                return replacement;
            }
            return node;
        }

        private TreeNode deleteSuccessor(TreeNode node, int succKey) {
            if (node == null) return null;
            if (succKey < node.key) {
                node.left = deleteSuccessor(node.left, succKey);
            } else if (succKey > node.key) {
                node.right = deleteSuccessor(node.right, succKey);
            } else {
                return node.right;
            }
            return node;
        }

        private TreeNode findMin(TreeNode node) {
            while (node.left != null) {
                node = node.left;
            }
            return node;
        }

        @Override
        public int size() { return count; }

        @Override
        public void clear() {
            root = null;
            count = 0;
        }
    }

    // ==========================================
    // 4. Alternative B: Separate-Chaining Hash Table
    // ==========================================
    static class HashTableRepository implements PatientRepository {
        private static class EntryNode {
            final int key;
            Patient value;
            EntryNode next;

            EntryNode(int key, Patient value, EntryNode next) {
                this.key = key;
                this.value = value;
                this.next = next;
            }
        }

        private EntryNode[] buckets;
        private int count;
        private static final int INITIAL_CAPACITY = 16;
        private static final double LOAD_FACTOR_THRESHOLD = 0.75;

        public HashTableRepository() {
            this.buckets = new EntryNode[INITIAL_CAPACITY];
            this.count = 0;
        }

        private int hash(int key, int capacity) {
            int mixed = (key ^ (key >>> 16)) * 0x45d9f3b;
            mixed = mixed ^ (mixed >>> 16);
            return Math.abs(mixed) % capacity;
        }

        @Override
        public boolean insert(Patient patient) {
            if (patient == null) return false;
            int id = patient.getPatientID();
            int idx = hash(id, buckets.length);

            EntryNode curr = buckets[idx];
            while (curr != null) {
                if (curr.key == id) {
                    return false; // Reject duplicate patientID
                }
                curr = curr.next;
            }

            buckets[idx] = new EntryNode(id, patient, buckets[idx]);
            count++;

            if ((double) count / buckets.length > LOAD_FACTOR_THRESHOLD) {
                rehash();
            }
            return true;
        }

        @Override
        public Patient search(int patientID) {
            int idx = hash(patientID, buckets.length);
            EntryNode curr = buckets[idx];
            while (curr != null) {
                if (curr.key == patientID) {
                    return curr.value;
                }
                curr = curr.next;
            }
            return null;
        }

        @Override
        public boolean delete(int patientID) {
            int idx = hash(patientID, buckets.length);
            EntryNode curr = buckets[idx];
            EntryNode prev = null;

            while (curr != null) {
                if (curr.key == patientID) {
                    if (prev == null) {
                        buckets[idx] = curr.next;
                    } else {
                        prev.next = curr.next;
                    }
                    count--;
                    return true;
                }
                prev = curr;
                curr = curr.next;
            }
            return false;
        }

        private void rehash() {
            int newCapacity = buckets.length * 2;
            EntryNode[] newBuckets = new EntryNode[newCapacity];

            for (EntryNode head : buckets) {
                EntryNode curr = head;
                while (curr != null) {
                    EntryNode next = curr.next;
                    int newIdx = hash(curr.key, newCapacity);
                    curr.next = newBuckets[newIdx];
                    newBuckets[newIdx] = curr;
                    curr = next;
                }
            }
            buckets = newBuckets;
        }

        @Override
        public int size() { return count; }

        @Override
        public void clear() {
            buckets = new EntryNode[INITIAL_CAPACITY];
            count = 0;
        }
    }

    // ==========================================
    // 5. Automated Testing & Benchmarking Suite
    // ==========================================
    static class BenchmarkRunner {
        private static final int[] INPUT_SIZES = {1000, 5000, 10000, 25000, 50000, 100000};
        private static final int TRIALS = 5;
        private static final int SEARCH_QUERIES = 1000;
        private static final int DELETE_QUERIES = 500;

        public static void runAll() {
            runCorrectnessTests();
            warmUpJVM();

            System.out.println("\n=== SEARCH BENCHMARK (1,000 queries, unit: microseconds) ===");
            System.out.println("Method,n,Trial1,Trial2,Trial3,Trial4,Trial5,Mean");
            for (int n : INPUT_SIZES) {
                benchmarkSearch("Alternative A (BST)", new BSTRepository(), n);
                benchmarkSearch("Alternative B (HashTable)", new HashTableRepository(), n);
            }

            System.out.println("\n=== DELETE BENCHMARK (500 deletions, unit: microseconds) ===");
            System.out.println("Method,n,Trial1,Trial2,Trial3,Trial4,Trial5,Mean");
            for (int n : INPUT_SIZES) {
                benchmarkDelete("Alternative A (BST)", new BSTRepository(), n);
                benchmarkDelete("Alternative B (HashTable)", new HashTableRepository(), n);
            }
        }

        private static List<Patient> generatePatients(int n, long seed) {
            List<Integer> ids = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                ids.add(20260000 + i);
            }
            Collections.shuffle(ids, new Random(seed));

            String[] departments = {"Emergency", "Cardiology", "Pediatrics", "Orthopedics"};
            String[] diagnoses = {"Acute Observation", "Hypertension", "Seasonal Infection", "Routine Checkup"};
            Random rand = new Random(seed);
            List<Patient> list = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                int id = ids.get(i);
                list.add(new Patient(id, "Patient_" + id,
                        departments[i % departments.length],
                        diagnoses[rand.nextInt(diagnoses.length)]));
            }
            return list;
        }

        private static void benchmarkSearch(String label, PatientRepository repo, int n) {
            double[] trialTimes = new double[TRIALS];
            List<Patient> dataset = generatePatients(n, 42L);
            Random rand = new Random(99L);

            int[] queryIDs = new int[SEARCH_QUERIES];
            for (int i = 0; i < SEARCH_QUERIES; i++) {
                if (i % 2 == 0) {
                    queryIDs[i] = dataset.get(rand.nextInt(n)).getPatientID(); // Hit
                } else {
                    queryIDs[i] = 99990000 + i; // Miss
                }
            }

            for (int t = 0; t < TRIALS; t++) {
                repo.clear();
                for (Patient p : dataset) repo.insert(p);

                long start = System.nanoTime();
                for (int q : queryIDs) {
                    repo.search(q);
                }
                long end = System.nanoTime();
                trialTimes[t] = (end - start) / 1_000.0; // microseconds
            }
            printRow(label, n, trialTimes);
        }

        private static void benchmarkDelete(String label, PatientRepository repo, int n) {
            double[] trialTimes = new double[TRIALS];
            List<Patient> dataset = generatePatients(n, 42L);
            List<Integer> deleteIDs = new ArrayList<>(n);
            for (Patient p : dataset) deleteIDs.add(p.getPatientID());
            Collections.shuffle(deleteIDs, new Random(77L));

            for (int t = 0; t < TRIALS; t++) {
                repo.clear();
                for (Patient p : dataset) repo.insert(p);

                long start = System.nanoTime();
                for (int i = 0; i < DELETE_QUERIES; i++) {
                    repo.delete(deleteIDs.get(i));
                }
                long end = System.nanoTime();
                trialTimes[t] = (end - start) / 1_000.0; // microseconds
            }
            printRow(label, n, trialTimes);
        }

        private static void printRow(String label, int n, double[] times) {
            double sum = 0;
            for (double v : times) sum += v;
            double mean = sum / times.length;
            System.out.printf("%s,%d,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f%n",
                    label, n, times[0], times[1], times[2], times[3], times[4], mean);
        }

        private static void runCorrectnessTests() {
            PatientRepository a = new BSTRepository();
            PatientRepository b = new HashTableRepository();

            if (a.search(1) != null || b.search(1) != null) throw new AssertionError("Empty search failed");
            if (a.delete(1) || b.delete(1)) throw new AssertionError("Empty delete failed");

            for (int i = 1; i <= 50; i++) {
                Patient p = new Patient(1000 + i, "Patient " + i, "Cardiology", "Checkup");
                if (!a.insert(p) || !b.insert(p)) throw new AssertionError("Insert failed");
                if (a.insert(p) || b.insert(p)) throw new AssertionError("Duplicate check failed");
            }
            if (a.size() != 50 || b.size() != 50) throw new AssertionError("Size mismatch");
            if (a.search(1025).getPatientID() != b.search(1025).getPatientID()) throw new AssertionError("Search mismatch");
            if (!a.delete(1025) || !b.delete(1025)) throw new AssertionError("Delete failed");
            if (a.search(1025) != null || b.search(1025) != null) throw new AssertionError("Post-delete search failed");

            for (PatientRepository repo : List.of(a, b)) {
                repo.clear();
                for (int id : new int[]{40, 20, 60, 50, 70, 55}) {
                    repo.insert(new Patient(id, "Test Patient", "Cardiology", "Checkup"));
                }
                if (!repo.delete(40) || repo.search(40) != null || repo.size() != 5) {
                    throw new AssertionError("Root deletion failed");
                }
                for (int id : new int[]{20, 60, 50, 70, 55}) {
                    if (repo.search(id) == null) {
                        throw new AssertionError("Unreachable record after deletion: " + id);
                    }
                }
            }

            System.out.println("All correctness tests passed successfully.");
        }

        private static void warmUpJVM() {
            PatientRepository a = new BSTRepository();
            PatientRepository b = new HashTableRepository();
            for (int i = 0; i < 5000; i++) {
                Patient p = new Patient(i, "Warmup", "Emergency", "Triage");
                a.insert(p);
                b.insert(p);
                a.search(i);
                b.search(i);
            }
        }
    }

    // ==========================================
    // 6. Main Entry Point (Interactive CLI + Benchmark Mode)
    // ==========================================
    private static Integer readInteger(Scanner scanner, String errorMessage) {
        if (!scanner.hasNextLine()) return null;
        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println(errorMessage);
            return null;
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Hospital Patient Management System (CCS 270) ===");
        System.out.println("Select Mode:");
        System.out.println("1) Interactive System - BST (Alternative A)");
        System.out.println("2) Interactive System - HashTable (Alternative B)");
        System.out.println("3) Run Automated Benchmarks & Correctness Tests");
        System.out.print("Choice: ");
        Integer mode = readInteger(scanner, "Invalid mode. Enter 1, 2, or 3.");
        while (mode == null || mode < 1 || mode > 3) {
            if (!scanner.hasNextLine()) {
                scanner.close();
                return;
            }
            if (mode != null) System.out.println("Invalid mode. Enter 1, 2, or 3.");
            System.out.print("Choice: ");
            mode = readInteger(scanner, "Invalid mode. Enter 1, 2, or 3.");
        }

        if (mode == 3) {
            BenchmarkRunner.runAll();
            scanner.close();
            return;
        }

        PatientRepository repo = (mode == 1) ? new BSTRepository() : new HashTableRepository();

        while (true) {
            System.out.println("\n1. Add Patient | 2. Search Patient | 3. Schedule Care | 4. Delete Patient | 5. Exit");
            System.out.print("Option: ");
            if (!scanner.hasNextLine()) break;
            Integer op = readInteger(scanner, "Invalid option. Enter a whole number.");
            if (op == null) continue;
            if (op == 5) break;

            switch (op) {
                case 1 -> {
                    System.out.print("Enter Patient ID: ");
                    Integer id = readInteger(scanner, "Invalid patient ID. Enter a whole number.");
                    if (id == null) continue;
                    System.out.print("Enter Full Name: ");
                    if (!scanner.hasNextLine()) break;
                    String name = scanner.nextLine();
                    System.out.print("Enter Department: ");
                    if (!scanner.hasNextLine()) break;
                    String dept = scanner.nextLine();
                    System.out.print("Enter Diagnosis: ");
                    if (!scanner.hasNextLine()) break;
                    String diag = scanner.nextLine();
                    boolean added = repo.insert(new Patient(id, name, dept, diag));
                    System.out.println(added ? "Patient added successfully." : "Duplicate ID rejected.");
                }
                case 2 -> {
                    System.out.print("Enter Patient ID to search: ");
                    Integer id = readInteger(scanner, "Invalid patient ID. Enter a whole number.");
                    if (id == null) continue;
                    Patient p = repo.search(id);
                    System.out.println(p != null ? p : "Patient not found.");
                }
                case 3 -> {
                    System.out.print("Enter Patient ID: ");
                    Integer id = readInteger(scanner, "Invalid patient ID. Enter a whole number.");
                    if (id == null) continue;
                    Patient p = repo.search(id);
                    if (p != null) {
                        System.out.print("Enter Appointment / Treatment: ");
                        if (!scanner.hasNextLine()) break;
                        String care = scanner.nextLine();
                        System.out.println(p.scheduleCare(care) ? "Scheduled." : "Already scheduled.");
                    } else {
                        System.out.println("Patient not found.");
                    }
                }
                case 4 -> {
                    System.out.print("Enter Patient ID to delete: ");
                    Integer id = readInteger(scanner, "Invalid patient ID. Enter a whole number.");
                    if (id == null) continue;
                    System.out.println(repo.delete(id) ? "Deleted." : "Patient not found.");
                }
                default -> System.out.println("Invalid option.");
            }
        }
        scanner.close();
    }
}
