package pboprojectakhir.model;

public class KamarDeluxe extends Kamar {
    public KamarDeluxe(String nomor, int hargaPerMalam) {
        super(nomor, hargaPerMalam);
    }

    @Override
    public String getTipe() {
        return "Deluxe";
    }

    @Override
    public String getFasilitas() {
        return "AC, Wi-Fi, Smart TV, Queen Bed, Sarapan";
    }

    @Override
    public long hitungTotalBiaya(int jumlahMalam) {
        long base = super.hitungTotalBiaya(jumlahMalam);
        if (jumlahMalam >= 5) {
            return Math.round(base * 0.95);
        }
        return base;
    }

    @Override
    public String getKeteranganTarif(int jumlahMalam) {
        return jumlahMalam >= 5 ? "Diskon menginap >= 5 malam (5%)" : "Termasuk sarapan";
    }
}
