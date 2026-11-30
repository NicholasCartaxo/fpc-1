import java.io.*;
import java.util.*;
import java.util.concurrent.Semaphore;

public class FileSimilarity {

    static class FileSumThread extends Thread {
        private final String filePath;
        private final Map<String, Map<Long,Integer>> fileFingerprints;

        public FileSumThread(String filePath, Map<String, Map<Long,Integer>> fileFingerprints, String name){
            super(name);
            this.filePath = filePath;
            this.fileFingerprints = fileFingerprints;
        }

        @Override
        public void run() {
            try{
                Map<Long,Integer> fingerprint = fileSum(filePath);
                fileFingerprints.put(filePath, fingerprint);
            }catch(Exception e){
                Thread.currentThread().interrupt();
            }
        }
    }

    static class SimilarityThread extends Thread {
        private final int i;
        private final int j;
        private final Thread[] fileSumThreads;
        private final String[] args;
        private final Map<String, Map<Long,Integer>> fileFingerprints;

        public SimilarityThread(int i, int j, Thread[] fileSumThreads, String[] args, Map<String, Map<Long,Integer>> fileFingerprints, String name){
            super(name);
            this.i = i;
            this.j = j;
            this.fileSumThreads = fileSumThreads;
            this.args = args;
            this.fileFingerprints = fileFingerprints;
        }

        @Override
        public void run() {
            try{
                fileSumThreads[i].join();
                fileSumThreads[j].join();
            } catch(Exception e){
                Thread.currentThread().interrupt();
            }

            String file1 = args[i];
            String file2 = args[j];
            Map<Long,Integer> fingerprint1 = fileFingerprints.get(file1);
            Map<Long,Integer> fingerprint2 = fileFingerprints.get(file2);
            float similarityScore = similarity(fingerprint1, fingerprint2);
            System.out.println("["+Thread.currentThread().getName()+"] Similarity between " + file1 + " and " + file2 + ": " + (similarityScore * 100) + "%");

        }
    }

    // Total sum of all files
    static long totalSum = 0;

    static Semaphore mutex = new Semaphore(1);
    static Semaphore multiplex;

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java Sum filepath1 filepath2 filepathN");
            System.exit(1);
        }
        
        int n = args.length;
        multiplex = new Semaphore((int) n/2);

        Thread[] fileSumThreads = new Thread[n];
        Thread[] similarityThreads = new Thread[n*(n-1)/2];

        // Create a map to store the fingerprint for each file
        Map<String, Map<Long,Integer>> fileFingerprints = new HashMap<>();

        // Calculate the fingerprint for each file
        for (int i = 0; i < args.length; i++) {
            fileSumThreads[i] = new FileSumThread(args[i], fileFingerprints, "fileSumThread-"+i);
            fileSumThreads[i].start();
        }

        int counter = 0;
        // Compare each pair of files
        for (int i = 0; i < args.length; i++) {
            for (int j = i + 1; j < args.length; j++) {
                similarityThreads[counter] = new SimilarityThread(i, j, fileSumThreads, args, fileFingerprints, "similarityThread-"+counter);
                similarityThreads[counter].start();
                counter++;
            }
        }

        
        for (Thread t : similarityThreads){
            t.join();
        }

        // Printing totalSum
        System.out.println("Total sum: " + totalSum);
    }

    private static Map<Long,Integer> fileSum(String filePath) throws Exception {
        multiplex.acquire();
        Thread.sleep(1000); // emulating an additional delay of 1 second
        File file = new File(filePath);
        Map<Long,Integer> chunks = new HashMap<>();
        try (FileInputStream inputStream = new FileInputStream(file)) {
            byte[] buffer = new byte[100];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                long sum = sum(buffer, bytesRead);
                chunks.put(sum, chunks.getOrDefault(sum, 0)+1);
                mutex.acquire();
                totalSum += sum;
                mutex.release();
            }
        }
        multiplex.release();
        return chunks;
    }

    private static long sum(byte[] buffer, int length) {
        long sum = 0;
        for (int i = 0; i < length; i++) {
            sum += Byte.toUnsignedInt(buffer[i]);
        }
        return sum;
    }

    private static float similarity(Map<Long,Integer> base, Map<Long,Integer> target) {
        int counter = 0;
        int size = 0;
        for (Long key : base.keySet()) {
            size += base.get(key);
            if (target.containsKey(key)) {
                counter+= Math.min(base.get(key), target.get(key));
            }
        }

        return (float) counter / size;
    }
}
