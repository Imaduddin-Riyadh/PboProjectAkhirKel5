package pboprojectakhir.model;

public class KamarSuite extends Kamar {
    public KamarSuite(String nomor, int hargaPerMalam) {
        super(nomor, hargaPerMalam);
    }

    @Override
    public String getTipe() {
        return "Suite";
    }

    @Override
    public String getFasilitas() {
        return "AC, Wi-Fi, Smart TV, King Bed, Balkon, Sarapan & Lounge";
    }

    @Override
    public long hitungTotalBiaya(int jumlahMalam) {
        long base = super.hitungTotalBiaya(jumlahMalam);
        if (jumlahMalam >= 3) {
            return Math.round(base * 0.90);
        }
        return base;
    }

    @Override
    public String getKeteranganTarif(int jumlahMalam) {
        return jumlahMalam >= 3 ? "Diskon menginap >= 3 malam (10%)" : "Termasuk sarapan dan akses lounge";
    }
}
