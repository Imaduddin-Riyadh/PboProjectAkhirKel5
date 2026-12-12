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
}
