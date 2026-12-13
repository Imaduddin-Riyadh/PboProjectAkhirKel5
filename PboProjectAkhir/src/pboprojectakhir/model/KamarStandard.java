package pboprojectakhir.model;

public class KamarStandard extends Kamar {
    public KamarStandard(String nomor, int hargaPerMalam) {
        super(nomor, hargaPerMalam);
    }

    @Override
    public String getTipe() {
        return "Standard";
    }

    @Override
    public String getFasilitas() {
        return "AC, Wi-Fi, TV 32\", Single/Twin Bed";
    }

    @Override
    public String getKeteranganTarif(int jumlahMalam) {
        return "Tarif standar";
    }
}
