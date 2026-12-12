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
}
