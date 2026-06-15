import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class AplikasiPenjumlahan {

    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);
        // 1. Meminta input ukuran array dari user
        System.out.print("Masukkan jumlah elemen array (data besar): ");
        int ukuranData = input.nextInt();
        
        System.out.println("-----------------------------------------");
        System.out.println("Membuat array dengan " + ukuranData + " data acak...");
        
        // 2. Pembuatan data acak (array yang sama dipakai untuk Serial & Paralel)
        int[] data = new int[ukuranData];
        Random rand = new Random();
        for (int i = 0; i < ukuranData; i++) {
            data[i] = rand.nextInt(10);
        }
        System.out.println("Data acak berhasil dibuat.");
        System.out.println("-----------------------------------------\n");

        // --- A. PROSES SERIAL ---
        System.out.println("[1. METODE SERIAL RUNNING...]");
        long startTimeSerial = System.currentTimeMillis();
        
        long totalSerial = 0;
        for (int i = 0; i < ukuranData; i++) {
            totalSerial += data[i];
        }

        long endTimeSerial = System.currentTimeMillis();
        long durasiSerial = endTimeSerial - startTimeSerial;
        
        System.out.println("Hasil Penjumlahan Serial : " + totalSerial);
        System.out.println("Waktu Eksekusi Serial    : " + durasiSerial + " ms\n");


        // --- B. PROSES PARALEL ---
        System.out.println("[2. METODE PARALEL RUNNING...]");
        long startTimeParalel = System.currentTimeMillis();
        
        // Threshold dinamis: 10% dari ukuran data keseluruhan (minimal 1000)
        int threshold = Math.max(1000, ukuranData / 10);
        
        // Inisialisasi ForkJoinPool (otomatis mendeteksi core CPU)
        ForkJoinPool pool = new ForkJoinPool(8);
        TugasPenjumlahanParalel tugasUtama = new TugasPenjumlahanParalel(data, 0, ukuranData, threshold);
        long totalParalel = pool.invoke(tugasUtama);
        long endTimeParalel = System.currentTimeMillis();
        long durasiParalel = endTimeParalel - startTimeParalel;
        
        System.out.println("Hasil Penjumlahan Paralel: " + totalParalel);
        System.out.println("Waktu Eksekusi Paralel   : " + durasiParalel + " ms");
        System.out.println("Jumlah Thread Terpakai   : " + pool.getParallelism() + " Thread\n");


        // --- C. KESIMPULAN PERBANDINGAN WAKTU ---
        System.out.println("=========================================");
        System.out.println("KESIMPULAN PERBANDINGAN:");
        System.out.println("=========================================");
        System.out.println("Waktu Serial  : " + durasiSerial + " ms");
        System.out.println("Waktu Paralel : " + durasiParalel + " ms");
        
        if (durasiParalel < durasiSerial) {
            long selisih = durasiSerial - durasiParalel;
            System.out.println(">> Metode PARALEL lebih cepat " + selisih + " ms dibanding Serial.");
        } else if (durasiParalel > durasiSerial) {
            long selisih = durasiParalel - durasiSerial;
            System.out.println(">> Metode SERIAL lebih cepat " + selisih + " ms.");
            System.out.println("   (Catatan: Untuk data kecil, overhead pembuatan thread membuat paralel lebih lambat)");
        } else {
            System.out.println(">> Kedua metode memiliki waktu eksekusi yang sama.");
        }
        System.out.println("=========================================");
        
        input.close();
    }

    // Kelas internal (static inner class) untuk menangani pemrosesan paralel (ForkJoin)
    static class TugasPenjumlahanParalel extends RecursiveTask<Long> {
        private final int[] arr;
        private final int start;
        private final int end;
        private final int threshold;

        public TugasPenjumlahanParalel(int[] arr, int start, int end, int threshold) {
            this.arr = arr;
            this.start = start;
            this.end = end;
            this.threshold = threshold;
        }

        @Override
        protected Long compute() {
            // Cara Kerja: Jika potongan data sudah lebih kecil dari threshold, hitung langsung
            if ((end - start) <= threshold) {
                long sum = 0;
                for (int i = start; i < end; i++) {
                    sum += arr[i];
                }
                return sum;
            } else {
                // Sesuai Cara Kerja Slide: Pecah data menjadi beberapa potongan kecil (Divide)
                int mid = start + (end - start) / 2;
                TugasPenjumlahanParalel tugasKiri = new TugasPenjumlahanParalel(arr, start, mid, threshold);
                TugasPenjumlahanParalel tugasKanan = new TugasPenjumlahanParalel(arr, mid, end, threshold);

                // Distribusikan ke jalur pemrosesan (Thread) yang tersedia secara serentak
                tugasKiri.fork(); 
                long hasilKanan = tugasKanan.compute();
                long hasilKiri = tugasKiri.join();

                // Gabungkan seluruh hasil perhitungan parsial menjadi total akhir (Conquer)
                return hasilKiri + hasilKanan;
            }
        }
    }
}